package com.cbferz.enginesim

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private val Bg = Color(0xFF090D13)
private val Panel = Color(0xFF141C27)
private val Cyan = Color(0xFF38D9FF)
private val Orange = Color(0xFFFF9F43)
private val Red = Color(0xFFFF5364)
private val Muted = Color(0xFF8290A3)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = android.graphics.Color.rgb(9, 13, 19)
        window.navigationBarColor = android.graphics.Color.rgb(9, 13, 19)
        setContent { MaterialTheme(colorScheme = darkColorScheme()) { EngineScreen() } }
    }
}

@Composable
private fun EngineScreen() {
    var running by remember { mutableStateOf(true) }
    var throttle by remember { mutableFloatStateOf(0f) }
    var brake by remember { mutableFloatStateOf(0f) }
    var rpm by remember { mutableFloatStateOf(850f) }
    var speed by remember { mutableFloatStateOf(0f) }
    var gear by remember { mutableStateOf("P") }
    var temperature by remember { mutableFloatStateOf( ДUMMY ) }
    var fuel by remember { mutableFloatStateOf(78f) }

    LaunchedEffect(running, throttle, brake, gear) {
        while (true) {
            val dt = 0.05f
            val targetRpm = if (!running) 0f else 850f + throttle * 5700f
            rpm += (targetRpm - rpm) * (if (running) 0.075f else 0.12f)
            val drive = if (gear == "D") 1f else if (gear == "R") -0.55f else 0f
            val acceleration = drive * (throttle * (rpm / 6500f) * 34f) - brake * 62f - speed * 0.055f
            speed = (speed + acceleration * dt).coerceIn(0f, 240f)
            if (gear == "R" && speed > 0f) speed = (speed - throttle * 0.35f).coerceAtLeast(0f)
            temperature = (temperature + (if (running) 0.012f + throttle * 0.025f else -0.035f)).coerceIn(20f, 120f)
            if (running && throttle > 0.05f) fuel = (fuel - throttle * 0.0012f).coerceAtLeast(0f)
            delay(50)
        }
    }

    Column(
        Modifier.fillMaxSize().background(Bg).padding(horizontal = 18.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            Column {
                Text("ENGINE SIM", color = Color.White, fontSize = 23.sp, fontWeight = FontWeight.Black, letterSpacing = 2.sp)
                Text("VIRTUAL DRIVING COCKPIT", color = Muted, fontSize = 10.sp, letterSpacing = 2.sp)
            }
            Surface(color = if (running) Color(0xFF15352F) else Color(0xFF3B2028), shape = RoundedCornerShape(50)) {
                Text(if (running) "● ENGINE ON" else "● ENGINE OFF", color = if (running) Color(0xFF52E0A0) else Red, modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp), fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
        }
        Spacer(Modifier.height(18.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Gauge("RPM", rpm.toInt().toString(), "x1000", rpm / 7000f, Modifier.weight(1f), Orange)
            Gauge("SPEED", speed.toInt().toString(), "km/h", speed / 240f, Modifier.weight(1f), Cyan)
        }
        Spacer(Modifier.height(14.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            InfoTile("ENGINE TEMP", "${temperature.toInt()}°C", if (temperature > 105) Red else Orange, Modifier.weight(1f))
            InfoTile("FUEL", "${fuel.toInt()}%", Cyan, Modifier.weight(1f))
            InfoTile("ENGINE", if (running) "RUNNING" else "STOPPED", if (running) Color(0xFF52E0A0) else Red, Modifier.weight(1f))
        }
        Spacer(Modifier.height(18.dp))
        Surface(color = Panel, shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("TRANSMISSION", color = Muted, fontSize = 10.sp, letterSpacing = 2.sp)
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("P", "R", "N", "D").forEach { g ->
                        val selected = gear == g
                        Button(onClick = { gear = g; throttle = 0f }, colors = ButtonDefaults.buttonColors(containerColor = if (selected) Cyan else Color(0xFF263242), contentColor = if (selected) Bg else Color.White), shape = RoundedCornerShape(12.dp), modifier = Modifier.weight(1f)) {
                            Text(g, fontWeight = FontWeight.Black, fontSize = 18.sp)
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                Text("P — PARK   R — REVERSE   N — NEUTRAL   D — DRIVE", color = Muted, fontSize = 9.sp, textAlign = TextAlign.Center)
            }
        }
        Spacer(Modifier.height(18.dp))
        Text("DRIVER CONTROLS", color = Muted, fontSize = 11.sp, letterSpacing = 2.sp)
        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Pedal("BRAKE", brake, Red, Modifier.weight(1f)) { brake = it }
            Pedal("THROTTLE", throttle, Color(0xFF45D6A0), Modifier.weight(1f)) { throttle = it }
        }
        Spacer(Modifier.height(12.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedButton(onClick = { running = !running; if (!running) { throttle = 0f; brake = 0f } }, modifier = Modifier.weight(1f), colors = ButtonDefaults.outlinedButtonColors(contentColor = if (running) Red else Color(0xFF52E0A0))) {
                Text(if (running) "STOP ENGINE" else "START ENGINE", fontWeight = FontWeight.Bold)
            }
            OutlinedButton(onClick = { speed = 0f; rpm = if (running) 850f else 0f; throttle = 0f; brake = 0f; gear = "P"; temperature = 22f; fuel = 78f }, modifier = Modifier.weight(1f), colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White)) {
                Text("RESET")
            }
        }
        Spacer(Modifier.weight(1f))
        Text("SIMULATION • NOT A REAL VEHICLE", color = Color(0xFF526071), fontSize = 9.sp, letterSpacing = 1.5.sp)
    }
}

@Composable
private fun Gauge(title: String, value: String, unit: String, fraction: Float, modifier: Modifier, accent: Color) {
    Surface(color = Panel, shape = RoundedCornerShape(20.dp), modifier = modifier) {
        Column(Modifier.padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(title, color = Muted, fontSize = 10.sp, letterSpacing = 2.sp)
            Spacer(Modifier.height(6.dp))
            Box(Modifier.fillMaxWidth().aspectRatio(1.35f), contentAlignment = Alignment.Center) {
                Canvas(Modifier.fillMaxSize()) {
                    val stroke = 11.dp.toPx()
                    val diameter = size.minDimension - stroke
                    val topLeft = Offset((size.width - diameter) / 2, (size.height - diameter) / 2 + 5.dp.toPx())
                    val arcSize = androidx.compose.ui.geometry.Size(diameter, diameter)
                    drawArc(Color(0xFF293443), 135f, 270f, false, topLeft, arcSize, style = Stroke(stroke, cap = StrokeCap.Round))
                    drawArc(accent, 135f, 270f * fraction.coerceIn(0f, 1f), false, topLeft, arcSize, style = Stroke(stroke, cap = StrokeCap.Round))
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(value, color = Color.White, fontSize = 34.sp, fontWeight = FontWeight.Bold)
                    Text(unit, color = Muted, fontSize = 10.sp)
                }
            }
        }
    }
}

@Composable
private fun InfoTile(label: String, value: String, color: Color, modifier: Modifier) {
    Surface(color = Panel, shape = RoundedCornerShape(14.dp), modifier = modifier) {
        Column(Modifier.padding(vertical = 12.dp, horizontal = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(label, color = Muted, fontSize = 8.sp, letterSpacing = 1.sp, textAlign = TextAlign.Center)
            Spacer(Modifier.height(5.dp))
            Text(value, color = color, fontSize = 15.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
        }
    }
}

@Composable
private fun Pedal(label: String, value: Float, color: Color, modifier: Modifier, onChange: (Float) -> Unit) {
    Surface(color = Panel, shape = RoundedCornerShape(16.dp), modifier = modifier) {
        Column(Modifier.padding(12.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(label, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                Text("${(value * 100).toInt()}%", color = color, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
            Slider(value = value, onValueChange = onChange, colors = SliderDefaults.colors(thumbColor = color, activeTrackColor = color, inactiveTrackColor = Color(0xFF344151)))
        }
    }
}
