package com.otokutuk.app.scan

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.ImageProxy
import androidx.camera.view.LifecycleCameraController
import androidx.camera.view.PreviewView
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.Text
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import com.otokutuk.app.R
import com.otokutuk.app.domain.formatDate
import com.otokutuk.app.domain.formatNumber
import com.otokutuk.app.ui.*
import java.time.LocalDate

/** Rebuilds printed rows: ML Kit often returns a label and its value as separate blocks. */
private fun rows(text: Text): List<String> {
    val lines = text.textBlocks.flatMap { it.lines }.filter { it.boundingBox != null }.sortedBy { it.boundingBox!!.centerY() }
    val rows = mutableListOf<MutableList<Text.Line>>()
    for (line in lines) {
        val box = line.boundingBox!!
        val row = rows.lastOrNull()?.takeIf { box.centerY() - it.first().boundingBox!!.centerY() < box.height() * 0.6 }
        if (row != null) row.add(line) else rows.add(mutableListOf(line))
    }
    return rows.map { row -> row.sortedBy { it.boundingBox!!.left }.joinToString(" ") { it.text } }
}

@Composable
fun ReceiptScanner(currency: String, today: LocalDate, onClose: () -> Unit, onApply: (Receipt) -> Unit) {
    Dialog(onClose, DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        DialogSystemBars(true)
        Content(currency, today, onClose, onApply)
    }
}

