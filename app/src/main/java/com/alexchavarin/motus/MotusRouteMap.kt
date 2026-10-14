package com.alexchavarin.motus

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import org.osmdroid.config.Configuration
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Polyline

/** Real street map for locally stored GPS points; no simulated coordinates. */
@Composable
fun MotusRouteMap(points: List<Pair<Double, Double>>, modifier: Modifier = Modifier) {
    val ctx = LocalContext.current
    val map = remember(ctx) {
        Configuration.getInstance().userAgentValue = ctx.packageName + " MOTUS-alpha-map"
        MapView(ctx).apply {
            setTileSource(TileSourceFactory.MAPNIK)
            setMultiTouchControls(true)
            setMinZoomLevel(3.0)
            setMaxZoomLevel(18.0)
            if (points.isEmpty()) {
                // World overview while seeking GPS. No fabricated user marker.
                controller.setZoom(2.0)
                controller.setCenter(GeoPoint(0.0, 0.0))
            } else {
                controller.setZoom(15.0)
                controller.setCenter(GeoPoint(points.last().first, points.last().second))
            }
        }
    }
    var lastFittedCount by remember(map) { mutableIntStateOf(0) }
    val track = remember(map) { Polyline().also {
        it.outlinePaint.color = android.graphics.Color.rgb(255, 106, 26)
        it.outlinePaint.strokeWidth = 10f
        map.overlays.add(it)
    } }
    AndroidView(factory = { map },
        modifier = modifier.fillMaxWidth().height(240.dp).clip(RoundedCornerShape(24.dp)),
        update = { view ->
            val gps = points.map { GeoPoint(it.first, it.second) }
            track.setPoints(gps)
            // Refit occasionally instead of on every sensor update, which caused
            // repeated rapid zooms and unnecessary tile downloads.
            if (gps.size >= 2 && (lastFittedCount < 2 || gps.size >= lastFittedCount + 10)) {
                val bbox = org.osmdroid.util.BoundingBox.fromGeoPoints(gps)
                view.zoomToBoundingBox(bbox, true, 50)
                lastFittedCount = gps.size
            } else if (lastFittedCount == 0) {
                view.controller.setCenter(gps.last())
                lastFittedCount = 1
            }
            view.invalidate()
        },
        onRelease = { it.onDetach() }
    )
    Text("© OpenStreetMap contributors · Se cargan mosaicos de internet.",
        fontSize = 10.sp, color = MotusStyle.current.text.copy(alpha = .7f))
}
