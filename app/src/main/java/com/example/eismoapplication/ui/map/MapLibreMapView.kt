package com.example.eismoapplication.ui.map

import android.content.ComponentCallbacks2
import android.content.res.Configuration
import android.graphics.Color
import android.view.Gravity
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.eismoapplication.domain.model.RoadStation
import com.example.eismoapplication.domain.model.RoadSurface
import org.maplibre.android.camera.CameraPosition
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.MapView
import org.maplibre.android.maps.Style
import org.maplibre.android.style.expressions.Expression
import org.maplibre.android.style.layers.CircleLayer
import org.maplibre.android.style.layers.PropertyFactory
import org.maplibre.android.style.layers.SymbolLayer
import org.maplibre.android.style.sources.GeoJsonOptions
import org.maplibre.android.style.sources.GeoJsonSource
import org.maplibre.geojson.Feature
import org.maplibre.geojson.FeatureCollection
import org.maplibre.geojson.Point
import kotlin.math.min

private const val SOURCE_ID = "stations-source"
private const val LAYER_WARNING_RING = "stations-warning-ring"
private const val LAYER_UNCLUSTERED = "stations-unclustered"
private const val LAYER_CLUSTERS = "stations-clusters"
private const val LAYER_CLUSTER_COUNT = "stations-cluster-count"

// The map style only serves Noto Sans glyphs; the MapLibre default font is not available there.
private val CLUSTER_FONT_STACK = arrayOf("Noto Sans Bold")

private const val PROP_STATION_ID = "station_id"
private const val PROP_SURFACE_KEY = "surface_key"
private const val PROP_HAS_WARNING = "has_warning"

