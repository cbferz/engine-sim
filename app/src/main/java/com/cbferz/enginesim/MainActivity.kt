package com.cbferz.enginesim

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.sceneview.SceneView
import io.github.sceneview.rememberEngine
import io.github.sceneview.rememberModelLoader
import io.github.sceneview.rememberModelInstance
import io.github.sceneview.rememberCameraNode
import io.github.sceneview.rememberCameraManipulator
import io.github.sceneview.rememberMainLightNode
import io.github.sceneview.math.Position
import kotlinx.coroutines.delay
import kotlin.math.abs

private val Bg = Color(0xFF090D13)
private val Panel = Color(0xFF141C27)
private val Cyan = Color(0xFF38D9FF)
private val Orange = Color(0xFFFF9F43)
private val Red = Color(0xFFFF5364)
private val Green = Color(0xFF52E0A0)
private val Muted = Color(0xFF8290A3)
private data class EngineModel(val name: String, val url: String)
private val engineModels = listOf(
    EngineModel("I4", "https://mint.gg/free-3d-models/download/four-cylinder-car-engine.glb"),
    EngineModel("V6", "https://mint.gg/free-3d-models/download/v6-car-engine.glb"),
    EngineModel("V8", "https://mint.gg/free-3d-models/download/v8-engine-block.glb"),
    EngineModel("I6 DIESEL", "https://mint.gg/free-3d-models/download/inline-six-diesel-engine.glb"),
    EngineModel("BOXER", "https://mint.gg/free-3d-models/download/boxer-engine.glb"),
    EngineModel("CUTAWAY", "https://mint.gg/free-3d-models/download/four-stroke-engine-cutaway.glb")
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        requestedOrientation = android.content.pm.ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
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
    var temperature by remember { mutableFloatStateOf(22f) }
    var fuel by remember { mutableFloatStateOf(78f) }
    var oilPressure by remember { mutableFloatStateOf(1.2f) }
    var battery by remember { mutableFloatStateOf(12.6f) }
    var selectedModel by remember { mutableIntStateOf(0) }
    val currentModel = engineModels[selectedModel]
    val sceneEngine = rememberEngine()
    val sceneModelLoader = rememberModelLoader(sceneEngine)
    val modelInstance = rememberModelInstance(sceneModelLoader, currentModel.url)
    val cameraDistance = 3.2f

    LaunchedEffect(running, throttle, brake, gear) {
        while (true) {
            val dt = 0.05f
            val targetRpm = if (running) 850f + throttle * 5650f else 0f
            rpm += (targetRpm - rpm) * if (running) 0.12f else 0.16f
            val driveRatio = when (gear) { "D" -> 1f; "R" -> -0.62f; else -> 0f }
            val torque = if (running && gear != "P" && gear != "N") {
                driveRatio * throttle * (0.72f + rpm / 6500f) * 23f
            } else 0f
            val rollingResistance = if (abs(speed) > 0.1f) 0.9f else 0f
            val brakeForce = if (speed >= 0f) brake * 38f else -brake * 38f
            val rollingForce = if (speed > 0.1f) rollingResistance else if (speed < -0.1f) -rollingResistance else 0f
            val acceleration = torque - brakeForce - rollingForce - speed * 0.045f
            speed = (speed + acceleration * dt).coerceIn(-55f, 230f)
            if (abs(speed) < 0.15f && (gear == "P" || gear == "N" || brake > 0.8f)) speed = 0f

            val thermalLoad = if (running) 0.006f + throttle * 0.018f + rpm / 650000f else -0.025f
            temperature = (temperature + thermalLoad).coerceIn(18f, 118f)
            if (running) {
                fuel = (fuel - (0.000025f + throttle * 0.00065f + rpm / 18000000f)).coerceAtLeast(0f)
                oilPressure += ((0.7f + rpm / 4200f) - oilPressure) * 0.12f
                battery += (14.2f - battery) * 0.08f
            } else {
                oilPressure += (0f - oilPressure) * 0.12f
                battery += (12.4f - battery) * 0.04f
            }
            delay(50)
        }
    }

    Row(
        Modifier.fillMaxSize().background(Bg).padding(10.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(0.25f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            HeaderStatus(running)
            Gauge("ENGINE RPM", rpm.toInt().toString(), "rpm", rpm / 7000f, Orange, Modifier.weight(1f))
            Gauge("VEHICLE SPEED", abs(speed).toInt().toString(), "km/h", abs(speed) / 230f, Cyan, Modifier.weight(1f))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                MiniInfo("COOLANT", "${temperature.toInt()}°C", if (temperature > 105) Red else Orange, Modifier.weight(1f))
                MiniInfo("FUEL", "${fuel.toInt()}%", Cyan, Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                MiniInfo("OIL", "${oilPressure.toString().take(3)} bar", if (running && oilPressure < 0.5f) Red else Green, Modifier.weight(1f))
                MiniInfo("VOLTAGE", "${battery.toString().take(4)} V", Green, Modifier.weight(1f))
            }
        }

        Column(Modifier.weight(0.49f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Column {
                    Text("ENGINE SIM", color = Color.White, fontSize = 21.sp, fontWeight = FontWeight.Black, letterSpacing = 2.sp)
                    Text("REAL-TIME POWERTRAIN LAB", color = Muted, fontSize = 9.sp, letterSpacing = 1.5.sp)
                }
                Text("LIVE TELEMETRY", color = Green, fontSize = 9.sp, fontWeight = FontWeight.Bold)
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                engineModels.forEachIndexed { index, model ->
                    TextButton(
                        onClick = { selectedModel = index },
                        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp),
                        colors = ButtonDefaults.textButtonColors(contentColor = if (selectedModel == index) Cyan else Muted),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(model.name, fontSize = 8.sp, fontWeight = if (selectedModel == index) FontWeight.Black else FontWeight.Medium, maxLines = 1)
                    }
                }
            }
            Surface(
                modifier = Modifier.fillMaxWidth().weight(1f),
                color = Panel,
                shape = RoundedCornerShape(18.dp)
            ) {
                Box(Modifier.fillMaxSize()) {
                    SceneView(
                        modifier = Modifier.fillMaxSize(),
                        engine = sceneEngine,
                        modelLoader = sceneModelLoader,
                        cameraNode = rememberCameraNode(sceneEngine) {
                            position = Position(z = cameraDistance)
                        },
                        cameraManipulator = rememberCameraManipulator(
                            orbitHomePosition = Position(z = cameraDistance)
                        ),
                        mainLightNode = rememberMainLightNode(sceneEngine) {
                            intensity = 100_000.0f
                        }
                    ) {
                        modelInstance?.let { instance ->
                            ModelNode(
                                modelInstance = instance,
                                scaleToUnits = 1.55f,
                                autoAnimate = true,
                                centerOrigin = true
                            )
                        }
                    }
                    if (modelInstance == null) {
                        Text(
                            "LOADING 3D ENGINE…",
                            color = Cyan,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.align(Alignment.Center)
                        )
                    }
                    Text(
                        "DRAG TO ORBIT  •  PINCH TO ZOOM",
                        color = Color(0xFFB8C6D3),
                        fontSize = 8.sp,
                        modifier = Modifier.align(Alignment.BottomCenter).padding(8.dp)
                    )
                }
            }
            Text(
                "${currentModel.name}  •  INTERACTIVE 3D ENGINE VIEW",
                color = Muted,
                fontSize = 8.sp,
                letterSpacing = 1.sp,
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center
            )
        }

        Column(Modifier.weight(0.26f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Surface(color = Panel, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(10.dp)) {
                    Text("TRANSMISSION", color = Muted, fontSize = 9.sp, letterSpacing = 1.5.sp)
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        listOf("P", "R", "N", "D").forEach { g ->
                            val selected = gear == g
                            Button(
                                onClick = { gear = g; throttle = 0f },
                                modifier = Modifier.weight(1f).height(44.dp),
                                contentPadding = PaddingValues(0.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (selected) Cyan else Color(0xFF263242),
                                    contentColor = if (selected) Bg else Color.White
                                ),
                                shape = RoundedCornerShape(10.dp)
                            ) { Text(g, fontWeight = FontWeight.Black, fontSize = 17.sp) }
                        }
                    }
                }
            }
            Pedal("THROTTLE", throttle, Green, Modifier.weight(1f)) { throttle = it }
            Pedal("BRAKE", brake, Red, Modifier.weight(1f)) { brake = it }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedButton(
                    onClick = { running = !running; if (!running) { throttle = 0f; brake = 0f } },
                    modifier = Modifier.weight(1.3f).height(46.dp),
                    contentPadding = PaddingValues(horizontal = 4.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = if (running) Red else Green)
                ) { Text(if (running) "STOP" else "START", fontSize = 11.sp, fontWeight = FontWeight.Bold) }
                OutlinedButton(
                    onClick = {
                        speed = 0f; rpm = if (running) 850f else 0f
                        throttle = 0f; brake = 0f; gear = "P"
                        temperature = 22f; fuel = 78f
                        oilPressure = if (running) 1.2f else 0f
                        battery = if (running) 14.2f else 12.4f
                    },
                    modifier = Modifier.weight(1f).height(46.dp),
                    contentPadding = PaddingValues(horizontal = 4.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White)
                ) { Text("RESET", fontSize = 11.sp, fontWeight = FontWeight.Bold) }
            }
            Text("SIMULATION • NOT A REAL VEHICLE", color = Color(0xFF526071), fontSize = 8.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
        }
    }
}

