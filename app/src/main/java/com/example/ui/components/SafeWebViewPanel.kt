package com.example.ui.components

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun SafeWebViewPanel(
  url: String,
  title: String,
  modifier: Modifier = Modifier,
  allowFullscreen: Boolean = true,
  testTagPrefix: String = "webview",
) {
  val context = LocalContext.current
  var isFullscreen by remember { mutableStateOf(false) }
  var isLoading by remember(url) { mutableStateOf(true) }
  var loadError by remember(url) { mutableStateOf<String?>(null) }
  var webViewRef by remember { mutableStateOf<WebView?>(null) }

  Surface(
    modifier = modifier,
    shape = MaterialTheme.shapes.medium,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    color = MaterialTheme.colorScheme.surface,
  ) {
    Column(modifier = Modifier.fillMaxSize()) {
      Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = title,
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.weight(1f),
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
          IconButton(
            onClick = {
              loadError = null
              webViewRef?.reload()
            },
            modifier = Modifier.testTag("${testTagPrefix}_reload_button"),
          ) {
            Icon(Icons.Default.Refresh, contentDescription = "Reload $title")
          }
          if (allowFullscreen) {
            IconButton(
              onClick = { isFullscreen = true },
              modifier = Modifier.testTag("${testTagPrefix}_fullscreen_button"),
            ) {
              Icon(Icons.Default.Fullscreen, contentDescription = "Fullscreen $title")
            }
          }
          IconButton(
            onClick = { openExternalUrl(context, url) },
            modifier = Modifier.testTag("${testTagPrefix}_external_button"),
          ) {
            Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = "Open $title in browser")
          }
        }
      }

      if (isLoading && loadError == null) {
        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
      }

      Box(modifier = Modifier.fillMaxSize()) {
        if (loadError != null) {
          Column(
            modifier = Modifier.fillMaxSize().padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
          ) {
            Text(
              text = "Embedded view unavailable",
              style = MaterialTheme.typography.titleSmall,
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
              text = loadError ?: "Site blocked embedding or offline.",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(12.dp))
            Button(
              onClick = { openExternalUrl(context, url) },
              modifier = Modifier.testTag("${testTagPrefix}_fallback_open_button"),
            ) {
              Icon(
                Icons.AutoMirrored.Filled.OpenInNew,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
              )
              Spacer(modifier = Modifier.width(6.dp))
              Text("Open in Browser")
            }
          }
        } else {
          AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { ctx ->
              WebView(ctx).apply {
                settings.javaScriptEnabled = true
                settings.domStorageEnabled = true
                settings.setSupportZoom(true)
                settings.builtInZoomControls = true
                settings.displayZoomControls = false
                settings.loadWithOverviewMode = true
                settings.useWideViewPort = true
                webChromeClient = WebChromeClient()
                webViewClient =
                  object : WebViewClient() {
                    override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                      isLoading = true
                      loadError = null
                    }

                    override fun onPageFinished(view: WebView?, url: String?) {
                      isLoading = false
                    }

                    override fun onReceivedError(
                      view: WebView?,
                      request: WebResourceRequest?,
                      error: WebResourceError?,
                    ) {
                      if (request?.isForMainFrame == true) {
                        isLoading = false
                        loadError = error?.description?.toString() ?: "Unable to load page"
                      }
                    }
                  }
                loadUrl(url)
                webViewRef = this
              }
            },
            update = { view ->
              if (view.url != url && loadError == null) {
                view.loadUrl(url)
              }
            },
          )
        }
      }
    }
  }

  if (isFullscreen) {
    Dialog(
      onDismissRequest = { isFullscreen = false },
      properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
      Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(modifier = Modifier.fillMaxSize()) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(text = title, style = MaterialTheme.typography.titleMedium)
            Row {
              IconButton(onClick = { openExternalUrl(context, url) }) {
                Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = "Open in browser")
              }
              IconButton(
                onClick = { isFullscreen = false },
                modifier = Modifier.testTag("${testTagPrefix}_exit_fullscreen_button"),
              ) {
                Icon(Icons.Default.FullscreenExit, contentDescription = "Exit fullscreen")
              }
            }
          }
          AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { ctx ->
              WebView(ctx).apply {
                settings.javaScriptEnabled = true
                settings.domStorageEnabled = true
                settings.setSupportZoom(true)
                settings.builtInZoomControls = true
                settings.displayZoomControls = false
                settings.loadWithOverviewMode = true
                settings.useWideViewPort = true
                webViewClient = WebViewClient()
                loadUrl(url)
              }
            },
          )
        }
      }
    }
  }
}