@Composable
fun MapLibreMapView(
    stations: List<RoadStation>,
    cameraState: MapCameraState,
    onStationClick: (String) -> Unit,
    onCameraMoved: (Double, Double, Double, Double, Double) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val density = LocalDensity.current

    val navBottomPx = WindowInsets.navigationBars.getBottom(density)
    val navLeftPx = WindowInsets.navigationBars.getLeft(density, androidx.compose.ui.unit.LayoutDirection.Ltr)
    val navRightPx = WindowInsets.navigationBars.getRight(density, androidx.compose.ui.unit.LayoutDirection.Ltr)
    val edgeMarginPx = with(density) { 12.dp.roundToPx() }

    val latestStations by rememberUpdatedState(stations)
    val latestOnStationClick by rememberUpdatedState(onStationClick)
    val latestOnCameraMoved by rememberUpdatedState(onCameraMoved)

    val mapView = remember {
        MapView(context).apply {
            onCreate(null)
        }
    }
    var mapLibreMap by remember { mutableStateOf<MapLibreMap?>(null) }
    var isStyleReady by remember { mutableStateOf(false) }

    DisposableEffect(lifecycleOwner, mapView) {
        var isDestroyed = false
        val lifecycleObserver = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> mapView.onStart()
                Lifecycle.Event.ON_RESUME -> mapView.onResume()
                Lifecycle.Event.ON_PAUSE -> mapView.onPause()
                Lifecycle.Event.ON_STOP -> mapView.onStop()
                Lifecycle.Event.ON_DESTROY -> {
                    if (!isDestroyed) {
                        isDestroyed = true
                        mapView.onDestroy()
                    }
                }
                else -> Unit
            }
        }
        val componentCallbacks = object : ComponentCallbacks2 {
            override fun onTrimMemory(level: Int) = Unit
            override fun onConfigurationChanged(newConfig: Configuration) = Unit
            override fun onLowMemory() {
                mapView.onLowMemory()
            }
        }

        lifecycleOwner.lifecycle.addObserver(lifecycleObserver)
        context.applicationContext.registerComponentCallbacks(componentCallbacks)

        onDispose {
            lifecycleOwner.lifecycle.removeObserver(lifecycleObserver)
            context.applicationContext.unregisterComponentCallbacks(componentCallbacks)
            if (!isDestroyed) {
                isDestroyed = true
                mapView.onStop()
                mapView.onDestroy()
            }
        }
    }

    AndroidView(
        factory = {
            mapView.getMapAsync { map ->
                mapLibreMap = map
                map.uiSettings.apply {
                    isAttributionEnabled = true
                    isLogoEnabled = true
                    attributionGravity = Gravity.BOTTOM or Gravity.START
                    logoGravity = Gravity.BOTTOM or Gravity.START
                    setLogoMargins(navLeftPx + edgeMarginPx, 0, 0, navBottomPx + edgeMarginPx)
                    setAttributionMargins(
                        navLeftPx + edgeMarginPx + with(density) { 96.dp.roundToPx() },
                        0,
                        navRightPx,
                        navBottomPx + edgeMarginPx
                    )
                    isCompassEnabled = false
                }

                map.moveCamera(
                    CameraUpdateFactory.newCameraPosition(
                        CameraPosition.Builder()
                            .target(LatLng(cameraState.latitude, cameraState.longitude))
                            .zoom(cameraState.zoom)
                            .tilt(cameraState.tilt)
                            .bearing(cameraState.bearing)
                            .build()
                    )
                )

                map.addOnCameraIdleListener {
                    val pos = map.cameraPosition
                    val target = pos.target ?: return@addOnCameraIdleListener
                    latestOnCameraMoved(
                        target.latitude,
                        target.longitude,
                        pos.zoom,
                        pos.bearing,
                        pos.tilt
                    )
                }

                map.addOnMapClickListener { latLng ->
                    val screenPoint = map.projection.toScreenLocation(latLng)
                    val stationFeatures = map.queryRenderedFeatures(
                        screenPoint,
                        LAYER_UNCLUSTERED,
                        LAYER_WARNING_RING
                    )
                    val tappedStation = stationFeatures.firstOrNull()
                    if (tappedStation != null && tappedStation.hasProperty(PROP_STATION_ID)) {
                        latestOnStationClick(tappedStation.getStringProperty(PROP_STATION_ID))
                        return@addOnMapClickListener true
                    }

                    val clusterFeatures = map.queryRenderedFeatures(screenPoint, LAYER_CLUSTERS)
                    val tappedCluster = clusterFeatures.firstOrNull()
                    val style = map.style
                    if (tappedCluster != null && style != null) {
                        val source = style.getSourceAs<GeoJsonSource>(SOURCE_ID)
                        val point = tappedCluster.geometry() as? Point
                        if (source != null && point != null) {
                            val expansionZoom = source.getClusterExpansionZoom(tappedCluster)
                            val targetZoom = min(expansionZoom + 0.5, 16.0)
                            map.animateCamera(
                                CameraUpdateFactory.newLatLngZoom(
                                    LatLng(point.latitude(), point.longitude()),
                                    targetZoom
                                )
                            )
                            return@addOnMapClickListener true
                        }
                    }
                    false
                }

                map.setStyle(MapVisuals.STYLE_URL) { style ->
                    setupStationLayers(style, buildStationsFeatureCollection(latestStations))
                    isStyleReady = true
                }
            }
            mapView
        },
        update = {
            if (isStyleReady) {
                mapLibreMap?.style?.getSourceAs<GeoJsonSource>(SOURCE_ID)?.setGeoJson(
                    buildStationsFeatureCollection(stations)
                )
            }
        },
        modifier = modifier
    )
}

