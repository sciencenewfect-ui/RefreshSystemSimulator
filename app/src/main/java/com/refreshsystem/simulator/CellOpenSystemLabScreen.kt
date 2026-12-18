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
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

private val CellBg=Color(0xFF091321)
private val CellPanel=Color(0xFF142338)
private val CellAccent=Color(0xFF55E6D0)
private val CellMuted=Color(0xFFA5B6C9)

@Composable
fun CellOpenSystemLabScreen() {
    val engine=remember { CellOpenSystemEngine() }
    var snapshot by remember { mutableStateOf(engine.snapshot()) }
    var running by remember { mutableStateOf(true) }
    LaunchedEffect(running) { while(running) { snapshot=engine.step(.05f); delay(50) } }
    Column(Modifier.fillMaxSize().background(CellBg).verticalScroll(rememberScrollState()).padding(16.dp),verticalArrangement=Arrangement.spacedBy(12.dp)) {
        Text("REFRESH SYSTEM • OPEN SYSTEM LAB",color=CellAccent,style=MaterialTheme.typography.labelLarge)
        Text("Cell-like Open System",color=Color.White,style=MaterialTheme.typography.headlineSmall)
        Text("Matter exchange • Energy flow • Dynamic connections • Natural pattern observation",color=CellMuted)
        Card(colors=CardDefaults.cardColors(containerColor=CellPanel)) {
            Column(Modifier.padding(12.dp),verticalArrangement=Arrangement.spacedBy(8.dp)) {
                Text("SYSTEM BOUNDARY & INTERNAL STRUCTURE",color=CellAccent)
                CellSystemCanvas(snapshot)
                Text("Live simulation • %.1f seconds • cycle %d".format(snapshot.runningSeconds,snapshot.metrics.refreshCycle),color=CellMuted)
            }
        }
        Card(colors=CardDefaults.cardColors(containerColor=CellPanel)) {
            Column(Modifier.padding(12.dp),verticalArrangement=Arrangement.spacedBy(8.dp)) {
                Text("EXPERIMENT CONTROLS",color=CellAccent)
                Row(horizontalArrangement=Arrangement.spacedBy(8.dp),verticalAlignment=Alignment.CenterVertically) {
                    Button(onClick={running=!running},modifier=Modifier.weight(1f)){Text(if(running)"Pause" else "Resume")}
                    OutlinedButton(onClick={engine.setSpeed(snapshot.speed+.5f);snapshot=engine.snapshot()},modifier=Modifier.weight(1f)){Text("Speed +")}
                    OutlinedButton(onClick={running=false;engine.reset();snapshot=engine.snapshot()},modifier=Modifier.weight(1f)){Text("Reset")}
                }
                Text("Speed: %.1fx".format(snapshot.speed),color=CellMuted)
            }
        }
        Card(colors=CardDefaults.cardColors(containerColor=CellPanel)) {
            Column(Modifier.padding(12.dp),verticalArrangement=Arrangement.spacedBy(7.dp)) {
                Text("LIVE MEASUREMENTS",color=CellAccent)
                CellMetric("Matter inside",snapshot.metrics.particleCount.toString())
                CellMetric("Natural connections",snapshot.metrics.bonds.toString())
                CellMetric("Detected clusters",snapshot.metrics.clusters.toString())
                CellMetric("Largest connected pattern",snapshot.metrics.largestCluster.toString())
                CellMetric("Pattern membership change","%.1f%%".format(snapshot.metrics.patternChangePercent))
                CellMetric("Connections formed / broken","${snapshot.metrics.bondsFormed} / ${snapshot.metrics.bondsBroken}")
                CellMetric("Matter inflow / outflow","${snapshot.metrics.inflow} / ${snapshot.metrics.outflow}")
                CellMetric("Local position replacements",snapshot.metrics.localReplacements.toString())
                CellMetric("Energy input / dissipated","%.2f / %.2f".format(snapshot.metrics.energyInput,snapshot.metrics.energyDissipated))
                CellMetric("Stored energy","%.2f".format(snapshot.metrics.storedEnergy))
            }
        }
        Text("MODEL NOTE: Abstract cell-like experiment. Reaction, movement, bond and exchange rates are provisional assumptions, not biological constants. Pattern stability is observed, never forced.",color=CellMuted,style=MaterialTheme.typography.bodySmall)
    }
}

@Composable
private fun CellSystemCanvas(snapshot:CellOpenSnapshot) {
    Canvas(Modifier.fillMaxWidth().height(300.dp).background(Color(0xFF0B1B2D),RoundedCornerShape(12.dp))) {
        val center=Offset(size.width/2f,size.height/2f)
        val radius=minOf(size.width,size.height)*.43f
        drawCircle(Color(0xFF63D9C7).copy(alpha=.16f),radius,center)
        drawCircle(CellAccent,radius,center,style=Stroke(width=2.dp.toPx()))
        val points=snapshot.particles.associate { p -> p.id to Offset(center.x+p.position.x*radius,center.y+p.position.y*radius) }
        snapshot.bonds.forEach { bond -> val a=points[bond.a]; val b=points[bond.b]; if(a!=null&&b!=null) drawLine(Color(0xFF8AB9C7).copy(alpha=.58f),a,b,strokeWidth=1.25.dp.toPx()) }
        snapshot.particles.forEach { p ->
            val color=when(p.kind){MatterKind.A->Color(0xFF5DE6D0);MatterKind.B->Color(0xFFFFC66D);MatterKind.C->Color(0xFFB69CFF)}
            val point=points[p.id]?:return@forEach
            drawCircle(color,if(p.energy>.8f)4.dp.toPx() else 3.dp.toPx(),point)
        }
    }
}
@Composable
private fun CellMetric(label:String,value:String) {
    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween,verticalAlignment=Alignment.CenterVertically) {
        Text(label,color=CellMuted,modifier=Modifier.weight(1f)); Text(value,color=Color.White)
    }
}