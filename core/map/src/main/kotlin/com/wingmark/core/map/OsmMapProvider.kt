package com.wingmark.core.map

import android.content.Intent
import android.graphics.Color
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker

/** Интерактивная карта OpenStreetMap без ключа API; для свежих тайлов нужна сеть. */
class OsmMapProvider : MapProvider {
    override val implementation: MapImplementation = MapImplementation.OpenStreetMap

    override fun canShowInteractiveMap(isNetworkAvailable: Boolean): Boolean = isNetworkAvailable

    @Composable
    override fun MapView(
        state: MapViewState,
        modifier: Modifier,
        onPinClick: (MapPin) -> Unit,
        onMapClick: ((latitude: Double, longitude: Double) -> Unit)?,
        showExternalMapsLink: Boolean,
    ) {
        val context = LocalContext.current
        val lifecycleOwner = LocalLifecycleOwner.current
        var mapView by remember { mutableStateOf<MapView?>(null) }
        var appliedCameraKey by remember { mutableStateOf<String?>(null) }

        DisposableEffect(lifecycleOwner, mapView) {
            val view = mapView
            val observer =
                LifecycleEventObserver { _, event ->
                    when (event) {
                        Lifecycle.Event.ON_RESUME -> view?.onResume()
                        Lifecycle.Event.ON_PAUSE -> view?.onPause()
                        else -> Unit
                    }
                }
            lifecycleOwner.lifecycle.addObserver(observer)
            onDispose {
                lifecycleOwner.lifecycle.removeObserver(observer)
                view?.onPause()
            }
        }

        Column(modifier = modifier.fillMaxSize()) {
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                AndroidView(
                    modifier = Modifier.fillMaxSize(),
                    factory = { ctx ->
                        MapView(ctx).apply {
                            setTileSource(TileSourceFactory.MAPNIK)
                            setMultiTouchControls(true)
                            isTilesScaledToDpi = true
                            minZoomLevel = 3.0
                            maxZoomLevel = 19.0
                            setDestroyMode(false)
                            controller.setZoom(MapCamera.DEFAULT_ZOOM.toDouble())
                            onResume()
                            mapView = this
                        }
                    },
                    update = { view ->
                        view.post {
                            if (!view.isAttachedToWindow) return@post
                            runCatching {
                                appliedCameraKey =
                                    applyMapState(
                                        view,
                                        state,
                                        onPinClick,
                                        onMapClick,
                                        appliedCameraKey,
                                    )
                            }
                        }
                    },
                    onRelease = { view ->
                        runCatching { view.onPause() }
                        runCatching { view.onDetach() }
                    },
                )
                Text(
                    text = "© OpenStreetMap",
                    color = androidx.compose.ui.graphics.Color.DarkGray,
                    modifier =
                        Modifier
                            .align(Alignment.BottomStart)
                            .padding(8.dp),
                )
            }
            if (showExternalMapsLink) state.camera?.let { camera ->
                Row(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .padding(end = 8.dp, bottom = 4.dp),
                    horizontalArrangement = Arrangement.End,
                ) {
                    TextButton(
                        onClick = {
                            val uri =
                                Uri.parse(
                                    externalMapsUri(
                                        latitude = camera.latitude,
                                        longitude = camera.longitude,
                                    ),
                                )
                            context.startActivity(
                                Intent(Intent.ACTION_VIEW, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                            )
                        },
                    ) {
                        Text("Открыть в картах")
                    }
                }
            }
        }
    }

    override fun externalMapsUri(
        latitude: Double,
        longitude: Double,
        zoom: Int,
    ): String = OpenStreetMapLinks.uri(latitude, longitude, zoom)
}

private fun applyMapState(
    mapView: MapView,
    state: MapViewState,
    onPinClick: (MapPin) -> Unit,
    onMapClick: ((latitude: Double, longitude: Double) -> Unit)?,
    appliedCameraKey: String?,
): String? {
    val cameraKey = state.camera?.let { "${it.latitude},${it.longitude},${it.zoom}" }
    if (cameraKey != null && appliedCameraKey != cameraKey) {
        val camera = state.camera
        mapView.controller.setZoom(camera.zoom.toDouble())
        mapView.controller.setCenter(GeoPoint(camera.latitude, camera.longitude))
    }
    if (mapView.handler == null) return appliedCameraKey
    mapView.overlays.removeAll { it is Marker || it is org.osmdroid.views.overlay.MapEventsOverlay }
    if (onMapClick != null) {
        val events =
            org.osmdroid.views.overlay.MapEventsOverlay(
                object : org.osmdroid.events.MapEventsReceiver {
                    override fun singleTapConfirmedHelper(p: GeoPoint): Boolean {
                        onMapClick(p.latitude, p.longitude)
                        return true
                    }

                    override fun longPressHelper(p: GeoPoint): Boolean = false
                },
            )
        mapView.overlays.add(events)
    }
    mapView.overlays.removeAll { it is Marker }
    state.pins.forEach { pin ->
        val marker =
            Marker(mapView).apply {
                position = GeoPoint(pin.latitude, pin.longitude)
                title = pin.title ?: "Встреча"
                setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                setOnMarkerClickListener { _, _ ->
                    onPinClick(pin)
                    true
                }
            }
        marker.icon?.setTint(Color.parseColor("#0A8F63"))
        mapView.overlays.add(marker)
    }
    mapView.invalidate()
    return cameraKey ?: appliedCameraKey
}
