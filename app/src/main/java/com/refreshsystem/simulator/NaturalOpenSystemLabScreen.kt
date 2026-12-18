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
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

private val NBg=Color(0xFF091321); private val NPanel=Color(0xFF142338); private val NAccent=Color(0xFF55E6D0); private val NMuted=Color(0xFFA5B6C9)
@Composable fun NaturalOpenSystemLabScreen(){
 val engine=remember{NaturalOpenSystemEngine()};var state by remember{mutableStateOf(engine.snapshot())};var running by remember{mutableStateOf(true)};var stepsPerFrame by remember{mutableIntStateOf(1)}
 LaunchedEffect(running,stepsPerFrame){while(running){repeat(stepsPerFrame){state=engine.step(.04f)};delay(40)}}
 Column(Modifier.fillMaxSize().background(NBg).verticalScroll(rememberScrollState()).padding(16.dp),verticalArrangement=Arrangement.spacedBy(12.dp)){
  Text("REFRESH THEORY • NATURAL OPEN SYSTEM",color=NAccent,style=MaterialTheme.typography.labelLarge)
  Text("Natural Open System Lab",color=Color.White,style=MaterialTheme.typography.headlineSmall)
  Text("No fixed shape • Matter exchange • Energy flow • Emergent pattern observation",color=NMuted)
  Card(colors=CardDefaults.cardColors(containerColor=NPanel)){Column(Modifier.padding(12.dp),verticalArrangement=Arrangement.spacedBy(8.dp)){Text("LIVE SYSTEM — OBSERVATION WINDOW",color=NAccent);NaturalCanvas(state);Text("Time: %.1f s  |  Stored energy: %.2f".format(state.metrics.seconds,state.metrics.storedEnergy),color=NMuted);Text("Distance of all-particle center from fixed place center: %.4f".format(state.metrics.systemDisplacementFromPlaceCenter),color=Color.White);Text("Largest connected group: %d particles  |  Internal radius: %.3f".format(state.metrics.largestPattern,state.metrics.patternRadiusOfGyration),color=NMuted)}}
  Card(colors=CardDefaults.cardColors(containerColor=NPanel)){Column(Modifier.padding(12.dp),verticalArrangement=Arrangement.spacedBy(8.dp)){Text("EXPERIMENT CONTROLS",color=NAccent);Row(horizontalArrangement=Arrangement.spacedBy(6.dp)){Button(onClick={running=!running},modifier=Modifier.weight(1f)){Text(if(running)"Pause" else "Resume")};OutlinedButton(onClick={engine.setSources(!state.sourcesOn);state=engine.snapshot()},modifier=Modifier.weight(1f)){Text(if(state.sourcesOn)"Sources OFF" else "Sources ON")};OutlinedButton(onClick={running=false;engine.reset();state=engine.snapshot()},modifier=Modifier.weight(1f)){Text("Reset")}};Text(if(state.sourcesOn)"Matter + energy supply: ON" else "Supply OFF — existing motion and stored energy continue to evolve.",color=NMuted)}}
  Card(colors=CardDefaults.cardColors(containerColor=NPanel)){Column(Modifier.padding(12.dp),verticalArrangement=Arrangement.spacedBy(8.dp)){Text("SIMULATION SPEED",color=NAccent);Text("${stepsPerFrame}× normal speed  •  ${stepsPerFrame.toLong()*25L} simulation steps/second (approx.)",color=Color.White);Row(horizontalArrangement=Arrangement.spacedBy(6.dp),verticalAlignment=Alignment.CenterVertically){OutlinedButton(onClick={stepsPerFrame=(stepsPerFrame/2).coerceAtLeast(1)},enabled=stepsPerFrame>1,modifier=Modifier.weight(1f)){Text("½ Speed")};OutlinedButton(onClick={stepsPerFrame=(stepsPerFrame+1).coerceAtMost(Int.MAX_VALUE/2)},modifier=Modifier.weight(1f)){Text("+1")};Button(onClick={stepsPerFrame=(stepsPerFrame*2).coerceAtMost(Int.MAX_VALUE/2)},modifier=Modifier.weight(1f)){Text("×2 Speed")}};Text("Speed has no preset upper limit; the practical limit depends on your phone. Higher speed advances simulation time faster, not real-world physics.",color=NMuted,style=MaterialTheme.typography.bodySmall)}}
  Card(colors=CardDefaults.cardColors(containerColor=NPanel)){Column(Modifier.padding(12.dp),verticalArrangement=Arrangement.spacedBy(8.dp)){Text("CENTER + PATTERN HISTORY (1-second samples)",color=NAccent);Text("Distance from fixed place center and largest-group radius are shown as separate normalized traces.",color=NMuted,style=MaterialTheme.typography.bodySmall);HistoryChart(state.history);Text("Recorded samples: ${state.history.size}  |  Latest sample: %.1f s".format(state.history.lastOrNull()?.seconds?:0f),color=NMuted)}}
  Card(colors=CardDefaults.cardColors(containerColor=NPanel)){Column(Modifier.padding(12.dp),verticalArrangement=Arrangement.spacedBy(7.dp)){Text("EMERGENT MEASUREMENTS",color=NAccent);NMetric("Matter inside",state.metrics.inside.toString());NMetric("Interactions / links",state.metrics.links.toString());NMetric("Detected groups",state.metrics.clusters.toString());NMetric("Largest connected group (not whole system)",state.metrics.largestPattern.toString());NMetric("All-particle geometric center (x, y)","%.3f, %.3f".format(state.metrics.systemCenterX,state.metrics.systemCenterY));NMetric("All-particle center distance from fixed place center","%.4f".format(state.metrics.systemDisplacementFromPlaceCenter));NMetric("All-particle center movement / step","%.4f".format(state.metrics.systemCenterMovementPerStep));NMetric("Largest-group center (x, y)","%.2f, %.2f".format(state.metrics.patternCenterX,state.metrics.patternCenterY));NMetric("Largest-group center movement / step","%.3f".format(state.metrics.patternCenterShift));NMetric("Largest-group center distance from place center","%.3f".format(state.metrics.centerDriftFromReference));NMetric("Largest-group radius (RMS)","%.3f".format(state.metrics.patternRadiusOfGyration));NMetric("Pattern footprint (width × height)","%.2f × %.2f".format(state.metrics.patternWidth,state.metrics.patternHeight));NMetric("Pattern membership change","%.1f%%".format(state.metrics.patternChange));NMetric("Matter entered / exited","${state.metrics.entered} / ${state.metrics.exited}");NMetric("Local replacements","${state.metrics.localReplacements}");NMetric("Continuously refreshed population","%.1f%%".format(state.metrics.refreshedPercent));NMetric("Average position shift on refresh","%.3f".format(state.metrics.averageRefreshShift));NMetric("Energy added / lost","%.2f / %.2f".format(state.metrics.energyAdded,state.metrics.energyLost))}}
  Text("MODEL NOTE: Exploratory hypothesis model, not validated physics. A reference center is recorded at initialization for measurement only; it does not attract or constrain particles. The all-particle geometric center (equal particle weights in this prototype) is measured against the fixed observation-window center (0, 0); it is not yet a mass-weighted center of mass. The largest connected group is measured separately and is not automatically assumed to be the whole Open System; the window center never moves and exerts no force. The system starts as a symmetric population around that center, then may drift freely. The internal pattern center is measured separately. No target shape or direction is imposed. Particles interact through generic short-range repulsion and weak nearby attraction; these are provisional test rules, not established laws for the imagined substance. Random motion, matter/energy supply, and local constituent renewal are included. Turning sources OFF stops new supply and local replacement; existing motion and stored energy continue to evolve.",color=NMuted,style=MaterialTheme.typography.bodySmall)
 }
}
@Composable private fun NaturalCanvas(state:OpenSnapshot){
 Canvas(Modifier.fillMaxWidth().height(300.dp).background(Color(0xFF0B1B2D),RoundedCornerShape(12.dp))){
  val m=18.dp.toPx();val left=m;val top=m;val w=size.width-2*m;val h=size.height-2*m
  drawRect(NAccent.copy(alpha=.48f),Offset(left,top),Size(w,h),style=Stroke(1.5.dp.toPx()))
  val pts=state.particles.associate{it.id to Offset(left+(it.x+1f)*.5f*w,top+(it.y+1f)*.5f*h)}
  state.links.forEach{l->val a=pts[l.a];val b=pts[l.b];if(a!=null&&b!=null)drawLine(Color(0xFF8AB9C7).copy(alpha=.55f),a,b,1.2.dp.toPx())}
  state.particles.forEach{p->val point=pts[p.id]?:return@forEach;drawCircle(if(p.energy>.7f)Color(0xFFFFC66D) else NAccent,3.2.dp.toPx(),point)}
  // Draw fixed observation-space center last so particles cannot hide it.
  val fixedCenter=Offset(left+w*.5f,top+h*.5f);drawCircle(Color.White,7.dp.toPx(),fixedCenter,style=Stroke(2.dp.toPx()));drawLine(Color.White,Offset(fixedCenter.x-12.dp.toPx(),fixedCenter.y),Offset(fixedCenter.x+12.dp.toPx(),fixedCenter.y),2.dp.toPx());drawLine(Color.White,Offset(fixedCenter.x,fixedCenter.y-12.dp.toPx()),Offset(fixedCenter.x,fixedCenter.y+12.dp.toPx()),2.dp.toPx())
 }
}
@Composable private fun HistoryChart(history:List<OpenHistoryPoint>){
 Canvas(Modifier.fillMaxWidth().height(150.dp).background(Color(0xFF0B1B2D),RoundedCornerShape(10.dp))){
  val left=24.dp.toPx();val right=size.width-10.dp.toPx();val top=12.dp.toPx();val bottom=size.height-22.dp.toPx();drawLine(NMuted.copy(alpha=.5f),Offset(left,bottom),Offset(right,bottom),1.dp.toPx());drawLine(NMuted.copy(alpha=.5f),Offset(left,top),Offset(left,bottom),1.dp.toPx())
  if(history.size>1){val maxD=(history.maxOf{it.allCenterDistance}).coerceAtLeast(.001f);val maxR=(history.maxOf{it.patternRadius}).coerceAtLeast(.001f);for(i in 1 until history.size){val a=history[i-1];val b=history[i];val x1=left+(right-left)*(i-1).toFloat()/(history.size-1);val x2=left+(right-left)*i.toFloat()/(history.size-1);val y1=bottom-(bottom-top)*(a.allCenterDistance/maxD);val y2=bottom-(bottom-top)*(b.allCenterDistance/maxD);drawLine(Color(0xFF55E6D0),Offset(x1,y1),Offset(x2,y2),2.dp.toPx());val r1=bottom-(bottom-top)*(a.patternRadius/maxR);val r2=bottom-(bottom-top)*(b.patternRadius/maxR);drawLine(Color(0xFFFFC66D),Offset(x1,r1),Offset(x2,r2),2.dp.toPx())}}
 }
 Row(horizontalArrangement=Arrangement.spacedBy(14.dp)){Text("● Center displacement",color=Color(0xFF55E6D0),style=MaterialTheme.typography.labelSmall);Text("● Pattern radius",color=Color(0xFFFFC66D),style=MaterialTheme.typography.labelSmall)}
}
@Composable private fun NMetric(label:String,value:String){Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween,verticalAlignment=Alignment.CenterVertically){Text(label,color=NMuted,modifier=Modifier.weight(1f));Text(value,color=Color.White)}}
