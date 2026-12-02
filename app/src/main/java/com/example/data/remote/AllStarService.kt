package com.example.data.remote

import com.example.data.model.AllStarNodeStatus
import com.example.data.model.ConnectedNodeInfo
import com.example.data.model.DataFreshness
import com.example.data.model.FeedMetadata
import com.example.data.model.W7RptNetworkState
import org.json.JSONArray
import org.json.JSONObject
import org.jsoup.Jsoup

class AllStarService {

  companion object {
    val TRACKED_NODES =
      listOf(
        "42230" to "Primary National Hub (Public Nets & Monitoring)",
        "47366" to "High Desert Regional Hub / P25 Link",
      )
    const val W7RPT_URL = "https://w7rpt.sincityrepeaters.com/"
  }

  suspend fun fetchNetworkState(): W7RptNetworkState {
    val now = System.currentTimeMillis()
    val w7rptHtmlResult = NetworkClient.getText(W7RPT_URL, "text/html,application/json,*/*")
    val allmonApiResult =
      NetworkClient.getText("${W7RPT_URL}allmon3/master/api/nodes", "application/json")
        .recoverCatching {
          NetworkClient.getText("${W7RPT_URL}api/nodes", "application/json").getOrThrow()
        }

    val allmonMap =
      allmonApiResult.getOrNull()?.let { parseAllmonJson(it) } ?: emptyMap()
    val htmlSummary = w7rptHtmlResult.getOrNull()?.let { parseW7RptHtml(it) }

    val nodeStatuses =
      TRACKED_NODES.map { (nodeId, role) ->
        val statsUrl = "https://stats.allstarlink.org/api/stats/$nodeId"
        val statsRes = NetworkClient.getText(statsUrl, "application/json")
        val allmonNode = allmonMap[nodeId]

        if (allmonNode != null) {
          allmonNode.copy(
            feedRole = role,
            metadata =
              FeedMetadata(
                freshness = DataFreshness.LIVE,
                sourceName = "w7rpt.sincityrepeaters.com",
                sourceUrl = W7RPT_URL,
                updatedAtMillis = now,
              ),
          )
        } else if (statsRes.isSuccess) {
          parseStatsApiNode(
            nodeId = nodeId,
            role = role,
            rawJson = statsRes.getOrThrow(),
            sourceUrl = statsUrl,
            fetchedAt = now,
            htmlHint = htmlSummary,
          )
        } else {
          val reason =
            statsRes.exceptionOrNull()?.message
              ?: w7rptHtmlResult.exceptionOrNull()?.message
              ?: "Public telemetry endpoint unreachable"
          AllStarNodeStatus(
            nodeId = nodeId,
            label = "W7RPT Hub $nodeId",
            feedRole = role,
            isOnline = null,
            isKeyed = null,
            currentTransmittingStations = emptyList(),
            connectedNodes = emptyList(),
            recentActivity =
              listOfNotNull(
                htmlSummary?.takeIf { it.isNotBlank() },
                "Live node status unavailable: $reason",
              ),
            metadata =
              FeedMetadata(
                freshness = DataFreshness.UNAVAILABLE,
                sourceName = "AllStarLink Stats / W7RPT",
                sourceUrl = W7RPT_URL,
                updatedAtMillis = now,
                detailMessage = reason,
              ),
          )
        }
      }

    val anyLive = nodeStatuses.any { it.metadata.freshness == DataFreshness.LIVE }
    return W7RptNetworkState(
      nodes = nodeStatuses,
      overallMetadata =
        FeedMetadata(
          freshness = if (anyLive) DataFreshness.LIVE else DataFreshness.UNAVAILABLE,
          sourceName = "W7RPT & AllStarLink Stats",
          sourceUrl = W7RPT_URL,
          updatedAtMillis = now,
          detailMessage =
            if (anyLive) null else "Open w7rpt.sincityrepeaters.com directly if network-blocked",
        ),
    )
  }

  private fun parseAllmonJson(raw: String): Map<String, AllStarNodeStatus> {
    val now = System.currentTimeMillis()
    val result = mutableMapOf<String, AllStarNodeStatus>()
    runCatching {
      val root = JSONObject(raw)
      val nodesObj = root.optJSONObject("nodes") ?: root
      val keys = nodesObj.keys()
      while (keys.hasNext()) {
        val nodeKey = keys.next()
        val obj = nodesObj.optJSONObject(nodeKey) ?: continue
        val info = obj.optString("info", "W7RPT Node $nodeKey")
        val keyed = obj.optBoolean("keyed", false) || obj.optInt("keyed", 0) == 1
        val remoteNodes = mutableListOf<ConnectedNodeInfo>()
        val txStations = mutableListOf<String>()

        val conns = obj.optJSONArray("remote_nodes") ?: obj.optJSONArray("links")
        if (conns != null) {
          for (i in 0 until conns.length()) {
            val c = conns.optJSONObject(i) ?: continue
            val cid = c.optString("node", c.optString("id", ""))
            if (cid.isBlank()) continue
            val cKeyed = c.optBoolean("keyed", false) || c.optInt("keyed", 0) == 1
            val call = c.optString("callsign", "").ifBlank { null }
            val desc = c.optString("info", c.optString("description", "")).ifBlank { null }
            if (cKeyed) {
              txStations += listOfNotNull(call, "Node $cid").joinToString(" · ")
            }
            remoteNodes +=
              ConnectedNodeInfo(
                nodeId = cid,
                callsign = call,
                description = desc,
                mode = c.optString("mode", "").ifBlank { null },
                direction = c.optString("direction", "").ifBlank { null },
                elapsed = c.optString("elapsed", "").ifBlank { null },
                isKeyed = cKeyed,
              )
          }
        }

        result[nodeKey] =
          AllStarNodeStatus(
            nodeId = nodeKey,
            label = info,
            feedRole = "",
            isOnline = true,
            isKeyed = keyed,
            currentTransmittingStations = txStations,
            connectedNodes = remoteNodes,
            recentActivity = emptyList(),
            metadata =
              FeedMetadata(
                freshness = DataFreshness.LIVE,
                sourceName = "w7rpt.sincityrepeaters.com",
                sourceUrl = W7RPT_URL,
                updatedAtMillis = now,
              ),
          )
      }
    }
    return result
  }

