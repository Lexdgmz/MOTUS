package com.alexchavarin.motus

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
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
    if (points.isEmpty()) {
        Text("El mapa aparecerá cuando el GPS registre la primera posición.",
            color = MotusStyle.current.text.copy(alpha = .7f), fontSize = 12.sp)
        return
    }
    val ctx = LocalContext.current
    val map = remember(ctx) {
        Configuration.getInstance().userAgentValue = ctx.packageName + " MOTUS-alpha-map"
        MapView(ctx).apply {
            setTileSource(TileSourceFactory.MAPNIK)
            setMultiTouchControls(true)
            controller.setZoom(15.0)
        }
    }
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
            if (gps.size >= 2) {
                val bbox = org.osmdroid.util.BoundingBox.fromGeoPoints(gps)
                view.zoomToBoundingBox(bbox, true, 50)
            } else {
                view.controller.setCenter(gps.last())
            }
            view.invalidate()
        },
        onRelease = { it.onDetach() }
    )
    Text("© OpenStreetMap contributors · Se cargan mosaicos de internet.",
        fontSize = 10.sp, color = MotusStyle.current.text.copy(alpha = .7f))
}