private fun setupStationLayers(style: Style, initialCollection: FeatureCollection) {
    val options = GeoJsonOptions()
        .withCluster(true)
        .withClusterMaxZoom(11)
        .withClusterRadius(48)

    val source = GeoJsonSource(SOURCE_ID, initialCollection, options)
    style.addSource(source)

    val warningRingLayer = CircleLayer(LAYER_WARNING_RING, SOURCE_ID)
        .withFilter(
            Expression.all(
                Expression.not(Expression.has("point_count")),
                Expression.eq(Expression.get(PROP_HAS_WARNING), true)
            )
        )
        .withProperties(
            PropertyFactory.circleRadius(12.5f),
            PropertyFactory.circleColor(Color.TRANSPARENT),
            PropertyFactory.circleStrokeWidth(3f),
            PropertyFactory.circleStrokeColor(MapVisuals.WARNING_RING_HEX)
        )
    style.addLayer(warningRingLayer)

    val surfaceColorExpression = Expression.match(
        Expression.get(PROP_SURFACE_KEY),
        Expression.literal(MapVisuals.surfaceHex(RoadSurface.UNKNOWN)),
        Expression.stop(RoadSurface.DRY.name, MapVisuals.surfaceHex(RoadSurface.DRY)),
        Expression.stop(RoadSurface.DAMP.name, MapVisuals.surfaceHex(RoadSurface.DAMP)),
        Expression.stop(RoadSurface.WET.name, MapVisuals.surfaceHex(RoadSurface.WET)),
        Expression.stop(RoadSurface.SNOW.name, MapVisuals.surfaceHex(RoadSurface.SNOW)),
        Expression.stop(RoadSurface.SLUSH.name, MapVisuals.surfaceHex(RoadSurface.SLUSH)),
        Expression.stop(RoadSurface.UNKNOWN.name, MapVisuals.surfaceHex(RoadSurface.UNKNOWN))
    )

    val unclusteredLayer = CircleLayer(LAYER_UNCLUSTERED, SOURCE_ID)
        .withFilter(Expression.not(Expression.has("point_count")))
        .withProperties(
            PropertyFactory.circleRadius(8.5f),
            PropertyFactory.circleColor(surfaceColorExpression),
            PropertyFactory.circleStrokeWidth(2f),
            PropertyFactory.circleStrokeColor("#FFFFFF")
        )
    style.addLayer(unclusteredLayer)

    val pointCount = Expression.toNumber(Expression.get("point_count"))
    val clusterLayer = CircleLayer(LAYER_CLUSTERS, SOURCE_ID)
        .withFilter(Expression.has("point_count"))
        .withProperties(
            PropertyFactory.circleColor(
                Expression.step(
                    pointCount,
                    Expression.literal("#1976D2"),
                    Expression.stop(10, "#0288D1"),
                    Expression.stop(30, "#00695C"),
                    Expression.stop(75, "#4527A0")
                )
            ),
            PropertyFactory.circleRadius(
                Expression.step(
                    pointCount,
                    Expression.literal(18f),
                    Expression.stop(10, 22f),
                    Expression.stop(30, 26f),
                    Expression.stop(75, 30f)
                )
            ),
            PropertyFactory.circleStrokeWidth(2.5f),
            PropertyFactory.circleStrokeColor("#FFFFFF")
        )
    style.addLayer(clusterLayer)

    val clusterCountLayer = SymbolLayer(LAYER_CLUSTER_COUNT, SOURCE_ID)
        .withFilter(Expression.has("point_count"))
        .withProperties(
            PropertyFactory.textField(Expression.toString(Expression.get("point_count"))),
            PropertyFactory.textFont(CLUSTER_FONT_STACK),
            PropertyFactory.textSize(13f),
            PropertyFactory.textColor("#FFFFFF"),
            PropertyFactory.textAllowOverlap(true),
            PropertyFactory.textIgnorePlacement(true)
        )
    style.addLayer(clusterCountLayer)
}

private fun buildStationsFeatureCollection(stations: List<RoadStation>): FeatureCollection {
    val features = stations.map { station ->
        Feature.fromGeometry(Point.fromLngLat(station.longitude, station.latitude)).apply {
            addStringProperty(PROP_STATION_ID, station.id)
            addStringProperty(PROP_SURFACE_KEY, station.surface.name)
            addBooleanProperty(PROP_HAS_WARNING, station.hasActiveWarning)
        }
    }
    return FeatureCollection.fromFeatures(features)
}
