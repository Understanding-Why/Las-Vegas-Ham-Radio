package com.example.data.remote

import com.example.BuildConfig
import com.example.data.model.QrzLookupResult
import java.io.StringReader
import java.net.URLEncoder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory

class QrzApiService {

  @Volatile private var cachedSessionKey: String? = null

  fun hasConfiguredCredentials(): Boolean {
    val user = BuildConfig.QRZ_USERNAME.trim()
    val pass = BuildConfig.QRZ_PASSWORD.trim()
    return user.isNotBlank() &&
      pass.isNotBlank() &&
      user != "MY_QRZ_USERNAME" &&
      pass != "MY_QRZ_PASSWORD"
  }

  suspend fun lookupCallsign(rawCallsign: String): QrzLookupResult =
    withContext(Dispatchers.IO) {
      val callsign = rawCallsign.uppercase().trim()
      val profileUrl = "https://www.qrz.com/db/$callsign"
      val now = System.currentTimeMillis()

      if (!hasConfiguredCredentials()) {
        return@withContext QrzLookupResult(
          callsign = callsign,
          fullName = null,
          cityState = null,
          country = null,
          gridSquare = null,
          licenseClass = null,
          email = null,
          imageUrl = null,
          profileUrl = profileUrl,
          apiAuthorized = false,
          statusMessage = "QRZ XML API credentials not configured — open official QRZ callsign page.",
          lookedUpAtMillis = now,
        )
      }

      val sessionKey =
        cachedSessionKey ?: authenticate().getOrElse { err ->
          return@withContext QrzLookupResult(
            callsign = callsign,
            fullName = null,
            cityState = null,
            country = null,
            gridSquare = null,
            licenseClass = null,
            email = null,
            imageUrl = null,
            profileUrl = profileUrl,
            apiAuthorized = false,
            statusMessage = "QRZ XML auth failed (${err.message}); open official QRZ page instead.",
            lookedUpAtMillis = now,
          )
        }

      val encodedCall = URLEncoder.encode(callsign, "UTF-8")
      val lookupUrl = "https://xmldata.qrz.com/xml/current/?s=$sessionKey&callsign=$encodedCall"
      val xmlRes = NetworkClient.getText(lookupUrl, "application/xml,text/xml")

      if (xmlRes.isFailure) {
        return@withContext QrzLookupResult(
          callsign = callsign,
          fullName = null,
          cityState = null,
          country = null,
          gridSquare = null,
          licenseClass = null,
          email = null,
          imageUrl = null,
          profileUrl = profileUrl,
          apiAuthorized = true,
          statusMessage = "Network error querying QRZ XML: ${xmlRes.exceptionOrNull()?.message}",
          lookedUpAtMillis = now,
        )
      }

      val parsed = parseQrzXml(xmlRes.getOrThrow(), callsign, profileUrl, now)
      if (parsed.statusMessage.contains("Session", ignoreCase = true) ||
        parsed.statusMessage.contains("Invalid session", ignoreCase = true)
      ) {
        cachedSessionKey = null
        val freshKey = authenticate().getOrNull()
        if (freshKey != null) {
          val retryXml =
            NetworkClient.getText(
              "https://xmldata.qrz.com/xml/current/?s=$freshKey&callsign=$encodedCall",
              "application/xml,text/xml",
            )
          if (retryXml.isSuccess) {
            return@withContext parseQrzXml(retryXml.getOrThrow(), callsign, profileUrl, now)
          }
        }
      }
      parsed
    }

  private suspend fun authenticate(): Result<String> {
    val user = URLEncoder.encode(BuildConfig.QRZ_USERNAME.trim(), "UTF-8")
    val pass = URLEncoder.encode(BuildConfig.QRZ_PASSWORD.trim(), "UTF-8")
    val authUrl = "https://xmldata.qrz.com/xml/current/?username=$user&password=$pass"
    return NetworkClient.getText(authUrl, "application/xml,text/xml").mapCatching { xml ->
      val fields = extractXmlTags(xml)
      val error = fields["Error"]
      if (!error.isNullOrBlank()) error(error)
      val key = fields["Key"] ?: error("Missing QRZ session key")
      cachedSessionKey = key
      key
    }
  }

  private fun parseQrzXml(
    xml: String,
    requestedCallsign: String,
    profileUrl: String,
    now: Long,
  ): QrzLookupResult {
    val tags = extractXmlTags(xml)
    val error = tags["Error"]
    if (!error.isNullOrBlank()) {
      return QrzLookupResult(
        callsign = requestedCallsign,
        fullName = null,
        cityState = null,
        country = null,
        gridSquare = null,
        licenseClass = null,
        email = null,
        imageUrl = null,
        profileUrl = profileUrl,
        apiAuthorized = true,
        statusMessage = error,
        lookedUpAtMillis = now,
      )
    }

    val fullName = listOfNotNull(tags["fname"], tags["name"]).joinToString(" ").ifBlank { null }
    val cityState = listOfNotNull(tags["addr2"], tags["state"]).joinToString(", ").ifBlank { null }
    return QrzLookupResult(
      callsign = tags["call"]?.uppercase() ?: requestedCallsign,
      fullName = fullName,
      cityState = cityState,
      country = tags["country"],
      gridSquare = tags["grid"]?.uppercase(),
      licenseClass = tags["class"],
      email = tags["email"],
      imageUrl = tags["image"],
      profileUrl = profileUrl,
      apiAuthorized = true,
      statusMessage = "Verified via QRZ XML API",
      lookedUpAtMillis = now,
    )
  }

  // Forward-compatible XML tag extractor: ignores unknown elements safely per QRZ spec.
  private fun extractXmlTags(xml: String): Map<String, String> {
    val map = mutableMapOf<String, String>()
    runCatching {
      val factory = XmlPullParserFactory.newInstance()
      val parser = factory.newPullParser()
      parser.setInput(StringReader(xml))
      var currentTag: String? = null
      var eventType = parser.eventType
      while (eventType != XmlPullParser.END_DOCUMENT) {
        when (eventType) {
          XmlPullParser.START_TAG -> currentTag = parser.name
          XmlPullParser.TEXT -> {
            val tag = currentTag
            val text = parser.text?.trim()
            if (!tag.isNullOrBlank() && !text.isNullOrBlank()) {
              map[tag] = text
            }
          }
          XmlPullParser.END_TAG -> currentTag = null
        }
        eventType = parser.next()
      }
    }
    return map
  }
}