@Composable
private fun Content(currency: String, today: LocalDate, onClose: () -> Unit, onApply: (Receipt) -> Unit) {
    val p = LocalPalette.current
    val context = LocalContext.current
    val owner = LocalLifecycleOwner.current
    val light = Color(0xFFF4F4F5)
    val dim = Color(0xFFCBD5E1)
    val panel = Color.White.copy(alpha = 0.12f)

    var granted by remember {
        mutableStateOf(ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED)
    }
    var cameraOn by remember { mutableStateOf(granted) }
    var picked by remember { mutableStateOf<android.graphics.Bitmap?>(null) }
    var busy by remember { mutableStateOf(false) }
    var result by remember { mutableStateOf<Receipt?>(null) }
    var message by remember { mutableStateOf("Fişi çerçeve içine hizalayıp \"Fişi Tara ve Oku\"ya basın.") }

    val camera = remember { LifecycleCameraController(context) }
    val recognizer = remember { TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS) }
    DisposableEffect(Unit) {
        onDispose {
            camera.unbind()
            recognizer.close()
        }
    }
    LaunchedEffect(cameraOn) {
        if (cameraOn) {
            camera.setEnabledUseCases(androidx.camera.view.CameraController.IMAGE_CAPTURE)
            camera.bindToLifecycle(owner)
        } else {
            camera.unbind()
        }
    }

    fun fail(text: String) {
        busy = false
        message = text
    }

    fun recognize(image: InputImage, done: () -> Unit = {}) {
        recognizer.process(image)
            .addOnSuccessListener { text ->
                val receipt = ReceiptParser.parse(rows(text))
                if (receipt.isEmpty) fail("Fişte tutar veya litre okunamadı. Daha yakından ve düz çekip tekrar deneyin.")
                else {
                    busy = false
                    result = receipt
                    message = "Okuma tamamlandı! Değerleri fişle karşılaştırıp forma aktarın."
                }
            }
            .addOnFailureListener { fail("Fiş okunamadı. Tekrar deneyin.") }
            .addOnCompleteListener { done() }
    }

    fun read(uri: Uri) {
        try {
            val image = InputImage.fromFilePath(context, uri)
            picked = image.bitmapInternal
            cameraOn = false
            busy = true
            result = null
            message = "Fiş metni ve tutarlar okunuyor..."
            recognize(image)
        } catch (e: java.io.IOException) {
            fail("Görsel açılamadı.")
        }
    }

    fun capture() {
        busy = true
        result = null
        message = "Fiş metni ve tutarlar okunuyor..."
        camera.takePicture(
            ContextCompat.getMainExecutor(context),
            object : ImageCapture.OnImageCapturedCallback() {
                @androidx.annotation.OptIn(androidx.camera.core.ExperimentalGetImage::class)
                override fun onCaptureSuccess(proxy: ImageProxy) {
                    val media = proxy.image ?: return fail("Fotoğraf alınamadı.").also { proxy.close() }
                    recognize(InputImage.fromMediaImage(media, proxy.imageInfo.rotationDegrees)) { proxy.close() }
                }

                override fun onError(exception: ImageCaptureException) = fail("Fotoğraf alınamadı.")
            },
        )
    }

    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        granted = it
        cameraOn = it
        if (!it) message = "Kamera izni verilmedi. Galeriden bir fiş fotoğrafı seçebilirsiniz."
    }
    val gallery = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { it?.let(::read) }
    LaunchedEffect(Unit) { if (!granted) permission.launch(Manifest.permission.CAMERA) }

    Column(Modifier.fillMaxSize().background(Color(0xFF09090B)).systemBarsPadding()) {
        Row(Modifier.padding(horizontal = 16.dp, vertical = 10.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
            Lucide(R.drawable.ic_scan_line, 16.dp, p.accent)
            Label("Yakıt Fişi Tara", 14, FontWeight.Bold, light, Modifier.weight(1f))
            Button("Kapat", icon = R.drawable.ic_x, background = panel, content = light, onClick = onClose)
        }
        Column(
            Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp),
            Arrangement.spacedBy(14.dp), Alignment.CenterHorizontally,
        ) {
            Box(Modifier.widthIn(max = 300.dp).fillMaxWidth().aspectRatio(3f / 4f).box(Color(0xFF141418), panel), Alignment.Center) {
                val bitmap = picked
                when {
                    cameraOn -> AndroidView(
                        { PreviewView(it).apply { controller = camera; implementationMode = PreviewView.ImplementationMode.COMPATIBLE } },
                        Modifier.fillMaxSize(),
                    )
                    bitmap != null -> Image(bitmap.asImageBitmap(), "Seçilen fiş görseli", Modifier.fillMaxSize(), contentScale = ContentScale.Fit)
                    else -> Label("Kamera kapalı", 12, color = dim)
                }
                val at by rememberInfiniteTransition("scan").animateFloat(
                    0.08f, 0.88f, infiniteRepeatable(tween(800), RepeatMode.Reverse), "laser",
                )
                Canvas(Modifier.fillMaxSize().padding(14.dp)) {
                    val arm = 24.dp.toPx()
                    val w = 4.dp.toPx()
                    listOf(Offset.Zero to Offset(1f, 1f), Offset(size.width, 0f) to Offset(-1f, 1f),
                        Offset(0f, size.height) to Offset(1f, -1f), Offset(size.width, size.height) to Offset(-1f, -1f))
                        .forEach { (corner, dir) ->
                            drawLine(p.accent, corner, corner.copy(x = corner.x + arm * dir.x), w)
                            drawLine(p.accent, corner, corner.copy(y = corner.y + arm * dir.y), w)
                        }
                    if (busy) drawLine(p.accent, Offset(0f, size.height * at), Offset(size.width, size.height * at), 2.dp.toPx())
                }
            }
            Label(message, 12, color = dim, align = TextAlign.Center)
            result?.let { r ->
                Column(Modifier.widthIn(max = 300.dp).fillMaxWidth().box(Color.White.copy(alpha = 0.08f), panel).padding(12.dp), Arrangement.spacedBy(8.dp)) {
                    listOf(
                        "İstasyon" to r.station,
                        "Tarih" to r.date?.let { formatDate(it.toString()) },
                        "Litre" to r.liters?.let { "${formatNumber(it, 2)} L" },
                        "Birim Fiyat" to r.unitPrice?.let { "$currency${formatNumber(it, 2)}/L" },
                        "Toplam Tutar" to r.amount?.let { "$currency${formatNumber(it, 2)}" },
                    ).forEach { (label, value) ->
                        Row {
                            Label(label, 12, color = dim, modifier = Modifier.weight(1f))
                            Label(value ?: "okunamadı", 12, FontWeight.Bold, light)
                        }
                    }
                }
            }
        }
        Column(Modifier.padding(16.dp), Arrangement.spacedBy(8.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button("Kamera", Modifier.weight(1f), R.drawable.ic_camera, panel, light) {
                    picked = null
                    result = null
                    if (granted) cameraOn = true else permission.launch(Manifest.permission.CAMERA)
                }
                Button("Fotoğraf", Modifier.weight(1f), R.drawable.ic_image, panel, light) {
                    gallery.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                }
            }
            val r = result
            if (r != null) {
                Button("Bilgileri Forma Aktar", Modifier.fillMaxWidth(), R.drawable.ic_check) { onApply(r) }
                if (cameraOn) Button("Tekrar Tara", Modifier.fillMaxWidth(), R.drawable.ic_scan_line, panel, light, enabled = !busy) { capture() }
            } else {
                Button("Fişi Tara ve Oku", Modifier.fillMaxWidth(), R.drawable.ic_scan_line, enabled = cameraOn && !busy) { capture() }
            }
        }
    }
}
