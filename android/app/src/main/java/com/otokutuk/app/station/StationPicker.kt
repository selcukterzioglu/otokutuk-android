package com.otokutuk.app.station

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.drawable.GradientDrawable
import android.location.LocationManager
import android.view.MotionEvent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.core.location.LocationManagerCompat
import com.otokutuk.app.R
import com.otokutuk.app.data.GeoLocation
import com.otokutuk.app.ui.*
import org.osmdroid.config.Configuration
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.CustomZoomButtonsController
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.CopyrightOverlay
import org.osmdroid.views.overlay.Marker

private val DEFAULT = GeoPoint(41.0332, 29.1741) // Çekmeköy

@SuppressLint("MissingPermission")
private fun locate(context: Context, onResult: (GeoPoint?) -> Unit) {
    val manager = context.getSystemService(LocationManager::class.java)
    val fine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
    val providers = listOfNotNull(
        "fused".takeIf { android.os.Build.VERSION.SDK_INT >= 31 },
        LocationManager.NETWORK_PROVIDER,
        LocationManager.GPS_PROVIDER.takeIf { fine },
    ).filter { it in manager.allProviders && manager.isProviderEnabled(it) }
    val last = providers.firstNotNullOfOrNull { manager.getLastKnownLocation(it) }
    if (last != null && System.currentTimeMillis() - last.time < 120_000) return onResult(GeoPoint(last.latitude, last.longitude))
    val provider = providers.firstOrNull() ?: return onResult(null)
    var done = false
    val cancel = android.os.CancellationSignal()
    val handler = android.os.Handler(android.os.Looper.getMainLooper())
    fun finish(point: GeoPoint?) {
        if (done) return
        done = true
        cancel.cancel()
        onResult(point)
    }
    handler.postDelayed({ finish(last?.let { GeoPoint(it.latitude, it.longitude) }) }, 8000)
    LocationManagerCompat.getCurrentLocation(manager, provider, cancel, ContextCompat.getMainExecutor(context)) { l ->
        finish((l ?: last)?.let { GeoPoint(it.latitude, it.longitude) })
    }
}

@Composable
fun StationPicker(initial: GeoLocation?, onClose: () -> Unit, onPick: (Station) -> Unit) {
    Dialog(onClose, DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        DialogSystemBars(LocalPalette.current.dark)
        Content(initial, onClose, onPick)
    }
}