  private fun parseStatsApiNode(
    nodeId: String,
    role: String,
    rawJson: String,
    sourceUrl: String,
    fetchedAt: Long,
    htmlHint: String?,
  ): AllStarNodeStatus {
    return runCatching {
      val root = JSONObject(rawJson)
      val stats = root.optJSONObject("stats")
      val data = stats?.optJSONObject("data") ?: root.optJSONObject("data") ?: root
      val nodeObj = root.optJSONObject("node")

      val callsign =
        nodeObj?.optString("callsign")?.takeIf { it.isNotBlank() }
          ?: data.optString("callsign").takeIf { it.isNotBlank() }
          ?: "W7RPT"
      val location =
        nodeObj?.optString("location")?.takeIf { it.isNotBlank() }
          ?: data.optString("location").takeIf { it.isNotBlank() }
          ?: "Las Vegas, NV"

      val keyed =
        when {
          data.has("keyed") -> data.optBoolean("keyed", false) || data.optInt("keyed", 0) == 1
          data.has("tx") -> data.optBoolean("tx", false)
          else -> null
        }

      val linksList = mutableListOf<ConnectedNodeInfo>()
      val linksAny = data.opt("links")
      when (linksAny) {
        is JSONArray -> {
          for (i in 0 until linksAny.length()) {
            val elem = linksAny.opt(i)
            when (elem) {
              is JSONObject -> {
                val nid = elem.optString("node", elem.optString("id", ""))
                if (nid.isNotBlank()) {
                  linksList +=
                    ConnectedNodeInfo(
                      nodeId = nid,
                      callsign = elem.optString("callsign", "").ifBlank { null },
                      description = elem.optString("location", "").ifBlank { null },
                      mode = elem.optString("mode", "").ifBlank { null },
                      direction = elem.optString("direction", "").ifBlank { null },
                      elapsed = elem.optString("elapsed", "").ifBlank { null },
                      isKeyed = elem.optBoolean("keyed", false),
                    )
                }
              }
              is Number, is String -> {
                val nid = elem.toString().trim()
                if (nid.isNotBlank()) {
                  linksList += ConnectedNodeInfo(nid, null, null, null, null, null, false)
                }
              }
            }
          }
        }
        is String -> {
          linksAny
            .split(",")
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .forEach { nid ->
              linksList += ConnectedNodeInfo(nid, null, null, null, null, null, false)
            }
        }
      }

      val recent = mutableListOf<String>()
      val lastKeyed = data.optString("last_keyed", "").trim()
      if (lastKeyed.isNotBlank() && lastKeyed != "0" && lastKeyed != "null") {
        recent += "Last keyed: $lastKeyed"
      }
      val totx = data.optString("totx", "").trim()
      if (totx.isNotBlank() && totx != "null") {
        recent += "Total TX time: $totx"
      }
      val uptime = data.optString("uptime", "").trim()
      if (uptime.isNotBlank() && uptime != "null") {
        recent += "Uptime: $uptime"
      }
      if (!htmlHint.isNullOrBlank()) {
        recent += htmlHint
      }

      val txStations =
        linksList
          .filter { it.isKeyed }
          .map { listOfNotNull(it.callsign, "Node ${it.nodeId}").joinToString(" · ") }

      AllStarNodeStatus(
        nodeId = nodeId,
        label = "$callsign · $location",
        feedRole = role,
        isOnline = data.length() > 0,
        isKeyed = keyed,
        currentTransmittingStations = txStations,
        connectedNodes = linksList,
        recentActivity = recent,
        metadata =
          FeedMetadata(
            freshness = DataFreshness.LIVE,
            sourceName = "stats.allstarlink.org",
            sourceUrl = sourceUrl,
            updatedAtMillis = fetchedAt,
          ),
      )
    }.getOrElse { err ->
      AllStarNodeStatus(
        nodeId = nodeId,
        label = "W7RPT Hub $nodeId",
        feedRole = role,
        isOnline = null,
        isKeyed = null,
        currentTransmittingStations = emptyList(),
        connectedNodes = emptyList(),
        recentActivity = listOf("Stats parse note: ${err.message ?: "unexpected format"}"),
        metadata =
          FeedMetadata(
            freshness = DataFreshness.UNAVAILABLE,
            sourceName = "stats.allstarlink.org",
            sourceUrl = sourceUrl,
            updatedAtMillis = fetchedAt,
            detailMessage = err.message,
          ),
      )
    }
  }

  private fun parseW7RptHtml(html: String): String? {
    return runCatching {
      val doc = Jsoup.parse(html)
      val title = doc.title().trim()
      if (title.isNotBlank()) "W7RPT Portal: $title" else null
    }.getOrNull()
  }
}
