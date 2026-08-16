package com.example.ui.screens.user

import android.Manifest
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.assistant.AssistantPreferences
import com.example.assistant.HeyJannatVoiceService

@Composable
fun HeyJannatScreen(onOpenAnalyzer: () -> Unit = {}) {
    val context = LocalContext.current
    val prefs = remember { AssistantPreferences(context) }
    var enabled by remember { mutableStateOf(prefs.voiceEnabled) }
    var lockEnabled by remember { mutableStateOf(prefs.lockScreenEnabled) }
    var status by remember { mutableStateOf("READY") }
    var lastResponse by remember { mutableStateOf("বলুন: Hey Jannat, BTCUSD analyze করো") }

    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { result ->
        val mic = result[Manifest.permission.RECORD_AUDIO] == true || ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        if (mic) startVoiceService(context) else { enabled = false; prefs.voiceEnabled = false }
    }

    DisposableEffect(context) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(c: Context?, intent: Intent?) {
                if (intent?.action == HeyJannatVoiceService.ACTION_STATUS) {
                    status = intent.getStringExtra(HeyJannatVoiceService.EXTRA_STATUS) ?: "READY"
                }
            }
        }
        ContextCompat.registerReceiver(context, receiver, IntentFilter(HeyJannatVoiceService.ACTION_STATUS), ContextCompat.RECEIVER_NOT_EXPORTED)
        onDispose { context.unregisterReceiver(receiver) }
    }

    val pulse by rememberInfiniteTransition(label = "jannat").animateFloat(
        initialValue = 0.92f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(tween(1000), RepeatMode.Reverse), label = "pulse"
    )

    Column(
        modifier = Modifier.fillMaxSize().background(Color(0xFF050816)).padding(18.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(18.dp))
        Text("HEY JANNAT", color = Color.White, fontSize = 30.sp, fontWeight = FontWeight.Black)
        Text("AI VOICE ASSISTANT", color = Color(0xFF94A3B8), fontSize = 12.sp)
        Spacer(Modifier.height(32.dp))
        Box(
            modifier = Modifier.size(210.dp).scale(if (enabled) pulse else 1f).background(Color(0xFF111B3A), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Box(Modifier.size(150.dp).background(Color(0xFF2563EB), CircleShape), contentAlignment = Alignment.Center) {
                Icon(if (enabled) Icons.Default.Mic else Icons.Default.MicOff, null, tint = Color.White, modifier = Modifier.size(58.dp))
            }
        }
        Spacer(Modifier.height(18.dp))
        Text(status, color = Color(0xFF38BDF8), fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
        Spacer(Modifier.height(10.dp))
        Text(lastResponse, color = Color(0xFFCBD5E1), fontSize = 14.sp)
        Spacer(Modifier.height(26.dp))

        Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF111827)), shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(18.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.weight(1f)) {
                        Text("Voice Activation", color = Color.White, fontWeight = FontWeight.Bold)
                        Text("Wake phrase: HEY JANNAT", color = Color(0xFF94A3B8), fontSize = 12.sp)
                    }
                    Switch(checked = enabled, onCheckedChange = { checked ->
                        if (checked) {
                            permissionLauncher.launch(buildList {
                                add(Manifest.permission.RECORD_AUDIO)
                                if (Build.VERSION.SDK_INT >= 33) add(Manifest.permission.POST_NOTIFICATIONS)
                            }.toTypedArray())
                        } else {
                            prefs.voiceEnabled = false; enabled = false; context.stopService(Intent(context, HeyJannatVoiceService::class.java))
                        }
                    })
                }
                Spacer(Modifier.height(12.dp))
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.weight(1f)) {
                        Text("Lock-screen voice mode", color = Color.White, fontWeight = FontWeight.Bold)
                        Text("Uses Android-supported background behavior", color = Color(0xFF94A3B8), fontSize = 12.sp)
                    }
                    Switch(checked = lockEnabled, onCheckedChange = { lockEnabled = it; prefs.lockScreenEnabled = it })
                }
            }
        }

        Spacer(Modifier.height(18.dp))
        Button(onClick = onOpenAnalyzer, modifier = Modifier.fillMaxWidth()) {
            Text("OPEN GAINZ ANALYZER V2 ALPHA")
        }
        Spacer(Modifier.height(10.dp))
        Text("Screen-OFF / lock-screen behavior depends on Android version, device restrictions and the foreground microphone permission. The app never bypasses the lock screen.", color = Color(0xFF64748B), fontSize = 11.sp)
    }
}

private fun startVoiceService(context: Context) {
    AssistantPreferences(context).voiceEnabled = true
    val intent = Intent(context, HeyJannatVoiceService::class.java).setAction(HeyJannatVoiceService.ACTION_START)
    if (Build.VERSION.SDK_INT >= 26) context.startForegroundService(intent) else context.startService(intent)
}