@Composable
private fun HeaderStatus(running: Boolean) {
    Surface(color = if (running) Color(0xFF15352F) else Color(0xFF3B2028), shape = RoundedCornerShape(50)) {
        Text(
            if (running) "● ENGINE RUNNING" else "● ENGINE STOPPED",
            color = if (running) Green else Red,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun Gauge(title: String, value: String, unit: String, fraction: Float, accent: Color, modifier: Modifier) {
    Surface(color = Panel, shape = RoundedCornerShape(16.dp), modifier = modifier.fillMaxWidth()) {
        Column(Modifier.fillMaxSize().padding(horizontal = 10.dp, vertical = 6.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Text(title, color = Muted, fontSize = 9.sp, letterSpacing = 1.2.sp)
            Spacer(Modifier.height(2.dp))
            Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                androidx.compose.foundation.Canvas(Modifier.fillMaxSize()) {
                    val stroke = 9.dp.toPx()
                    val diameter = size.minDimension - stroke
                    val topLeft = Offset((size.width - diameter) / 2f, (size.height - diameter) / 2f)
                    val arcSize = Size(diameter, diameter)
                    drawArc(Color(0xFF293443), 135f, 270f, false, topLeft, arcSize, style = androidx.compose.ui.graphics.drawscope.Stroke(stroke, cap = androidx.compose.ui.graphics.StrokeCap.Round))
                    drawArc(accent, 135f, 270f * fraction.coerceIn(0f, 1f), false, topLeft, arcSize, style = androidx.compose.ui.graphics.drawscope.Stroke(stroke, cap = androidx.compose.ui.graphics.StrokeCap.Round))
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(value, color = Color.White, fontSize = 29.sp, fontWeight = FontWeight.Bold)
                    Text(unit, color = Muted, fontSize = 9.sp)
                }
            }
        }
    }
}

@Composable
private fun MiniInfo(label: String, value: String, color: Color, modifier: Modifier) {
    Surface(color = Panel, shape = RoundedCornerShape(11.dp), modifier = modifier) {
        Column(Modifier.padding(vertical = 8.dp, horizontal = 5.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(label, color = Muted, fontSize = 7.sp, letterSpacing = 0.6.sp)
            Text(value, color = color, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun Pedal(label: String, value: Float, color: Color, modifier: Modifier, onChange: (Float) -> Unit) {
    Surface(color = Panel, shape = RoundedCornerShape(14.dp), modifier = modifier.fillMaxWidth()) {
        Column(Modifier.fillMaxSize().padding(horizontal = 10.dp, vertical = 8.dp), verticalArrangement = Arrangement.Center) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(label, color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                Text("${(value * 100).toInt()}%", color = color, fontSize = 10.sp, fontWeight = FontWeight.Bold)
            }
            Slider(
                value = value,
                onValueChange = onChange,
                colors = SliderDefaults.colors(thumbColor = color, activeTrackColor = color, inactiveTrackColor = Color(0xFF344151))
            )
        }
    }
}
