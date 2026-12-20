package com.aminsambung.qrpro

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

val Bg = Color(0xFF0F0F10)
val Card = Color(0xFF1A1A1C)
val Accent = Color(0xFF2196F3)
val Muted = Color(0xFF8E8E93)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(
                colorScheme = darkColorScheme(
                    primary = Accent, background = Bg, surface = Card, onPrimary = Color.White
                )
            ) { App() }
        }
    }
}

@Composable
fun App() {
    var screen by remember { mutableIntStateOf(0) }
    BackHandler(enabled = screen != 0) { screen = 0 }
    Surface(color = Bg, modifier = Modifier.fillMaxSize()) {
        when (screen) {
            0 -> Home { screen = it }
            1 -> ScanScreen { screen = 0 }
            else -> GenerateScreen { screen = 0 }
        }
    }
}

@Composable
fun Home(go: (Int) -> Unit) {
    Column(
        Modifier.fillMaxSize().padding(28.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("QR Pro", fontSize = 40.sp, fontWeight = FontWeight.Bold, color = Color.White)
        Spacer(Modifier.height(6.dp))
        Text("Scan  ·  Generate", color = Muted, fontSize = 16.sp)
        Spacer(Modifier.height(56.dp))
        Button(
            onClick = { go(1) },
            modifier = Modifier.fillMaxWidth().height(56.dp),
            shape = RoundedCornerShape(16.dp)
        ) { Text("Scan QR / Barcode", fontWeight = FontWeight.SemiBold) }
        Spacer(Modifier.height(14.dp))
        FilledTonalButton(
            onClick = { go(2) },
            modifier = Modifier.fillMaxWidth().height(56.dp),
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.filledTonalButtonColors(containerColor = Card, contentColor = Color.White)
        ) { Text("Buat QR Code", fontWeight = FontWeight.SemiBold) }
    }
}