@Composable
private fun Content(initial: GeoLocation?, onClose: () -> Unit, onPick: (Station) -> Unit) {
    val p = LocalPalette.current
    val context = LocalContext.current
    val saved = initial?.let { if (it.lat != null && it.lng != null) GeoPoint(it.lat, it.lng) else null }
    var center by remember { mutableStateOf(saved ?: DEFAULT) }
    var subtitle by remember { mutableStateOf(if (saved != null) "Kayıtlı konum çevresindeki istasyonlar" else "Konumunuz alınıyor...") }
    var ready by remember { mutableStateOf(saved != null) }
    var stations by remember { mutableStateOf<List<Station>?>(null) }
    var failed by remember { mutableStateOf(false) }
    var selected by remember { mutableStateOf<Station?>(null) }
    var attempt by remember { mutableIntStateOf(0) }

    fun useLocation() {
        subtitle = "Konumunuz alınıyor..."
        locate(context) { point ->
            if (point != null) {
                center = point
                subtitle = "Mevcut konumunuz çevresindeki istasyonlar"
            } else {
                subtitle = "Konum alınamadı — Çekmeköy gösteriliyor"
            }
            ready = true
        }
    }

    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { result ->
        if (result.values.any { it }) useLocation() else {
            subtitle = "Konum izni yok — Çekmeköy gösteriliyor"
            ready = true
        }
    }
    val askLocation = { permission.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)) }
    LaunchedEffect(Unit) { if (saved == null) askLocation() }

    LaunchedEffect(center, ready, attempt) {
        if (!ready) return@LaunchedEffect
        stations = null
        selected = null
        failed = false
        try {
            stations = Stations.nearby(center.latitude, center.longitude)
            selected = stations?.firstOrNull()
        } catch (e: java.io.IOException) {
            failed = true
        } catch (e: RuntimeException) {
            failed = true
        }
    }

    val map = remember {
        Configuration.getInstance().userAgentValue = context.packageName
        MapView(context).apply {
            setTileSource(TileSourceFactory.MAPNIK)
            setMultiTouchControls(true)
            zoomController.setVisibility(CustomZoomButtonsController.Visibility.NEVER)
            controller.setZoom(14.5)
            controller.setCenter(center)
            setOnTouchListener { view, event ->
                if (event.action == MotionEvent.ACTION_DOWN) view.parent?.requestDisallowInterceptTouchEvent(true)
                false
            }
        }
    }
    DisposableEffect(map) {
        map.onResume()
        onDispose {
            map.onPause()
            map.onDetach()
        }
    }
    LaunchedEffect(center) { map.controller.setCenter(center) }
    LaunchedEffect(stations, center) {
        map.overlays.clear()
        map.overlays.add(CopyrightOverlay(context))
        val density = context.resources.displayMetrics.density
        fun dot(color: Int, dp: Int) = GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setColor(color)
            setStroke((2.5f * density).toInt(), android.graphics.Color.WHITE)
            setSize((dp * density).toInt(), (dp * density).toInt())
        }
        fun marker(point: GeoPoint, label: String, icon: GradientDrawable) = Marker(map).apply {
            position = point
            title = label
            this.icon = icon
            setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
            map.overlays.add(this)
        }
        marker(center, "Konumunuz", dot(0xFF2563EB.toInt(), 16))
        stations?.forEach { s ->
            marker(GeoPoint(s.lat, s.lng), s.name, dot(0xFFEA580C.toInt(), 24)).setOnMarkerClickListener { m, _ ->
                selected = s
                m.showInfoWindow()
                true
            }
        }
        map.invalidate()
    }

    Column(Modifier.fillMaxSize().background(p.bg)) {
        Column(Modifier.background(p.surface).statusBarsPadding()) {
            Row(Modifier.padding(horizontal = 16.dp, vertical = 10.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
                IconTile(R.drawable.ic_map_pin, p.accent, p.accentSoft, 32.dp)
                Column(Modifier.weight(1f)) {
                    Label("İstasyon Seç", 14, FontWeight.ExtraBold)
                    Muted(subtitle, maxLines = 1)
                }
                SquareButton(R.drawable.ic_locate_fixed, "Mevcut konumumu bul", p.accent) { askLocation() }
                SquareButton(R.drawable.ic_x, "Haritayı kapat", onClick = onClose)
            }
            HorizontalDivider(color = p.border)
        }
        AndroidView({ map }, Modifier.fillMaxWidth().height(280.dp).clipToBounds())

        Box(Modifier.weight(1f).fillMaxWidth()) {
            val list = stations
            when {
                failed -> Column(Modifier.align(Alignment.Center).padding(24.dp), Arrangement.spacedBy(10.dp), Alignment.CenterHorizontally) {
                    Muted("İstasyonlar alınamadı. İnternet bağlantınızı kontrol edin.", 12)
                    SecondaryButton("Tekrar Dene", icon = R.drawable.ic_rotate_ccw) { attempt++ }
                }
                list == null -> CircularProgressIndicator(Modifier.align(Alignment.Center), color = p.accent)
                list.isEmpty() -> Muted("5 km içinde istasyon bulunamadı.", 12, Modifier.align(Alignment.Center))
                else -> LazyColumn(contentPadding = PaddingValues(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(list) { s ->
                        val on = s == selected
                        Row(
                            Modifier.fillMaxWidth().box(if (on) p.accentSoft else p.surface, if (on) p.accent else p.border)
                                .clickable {
                                    selected = s
                                    map.controller.animateTo(GeoPoint(s.lat, s.lng))
                                }.padding(12.dp),
                            Arrangement.spacedBy(12.dp), Alignment.CenterVertically,
                        ) {
                            IconTile(R.drawable.ic_fuel, p.accent, p.accentSoft, 36.dp)
                            Column(Modifier.weight(1f)) {
                                Label(s.name, 12, FontWeight.ExtraBold, maxLines = 1)
                                if (s.area.isNotBlank()) Muted(s.area, maxLines = 1)
                            }
                            Chip(s.distance, p.text, p.surface2)
                        }
                    }
                }
            }
        }
        Column(Modifier.background(p.surface).navigationBarsPadding()) {
            HorizontalDivider(color = p.border)
            Button(
                selected?.let { "${it.name} Seç" } ?: "İstasyon Seç",
                Modifier.fillMaxWidth().padding(14.dp), R.drawable.ic_check, enabled = selected != null,
            ) { selected?.let(onPick) }
        }
    }
}
