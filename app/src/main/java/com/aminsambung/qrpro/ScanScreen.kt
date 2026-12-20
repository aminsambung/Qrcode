package com.aminsambung.qrpro

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.util.Patterns
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.*
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.common.InputImage
import java.util.concurrent.Executors

@OptIn(ExperimentalGetImage::class)
@Composable
fun ScanScreen(onClose: () -> Unit) {
    val ctx = LocalContext.current
    val owner = LocalLifecycleOwner.current

    var granted by remember {
        mutableStateOf(ContextCompat.checkSelfPermission(ctx, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED)
    }
    val permLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted = it }
    LaunchedEffect(Unit) { if (!granted) permLauncher.launch(Manifest.permission.CAMERA) }

    var result by remember { mutableStateOf<String?>(null) }
    var torch by remember { mutableStateOf(false) }
    var front by remember { mutableStateOf(false) }
    var camera by remember { mutableStateOf<Camera?>(null) }

    val scanner = remember { BarcodeScanning.getClient() }
    val executor = remember { Executors.newSingleThreadExecutor() }
    DisposableEffect(Unit) { onDispose { scanner.close(); executor.shutdown() } }

    val previewView = remember {
        PreviewView(ctx).apply { scaleType = PreviewView.ScaleType.FILL_CENTER }
    }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            try {
                scanner.process(InputImage.fromFilePath(ctx, uri)).addOnSuccessListener { list ->
                    val v = list.firstOrNull()?.rawValue
                    if (v != null) result = v
                    else Toast.makeText(ctx, "QR tidak ditemukan di gambar", Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                Toast.makeText(ctx, "Gagal membaca gambar", Toast.LENGTH_SHORT).show()
            }
        }
    }

    LaunchedEffect(granted, front) {
        if (!granted) return@LaunchedEffect
        val future = ProcessCameraProvider.getInstance(ctx)
        future.addListener({
            val provider = future.get()
            val preview = Preview.Builder().build().also { it.setSurfaceProvider(previewView.surfaceProvider) }
            val analysis = ImageAnalysis.Builder()
                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                .build()
            analysis.setAnalyzer(executor) { proxy ->
                val media = proxy.image
                if (media == null || result != null) {
                    proxy.close()
                } else {
                    val img = InputImage.fromMediaImage(media, proxy.imageInfo.rotationDegrees)
                    scanner.process(img)
                        .addOnSuccessListener { list ->
                            val v = list.firstOrNull()?.rawValue
                            if (v != null && result == null) result = v
                        }
                        .addOnCompleteListener { proxy.close() }
                }
            }
            val sel = if (front) CameraSelector.DEFAULT_FRONT_CAMERA else CameraSelector.DEFAULT_BACK_CAMERA
            try {
                provider.unbindAll()
                camera = provider.bindToLifecycle(owner, sel, preview, analysis)
            } catch (e: Exception) { /* kamera tidak tersedia */ }
        }, ContextCompat.getMainExecutor(ctx))
    }

    LaunchedEffect(torch, camera) { camera?.cameraControl?.enableTorch(torch) }

    Box(Modifier.fillMaxSize().background(Color.Black)) {
        if (granted) {
            AndroidView(factory = { previewView }, modifier = Modifier.fillMaxSize())
        } else {
            Text(
                "Izin kamera diperlukan untuk scan",
                color = Muted, modifier = Modifier.align(Alignment.Center)
            )
        }

        Box(
            Modifier.align(Alignment.Center).size(250.dp)
                .border(2.dp, Color.White.copy(alpha = 0.7f), RoundedCornerShape(24.dp))
        )

        Row(
            Modifier.fillMaxWidth().background(Color.Black.copy(alpha = 0.45f))
                .padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconTxt("✕", onClose)
            Text(
                "Scan QR / Barcode", color = Color.White, fontWeight = FontWeight.SemiBold,
                fontSize = 18.sp, modifier = Modifier.weight(1f).padding(start = 8.dp)
            )
            IconTxt("🖼") { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }
            IconTxt(if (torch) "🔦" else "💡") { torch = !torch }
            IconTxt("🔄") { front = !front }
        }

        Text(
            "Arahkan kamera ke QR Code / Barcode",
            color = Color.White, fontSize = 14.sp,
            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 48.dp)
                .clip(RoundedCornerShape(12.dp)).background(Color.Black.copy(alpha = 0.5f))
                .padding(horizontal = 16.dp, vertical = 10.dp)
        )
    }

    result?.let { text -> ResultDialog(ctx, text) { result = null } }
}

@Composable
private fun IconTxt(t: String, onClick: () -> Unit) {
    Box(
        Modifier.size(44.dp).clip(RoundedCornerShape(12.dp)).clickable { onClick() },
        contentAlignment = Alignment.Center
    ) { Text(t, fontSize = 20.sp, color = Color.White) }
}

@Composable
private fun ResultDialog(ctx: Context, text: String, onDismiss: () -> Unit) {
    val isUrl = text.startsWith("http://") || text.startsWith("https://") || Patterns.WEB_URL.matcher(text).matches()
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Card,
        title = { Text("Hasil Scan", color = Color.White) },
        text = { Text(text, color = Color(0xFFDDDDDD)) },
        confirmButton = {
            Row {
                if (isUrl) TextButton(onClick = {
                    val u = if (text.startsWith("http")) text else "https://$text"
                    try { ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(u)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
                    catch (e: Exception) { Toast.makeText(ctx, "Tidak bisa membuka", Toast.LENGTH_SHORT).show() }
                }) { Text("Buka") }
                TextButton(onClick = {
                    val cm = ctx.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    cm.setPrimaryClip(ClipData.newPlainText("QR", text))
                    Toast.makeText(ctx, "Disalin", Toast.LENGTH_SHORT).show()
                }) { Text("Salin") }
                TextButton(onClick = {
                    val i = Intent(Intent.ACTION_SEND).apply { type = "text/plain"; putExtra(Intent.EXTRA_TEXT, text) }
                    ctx.startActivity(Intent.createChooser(i, "Bagikan").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                }) { Text("Bagikan") }
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Tutup") } }
    )
}
