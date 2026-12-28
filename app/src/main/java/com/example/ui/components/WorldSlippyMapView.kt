package com.example.ui.components

import android.annotation.SuppressLint
import android.webkit.JavascriptInterface
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.ui.theme.EdaInk
import org.json.JSONArray
import org.json.JSONObject

/**
 * Lightweight, zero-dependency, full-world interactive OpenStreetMap viewer.
 * Supports drag/pan across all continents, pinch-to-zoom, tap-to-pick coordinates,
 * and real-radius delivery zone overlays scaled accurately at every zoom level.
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun WorldSlippyMapView(
    centerLat: Double,
    centerLon: Double,
    zoom: Int,
    pinLat: Double,
    pinLon: Double,
    pinColorHex: String = "#1D1D22",
    zones: List<DeliveryZone> = emptyList(),
    flyToRequestKey: Any? = null,
    onMapTap: (lat: Double, lon: Double) -> Unit,
    modifier: Modifier = Modifier
) {
    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    var pageReady by remember { mutableStateOf(false) }
    val latestOnMapTap by rememberUpdatedState(onMapTap)

    val zonesJson = remember(zones) {
        val arr = JSONArray()
        zones.forEach { z ->
            if (z.enabled) {
                arr.put(
                    JSONObject()
                        .put("lat", z.lat)
                        .put("lon", z.lon)
                        .put("radiusKm", z.radiusKm)
                        .put("name", z.name)
                )
            }
        }
        arr.toString()
    }

    LaunchedEffect(pageReady, zonesJson, webViewRef) {
        if (pageReady) {
            val escaped = JSONObject.quote(zonesJson)
            webViewRef?.evaluateJavascript("window.mapSetZones($escaped);", null)
        }
    }

    LaunchedEffect(pageReady, pinLat, pinLon, pinColorHex, webViewRef) {
        if (pageReady) {
            val escapedColor = JSONObject.quote(pinColorHex)
            webViewRef?.evaluateJavascript("window.mapSetPin($pinLat, $pinLon, $escapedColor);", null)
        }
    }

    LaunchedEffect(pageReady, flyToRequestKey, webViewRef) {
        if (pageReady && flyToRequestKey != null) {
            webViewRef?.evaluateJavascript("window.mapFlyTo($centerLat, $centerLon, $zoom);", null)
        }
    }

    Box(modifier = modifier.background(Color(0xFFDDE8F0))) {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { ctx ->
                WebView(ctx).apply {
                    settings.javaScriptEnabled = true
                    settings.domStorageEnabled = true
                    settings.allowFileAccess = false
                    settings.allowContentAccess = false
                    settings.mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                    settings.cacheMode = WebSettings.LOAD_DEFAULT
                    settings.userAgentString = "${settings.userAgentString} BorrasonDeliveryApp/1.0"

                    addJavascriptInterface(
                        object {
                            @JavascriptInterface
                            fun onMapTap(lat: Double, lon: Double) {
                                post { latestOnMapTap(lat, lon) }
                            }
                        },
                        "AndroidMap"
                    )

                    webViewClient = object : WebViewClient() {
                        override fun onPageFinished(view: WebView?, url: String?) {
                            super.onPageFinished(view, url)
                            pageReady = true
                            val escapedZones = JSONObject.quote(zonesJson)
                            val escapedColor = JSONObject.quote(pinColorHex)
                            view?.evaluateJavascript(
                                "window.mapInit($centerLat, $centerLon, $zoom, $pinLat, $pinLon, $escapedColor, $escapedZones);",
                                null
                            )
                        }
                    }

                    loadDataWithBaseURL(
                        "https://borrason.local/",
                        WORLD_MAP_HTML,
                        "text/html",
                        "UTF-8",
                        null
                    )
                    webViewRef = this
                }
            },
            onRelease = { wv ->
                wv.stopLoading()
                wv.destroy()
                webViewRef = null
            }
        )

        // Zoom + World Reset controls
        Column(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = Color.White,
                shadowElevation = 3.dp,
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .clickable {
                        webViewRef?.evaluateJavascript("window.mapZoomBy(1);", null)
                    }
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.Add, contentDescription = "Yaqinlashtirish", tint = EdaInk, modifier = Modifier.size(20.dp))
                }
            }
            Surface(
                shape = CircleShape,
                color = Color.White,
                shadowElevation = 3.dp,
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .clickable {
                        webViewRef?.evaluateJavascript("window.mapZoomBy(-1);", null)
                    }
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.Remove, contentDescription = "Uzoqlashtirish", tint = EdaInk, modifier = Modifier.size(20.dp))
                }
            }
            Surface(
                shape = CircleShape,
                color = Color.White,
                shadowElevation = 3.dp,
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .clickable {
                        webViewRef?.evaluateJavascript("window.mapFlyTo(30.0, 20.0, 2);", null)
                    }
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.Public, contentDescription = "Butun dunyo xaritasi", tint = EdaInk, modifier = Modifier.size(20.dp))
                }
            }
        }
    }
}

private const val WORLD_MAP_HTML = """<!DOCTYPE html>
<html>
<head>
<meta charset="utf-8" />
<meta name="viewport" content="width=device-width,initial-scale=1.0,maximum-scale=1.0,user-scalable=no" />
<style>
  html, body { margin:0; padding:0; width:100%; height:100%; overflow:hidden; background:#dde8f0; touch-action:none; font-family:sans-serif; }
  canvas { display:block; width:100%; height:100%; }
  .attr { position:fixed; bottom:3px; left:6px; font-size:9px; color:#334; background:rgba(255,255,255,0.75); padding:1px 5px; border-radius:4px; pointer-events:none; }
</style>
</head>
<body>
<canvas id="m"></canvas>
<div class="attr">© OpenStreetMap</div>
<script>
(function(){
  const canvas = document.getElementById('m');
  const ctx = canvas.getContext('2d');
  const tileCache = new Map();
  let cLat = 41.2995, cLon = 69.2401, zoom = 11;
  let pinLat = 41.2995, pinLon = 69.2401, pinColor = '#1D1D22';
  let zones = [];
  let dpr = window.devicePixelRatio || 1;
  let W = 0, H = 0;

  function resize() {
    dpr = window.devicePixelRatio || 1;
    W = window.innerWidth;
    H = window.innerHeight;
    canvas.width = Math.max(1, Math.floor(W * dpr));
    canvas.height = Math.max(1, Math.floor(H * dpr));
    ctx.setTransform(dpr, 0, 0, dpr, 0, 0);
    render();
  }
  window.addEventListener('resize', resize);

  function clampLat(lat) { return Math.max(-84, Math.min(84, lat)); }
  function normLon(lon) { return ((((lon + 180) % 360) + 360) % 360) - 180; }
  function latLonToWorld(lat, lon, z) {
    const scale = 256 * Math.pow(2, z);
    const x = ((lon + 180) / 360) * scale;
    const rad = clampLat(lat) * Math.PI / 180;
    const y = (0.5 - Math.log((1 + Math.sin(rad)) / (1 - Math.sin(rad))) / (4 * Math.PI)) * scale;
    return { x, y };
  }
  function worldToLatLon(x, y, z) {
    const scale = 256 * Math.pow(2, z);
    const lon = normLon((x / scale) * 360 - 180);
    const n = Math.PI - (2 * Math.PI * y) / scale;
    const lat = clampLat(180 / Math.PI * Math.atan(0.5 * (Math.exp(n) - Math.exp(-n))));
    return { lat, lon };
  }
  function kmToPixels(km, lat, z) {
    const metersPerPx = 156543.03392 * Math.cos(lat * Math.PI / 180) / Math.pow(2, z);
    return Math.max(6, (km * 1000) / Math.max(0.01, metersPerPx));
  }

  function getTile(z, x, y) {
    const n = Math.pow(2, z);
    const wx = ((x % n) + n) % n;
    if (y < 0 || y >= n) return null;
    const key = z + '/' + wx + '/' + y;
    let img = tileCache.get(key);
    if (!img) {
      img = new Image();
      img.crossOrigin = 'anonymous';
      img.onload = render;
      img.src = 'https://tile.openstreetmap.org/' + key + '.png';
      tileCache.set(key, img);
      if (tileCache.size > 160) {
        const firstKey = tileCache.keys().next().value;
        tileCache.delete(firstKey);
      }
    }
    return img;
  }

  function render() {
    if (!W || !H) return;
    ctx.fillStyle = '#dde8f0';
    ctx.fillRect(0, 0, W, H);
    const center = latLonToWorld(cLat, cLon, zoom);
    const minX = Math.floor((center.x - W / 2) / 256);
    const maxX = Math.floor((center.x + W / 2) / 256);
    const minY = Math.floor((center.y - H / 2) / 256);
    const maxY = Math.floor((center.y + H / 2) / 256);

    for (let tx = minX; tx <= maxX; tx++) {
      for (let ty = minY; ty <= maxY; ty++) {
        const img = getTile(zoom, tx, ty);
        const dx = Math.floor(tx * 256 - center.x + W / 2);
        const dy = Math.floor(ty * 256 - center.y + H / 2);
        if (img && img.complete && img.naturalWidth > 0) {
          ctx.drawImage(img, dx, dy, 256, 256);
        } else {
          ctx.fillStyle = '#e7eef2';
          ctx.fillRect(dx, dy, 256, 256);
          ctx.strokeStyle = '#d3dee5';
          ctx.strokeRect(dx, dy, 256, 256);
        }
      }
    }

    // Draw enabled delivery zones (real geographic radius)
    zones.forEach(function(z){
      const wp = latLonToWorld(z.lat, z.lon, zoom);
      const sx = wp.x - center.x + W / 2;
      const sy = wp.y - center.y + H / 2;
      const r = kmToPixels(z.radiusKm || 25, z.lat, zoom);
      ctx.beginPath();
      ctx.arc(sx, sy, r, 0, Math.PI * 2);
      ctx.fillStyle = 'rgba(22, 163, 74, 0.22)';
      ctx.fill();
      ctx.lineWidth = 2;
      ctx.strokeStyle = 'rgba(22, 163, 74, 0.85)';
      ctx.stroke();

      // Zone center dot
      ctx.beginPath();
      ctx.arc(sx, sy, 6, 0, Math.PI * 2);
      ctx.fillStyle = '#16A34A';
      ctx.fill();
      ctx.lineWidth = 2;
      ctx.strokeStyle = '#FFFFFF';
      ctx.stroke();

      if (z.name) {
        ctx.font = 'bold 11px sans-serif';
        const tw = ctx.measureText(z.name).width;
        ctx.fillStyle = 'rgba(22, 163, 74, 0.92)';
        const bx = sx - tw/2 - 6, by = sy - 26;
        ctx.beginPath();
        ctx.roundRect(bx, by, tw + 12, 18, 9);
        ctx.fill();
        ctx.fillStyle = '#FFFFFF';
        ctx.fillText(z.name, sx - tw/2, by + 13);
      }
    });

    // Draw active pin marker
    const pp = latLonToWorld(pinLat, pinLon, zoom);
    const px = pp.x - center.x + W / 2;
    const py = pp.y - center.y + H / 2;
    ctx.beginPath();
    ctx.arc(px, py, 11, 0, Math.PI * 2);
    ctx.fillStyle = 'rgba(0,0,0,0.16)';
    ctx.fill();
    // Teardrop pin
    ctx.beginPath();
    ctx.moveTo(px, py);
    ctx.bezierCurveTo(px - 16, py - 18, px - 14, py - 38, px, py - 38);
    ctx.bezierCurveTo(px + 14, py - 38, px + 16, py - 18, px, py);
    ctx.closePath();
    ctx.fillStyle = pinColor;
    ctx.fill();
    ctx.lineWidth = 2.5;
    ctx.strokeStyle = '#FFFFFF';
    ctx.stroke();
    ctx.beginPath();
    ctx.arc(px, py - 24, 5.5, 0, Math.PI * 2);
    ctx.fillStyle = '#FFFFFF';
    ctx.fill();
  }

  // Pointer/Touch gestures (pan, pinch zoom, tap)
  let dragging = false, moved = false, startX = 0, startY = 0, lastX = 0, lastY = 0, startCenter = null;
  let pinchDist = 0, pinchStartZoom = zoom;

  function dist(t1, t2) { return Math.hypot(t1.clientX - t2.clientX, t1.clientY - t2.clientY); }

  canvas.addEventListener('touchstart', function(e){
    if (e.touches.length === 2) {
      dragging = false;
      pinchDist = dist(e.touches[0], e.touches[1]);
      pinchStartZoom = zoom;
      return;
    }
    if (e.touches.length === 1) {
      dragging = true;
      moved = false;
      startX = lastX = e.touches[0].clientX;
      startY = lastY = e.touches[0].clientY;
      startCenter = latLonToWorld(cLat, cLon, zoom);
    }
  }, { passive: false });

  canvas.addEventListener('touchmove', function(e){
    e.preventDefault();
    if (e.touches.length === 2 && pinchDist > 0) {
      const nd = dist(e.touches[0], e.touches[1]);
      const delta = Math.round(Math.log2(nd / pinchDist));
      const nz = Math.max(2, Math.min(18, pinchStartZoom + delta));
      if (nz !== zoom) { zoom = nz; render(); }
      return;
    }
    if (dragging && e.touches.length === 1) {
      const x = e.touches[0].clientX;
      const y = e.touches[0].clientY;
      if (Math.hypot(x - startX, y - startY) > 7) moved = true;
      const dx = x - startX;
      const dy = y - startY;
      const ll = worldToLatLon(startCenter.x - dx, startCenter.y - dy, zoom);
      cLat = ll.lat;
      cLon = ll.lon;
      lastX = x; lastY = y;
      render();
    }
  }, { passive: false });

  canvas.addEventListener('touchend', function(e){
    if (dragging && !moved && e.touches.length === 0) {
      const center = latLonToWorld(cLat, cLon, zoom);
      const wx = center.x + (lastX - W / 2);
      const wy = center.y + (lastY - H / 2);
      const ll = worldToLatLon(wx, wy, zoom);
      pinLat = ll.lat;
      pinLon = ll.lon;
      render();
      if (window.AndroidMap && window.AndroidMap.onMapTap) {
        window.AndroidMap.onMapTap(ll.lat, ll.lon);
      }
    }
    dragging = false;
  });

  // Mouse fallback (for emulator/desktop preview)
  let mDown = false;
  canvas.addEventListener('mousedown', function(e){
    mDown = true; moved = false; startX = lastX = e.clientX; startY = lastY = e.clientY;
    startCenter = latLonToWorld(cLat, cLon, zoom);
  });
  window.addEventListener('mousemove', function(e){
    if (!mDown) return;
    if (Math.hypot(e.clientX - startX, e.clientY - startY) > 6) moved = true;
    const ll = worldToLatLon(startCenter.x - (e.clientX - startX), startCenter.y - (e.clientY - startY), zoom);
    cLat = ll.lat; cLon = ll.lon; lastX = e.clientX; lastY = e.clientY;
    render();
  });
  window.addEventListener('mouseup', function(e){
    if (mDown && !moved) {
      const center = latLonToWorld(cLat, cLon, zoom);
      const ll = worldToLatLon(center.x + (e.clientX - W / 2), center.y + (e.clientY - H / 2), zoom);
      pinLat = ll.lat; pinLon = ll.lon; render();
      if (window.AndroidMap && window.AndroidMap.onMapTap) {
        window.AndroidMap.onMapTap(ll.lat, ll.lon);
      }
    }
    mDown = false;
  });

  window.mapInit = function(lat, lon, z, pLat, pLon, pCol, zJson) {
    cLat = lat; cLon = lon; zoom = Math.max(2, Math.min(18, z));
    pinLat = pLat; pinLon = pLon; pinColor = pCol || '#1D1D22';
    try { zones = JSON.parse(zJson || '[]'); } catch(_) { zones = []; }
    resize();
  };
  window.mapFlyTo = function(lat, lon, z) {
    cLat = clampLat(lat); cLon = normLon(lon);
    if (typeof z === 'number') zoom = Math.max(2, Math.min(18, z));
    render();
  };
  window.mapSetPin = function(lat, lon, col) {
    pinLat = clampLat(lat); pinLon = normLon(lon);
    if (col) pinColor = col;
    render();
  };
  window.mapSetZones = function(zJson) {
    try { zones = JSON.parse(zJson || '[]'); } catch(_) { zones = []; }
    render();
  };
  window.mapZoomBy = function(d) {
    zoom = Math.max(2, Math.min(18, zoom + d));
    render();
  };
  resize();
})();
</script>
</body>
</html>
"""
