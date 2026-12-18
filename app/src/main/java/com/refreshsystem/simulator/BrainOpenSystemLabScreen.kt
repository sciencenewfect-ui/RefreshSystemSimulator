package com.refreshsystem.simulator

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

private val BrainBg = Color(0xFF0B1020)
private val BrainPanel = Color(0xFF151F33)
private val BrainCyan = Color(0xFF52E5F2)
private val BrainGreen = Color(0xFF62E6A5)
private val BrainMuted = Color(0xFF9EABC2)

@Composable
fun BrainOpenSystemLabScreen() {
    val engine = remember { BrainOpenSystemEngine() }
    var snapshot by remember { mutableStateOf(engine.snapshot()) }
    var running by remember { mutableStateOf(true) }

    LaunchedEffect(running) {
        while (running) {
            snapshot = engine.step(0.05f)
            delay(50)
        }
    }

    Column(
        Modifier.fillMaxSize().background(BrainBg)
            .verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text("REFRESH SYSTEM", color = BrainCyan, style = MaterialTheme.typography.labelLarge)
        Text("Brain Open System Lab", color = Color.White, style = MaterialTheme.typography.headlineSmall)
        Text("Bindu Formation • Natural Connections • Independent Refresh • Natural Pattern Observation", color = BrainMuted)

        Card(colors = CardDefaults.cardColors(containerColor = BrainPanel)) {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("BRAIN STRUCTURE", color = BrainCyan)
                BrainNetworkCanvas(snapshot)
                Text(
                    when (snapshot.phase) {
                        BrainSystemPhase.FORMING -> "Formation: ${(snapshot.formationProgress * 100).toInt()}%"
                        BrainSystemPhase.SETTLING -> "Structure complete — waiting: %.1f sec".format(snapshot.settleSecondsRemaining)
                        BrainSystemPhase.REFRESHING -> "Continuous Refresh active"
                    },
                    color = Color.White
                )
            }
        }

        Card(colors = CardDefaults.cardColors(containerColor = BrainPanel)) {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("CONTROLS", color = BrainCyan)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(
                        onClick = { running = !running },
                        modifier = Modifier.weight(1f).heightIn(min = 54.dp)
                    ) {
                        Text(if (running) "Pause" else "Resume", maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = {
                            engine.increaseSpeed()
                            snapshot = engine.snapshot()
                        },
                        modifier = Modifier.weight(1f).heightIn(min = 54.dp)
                    ) {
                        Text("Speed +", maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = {
                            running = false
                            engine.reset()
                            snapshot = engine.snapshot()
                        },
                        modifier = Modifier.weight(1f).heightIn(min = 54.dp)
                    ) {
                        Text("Reset", maxLines = 1)
                    }
                }
                Text("Speed: %.1fx".format(snapshot.speedMultiplier), color = BrainMuted)
            }
        }

        Card(colors = CardDefaults.cardColors(containerColor = BrainPanel)) {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("${snapshot.measurement.patternId} — LIVE NATURAL PATTERN", color = BrainCyan)
                BrainValue("Tracked pattern units", snapshot.measurement.memberCount.toString())
                BrainValue("Membership change", "%.2f%%".format(snapshot.measurement.membershipChangePercent))
                BrainValue("Centroid displacement", "%.5f".format(snapshot.measurement.displacement))
                BrainValue(
                    "Direction X",
                    "%.4f".format(snapshot.measurement.direction.x)
                )
                BrainValue(
                    "Direction Y",
                    "%.4f".format(snapshot.measurement.direction.y)
                )
                BrainValue(
                    "Direction Z",
                    "%.4f".format(snapshot.measurement.direction.z)
                )
                BrainValue("System entry / exit", "${snapshot.measurement.enteredSystem} / ${snapshot.measurement.exitedSystem}")
                BrainValue("Pattern membership in / out", "${snapshot.measurement.transferredIntoPattern} / ${snapshot.measurement.transferredOutOfPattern}")
                BrainValue("Vibration distance", "%.5f".format(snapshot.measurement.vibrationDistance))
                BrainValue("Refresh cycle", snapshot.refreshCycle.toString())
                BrainValue("Whole system refresh", if (snapshot.measurement.systemUpdatedTogether) "Synchronous" else "Waiting")
                BrainValue("Refresh elapsed", "%.1f sec".format(snapshot.elapsedRefreshSeconds))
            }
        }

        Text(
            "Experimental abstract model. Unit counts, event rates and geometry are provisional simulation settings, not established physical laws or proof of Refresh Theory.",
            color = BrainMuted,
            style = MaterialTheme.typography.bodySmall
        )
    }
}

