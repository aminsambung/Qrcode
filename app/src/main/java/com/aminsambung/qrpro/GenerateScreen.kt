package com.aminsambung.qrpro

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val qrColors = listOf(0xFF000000, 0xFF2196F3, 0xFFF44336, 0xFF4CAF50, 0xFF9C27B0).map { it.toInt() }
private val bgColors = listOf(0xFFFFFFFF, 0xFFF2F2F2, 0xFFFFF9C4, 0xFFFCE4EC, 0xFFE0F2F1, 0xFFE3F2FD).map { it.toInt() }
private val frameColors = listOf(0xFF2196F3, 0xFFF44336, 0xFF4CAF50, 0xFF9C27B0, 0xFF000000).map { it.toInt() }
private val labelColors = listOf(0xFF000000, 0xFF2196F3, 0xFFF44336, 0xFF9C27B0).map { it.toInt() }
private val templates = listOf("Tanpa", "Titik", "Bintang", "Hati", "Bulat")
private val sizes = listOf(500, 800, 1000, 1500)

@Composable
fun GenerateScreen(onBack: () -> Unit) {
    val ctx = LocalContext.current

    var text by remember { mutableStateOf("") }
    var label by remember { mutableStateOf("") }
    var fgIdx by remember { mutableIntStateOf(0) }       // 5 = gradient
    var bgIdx by remember { mutableIntStateOf(0) }
    var frameIdx by remember { mutableIntStateOf(-1) }   // -1 tanpa
    var tpl by remember { mutableIntStateOf(0) }
    var size by remember { mutableIntStateOf(800) }
    var png by remember { mutableStateOf(true) }
    var lblIdx by remember { mutableIntStateOf(0) }
    var useLogo by remember { mutableStateOf(false) }
    var logo by remember { mutableStateOf<Bitmap?>(null) }
    var result by remember { mutableStateOf<Bitmap?>(null) }

    val logoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            try {
                ctx.contentResolver.openInputStream(uri)?.use { logo = BitmapFactory.decodeStream(it) }
                useLogo = true
            } catch (e: Exception) {
                Toast.makeText(ctx, "Gagal memuat logo", Toast.LENGTH_SHORT).show()
            }
        }
    }

    fun generate() {
        if (text.isBlank()) {
            Toast.makeText(ctx, "Isi teks / URL dulu", Toast.LENGTH_SHORT).show(); return
        }
        try {
            result = QrGenerator.generate(
                QrConfig(
                    text = text.trim(), label = label.trim(),
                    fg = qrColors[fgIdx.coerceAtMost(4)], gradient = fgIdx == 5,
                    bg = bgColors[bgIdx], frame = frameColors.getOrNull(frameIdx),
                    template = tpl, size = size, labelColor = labelColors[lblIdx],
                    logo = if (useLogo) logo else null
                )
            )
        } catch (e: Exception) {
            Toast.makeText(ctx, "Teks terlalu panjang / gagal membuat QR", Toast.LENGTH_SHORT).show()
        }
    }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).background(Card).clickable { onBack() },
                contentAlignment = Alignment.Center
            ) { Text("←", color = Color.White, fontSize = 18.sp) }
            Text("Buat QR Code", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(start = 14.dp))
        }
        Spacer(Modifier.height(18.dp))

        QrField(text, "Masukkan teks / URL") { text = it }
        Spacer(Modifier.height(10.dp))
        QrField(label, "Label (opsional): Scan Me") { label = it }
        Spacer(Modifier.height(18.dp))

        Box(
            Modifier.align(Alignment.CenterHorizontally).size(280.dp)
                .clip(RoundedCornerShape(20.dp)).background(Color.White),
            contentAlignment = Alignment.Center
        ) {
            val r = result
            if (r != null) Image(r.asImageBitmap(), "QR", Modifier.fillMaxSize())
            else Text("Pratinjau QR", color = Color(0xFFBBBBBB))
        }

        Section("Warna QR")
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            qrColors.forEachIndexed { i, c -> Swatch(Color(c), fgIdx == i) { fgIdx = i } }
            Box(
                Modifier.size(44.dp).clip(RoundedCornerShape(12.dp))
                    .background(Brush.linearGradient(listOf(Color(0xFF2196F3), Color(0xFF9C27B0), Color(0xFFE91E63))))
                    .then(if (fgIdx == 5) Modifier.border(2.dp, Color.White, RoundedCornerShape(12.dp)) else Modifier)
                    .clickable { fgIdx = 5 }
            )
        }

        Section("Background")
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            bgColors.forEachIndexed { i, c -> Swatch(Color(c), bgIdx == i) { bgIdx = i } }
        }

        Section("Frame")
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically) {
            Chip("Tanpa", frameIdx == -1) { frameIdx = -1 }
            frameColors.forEachIndexed { i, c -> Swatch(Color(c), frameIdx == i) { frameIdx = i } }
        }

        Section("Template")
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            templates.forEachIndexed { i, t -> Chip(t, tpl == i) { tpl = i } }
        }

        Section("Ukuran Output")
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            sizes.forEach { s -> Chip("$s", size == s) { size = s } }
        }

        Section("Format Output")
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Chip("PNG", png) { png = true }
            Chip("JPG", !png) { png = false }
        }

        Section("Warna Label")
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            labelColors.forEachIndexed { i, c -> Swatch(Color(c), lblIdx == i) { lblIdx = i } }
        }

        Section("Logo Tengah")
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Tampilkan logo di tengah QR", color = Muted, modifier = Modifier.weight(1f))
            Switch(checked = useLogo, onCheckedChange = {
                if (it && logo == null) logoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                else useLogo = it
            })
        }
        Spacer(Modifier.height(10.dp))
        FilledTonalButton(
            onClick = { logoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
            modifier = Modifier.fillMaxWidth().height(50.dp), shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.filledTonalButtonColors(containerColor = Card, contentColor = Color.White)
        ) { Text("Pilih logo dari galeri") }

        Spacer(Modifier.height(24.dp))
        Button(
            onClick = { generate() }, modifier = Modifier.fillMaxWidth().height(54.dp),
            shape = RoundedCornerShape(16.dp)
        ) { Text("Generate QR", fontWeight = FontWeight.SemiBold) }
        Spacer(Modifier.height(10.dp))
        FilledTonalButton(
            onClick = {
                val r = result
                if (r == null) Toast.makeText(ctx, "Generate QR dulu", Toast.LENGTH_SHORT).show()
                else Toast.makeText(
                    ctx, if (Storage.saveToGallery(ctx, r, png)) "Tersimpan di galeri" else "Gagal menyimpan",
                    Toast.LENGTH_SHORT
                ).show()
            },
            modifier = Modifier.fillMaxWidth().height(54.dp), shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.filledTonalButtonColors(containerColor = Card, contentColor = Color.White)
        ) { Text("Simpan ke galeri") }
        Spacer(Modifier.height(10.dp))
        FilledTonalButton(
            onClick = {
                val r = result
                if (r == null) Toast.makeText(ctx, "Generate QR dulu", Toast.LENGTH_SHORT).show()
                else Storage.share(ctx, r, png)
            },
            modifier = Modifier.fillMaxWidth().height(54.dp), shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.filledTonalButtonColors(containerColor = Card, contentColor = Color.White)
        ) { Text("Bagikan") }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun QrField(value: String, hint: String, onChange: (String) -> Unit) {
    OutlinedTextField(
        value = value, onValueChange = onChange, singleLine = true,
        placeholder = { Text(hint, color = Muted) },
        modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = Card, unfocusedContainerColor = Card,
            focusedBorderColor = Accent, unfocusedBorderColor = Color.Transparent,
            focusedTextColor = Color.White, unfocusedTextColor = Color.White
        )
    )
}

@Composable
private fun Section(t: String) {
    Spacer(Modifier.height(22.dp))
    Text(t.uppercase(), color = Muted, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 1.sp)
    Spacer(Modifier.height(10.dp))
}

@Composable
private fun Swatch(c: Color, selected: Boolean, onClick: () -> Unit) {
    Box(
        Modifier.size(44.dp).clip(RoundedCornerShape(12.dp)).background(c)
            .border(if (selected) 2.dp else 1.dp, if (selected) Color.White else Color(0xFF333336), RoundedCornerShape(12.dp))
            .clickable { onClick() }
    )
}

@Composable
private fun Chip(t: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        Modifier.height(44.dp).clip(RoundedCornerShape(12.dp))
            .background(if (selected) Accent else Card)
            .clickable { onClick() }.padding(horizontal = 18.dp),
        contentAlignment = Alignment.Center
    ) { Text(t, color = Color.White, fontWeight = FontWeight.Medium) }
}