@Composable
private fun BrainNetworkCanvas(snapshot: BrainOpenSystemSnapshot) {
    Canvas(
        Modifier.fillMaxWidth().height(280.dp)
            .background(Color(0xFF0D1729), RoundedCornerShape(12.dp)).padding(8.dp)
    ) {
        val outline = Path().apply {
            val cx = size.width * 0.5f
            val cy = size.height * 0.5f
            moveTo(cx, cy - size.height * 0.30f)
            cubicTo(cx - size.width * 0.04f, cy - size.height * 0.43f,
                cx - size.width * 0.30f, cy - size.height * 0.36f,
                cx - size.width * 0.31f, cy - size.height * 0.04f)
            cubicTo(cx - size.width * 0.33f, cy + size.height * 0.22f,
                cx - size.width * 0.14f, cy + size.height * 0.34f,
                cx - size.width * 0.015f, cy + size.height * 0.22f)
            cubicTo(cx + size.width * 0.02f, cy + size.height * 0.32f,
                cx + size.width * 0.14f, cy + size.height * 0.34f,
                cx + size.width * 0.30f, cy + size.height * 0.13f)
            cubicTo(cx + size.width * 0.38f, cy - size.height * 0.04f,
                cx + size.width * 0.25f, cy - size.height * 0.37f,
                cx + size.width * 0.04f, cy - size.height * 0.30f)
            cubicTo(cx + size.width * 0.02f, cy - size.height * 0.35f,
                cx - size.width * 0.01f, cy - size.height * 0.35f,
                cx, cy - size.height * 0.30f)
            close()
        }
        drawPath(outline, Color(0xFF536D8D), style = Stroke(width = 2.dp.toPx()))

        val points = snapshot.units.associate { unit ->
            unit.id to Offset(
                size.width * (0.5f + unit.position.x * 0.43f),
                size.height * (0.5f - unit.position.y * 0.43f)
            )
        }
        snapshot.connections.forEach { connection ->
            val start = points[connection.fromId]
            val end = points[connection.toId]
            if (start != null && end != null) {
                drawLine(Color(0xFF6F91B5), start, end, strokeWidth = 1.8.dp.toPx(), cap = StrokeCap.Round)
            }
        }
        snapshot.units.forEach { unit ->
            val point = points[unit.id] ?: return@forEach
            val color = when {
                unit.pattern == snapshot.measurement.patternId -> BrainCyan
                unit.pattern == "Unclassified" -> BrainMuted
                else -> naturalPatternColor(unit.pattern)
            }
            drawCircle(color = color, radius = 3.2.dp.toPx(), center = point)
        }
    }
}

private fun naturalPatternColor(pattern: String): Color {
    val palette = listOf(
        Color(0xFF62E6A5), Color(0xFFFFB86B), Color(0xFFB69CFF),
        Color(0xFFFF7E9D), Color(0xFF70B7FF), Color(0xFFE6D66A)
    )
    val index = pattern.removePrefix("P").toIntOrNull()?.minus(1) ?: 0
    return palette[index.mod(palette.size)]
}

@Composable
private fun BrainValue(label: String, value: String) {
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, color = BrainMuted, modifier = Modifier.weight(1f))
        Text(value, color = Color.White, textAlign = androidx.compose.ui.text.style.TextAlign.End)
    }
}
