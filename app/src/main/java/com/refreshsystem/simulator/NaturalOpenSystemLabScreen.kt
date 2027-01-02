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
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import kotlinx.coroutines.isActive
import kotlin.math.PI
import kotlin.math.sin
import kotlinx.coroutines.delay
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private val NBg=Color(0xFF091321); private val NPanel=Color(0xFF142338); private val NAccent=Color(0xFF55E6D0); private val NMuted=Color(0xFFA5B6C9)
@Composable fun NaturalOpenSystemLabScreen(){
 val engine=remember{NaturalOpenSystemEngine()};val internalWorldEngine=remember{InternalWorldEngine()};var internalWorldState by remember{mutableStateOf(internalWorldEngine.snapshot())};var state by remember{mutableStateOf(engine.snapshot())};var previousState by remember{mutableStateOf(state)};var motionReference by remember{mutableStateOf(state)};var running by remember{mutableStateOf(true)};var stepsPerFrame by remember{mutableFloatStateOf(1f)};var vibrationAudioOn by remember{mutableStateOf(false)};var refreshEnabled by remember{mutableStateOf(true)};var simulationError by remember{mutableStateOf<String?>(null)};var engineDiagnostic by remember{mutableStateOf("WAITING")};val latestMetrics by rememberUpdatedState(state.metrics);val latestState by rememberUpdatedState(state);val latestStepsPerFrame by rememberUpdatedState(stepsPerFrame);val latestRunning by rememberUpdatedState(running)
 LaunchedEffect(engine) {
  var lastFrameNanos=System.nanoTime()
  var elapsedAccumulator=0.0
  var loopTicks=0L
  var completedBatches=0L
  while(isActive) {
   delay(16L)
   val nowNanos=System.nanoTime()
   val elapsedSeconds=(nowNanos-lastFrameNanos).coerceAtLeast(0L)/1_000_000_000.0
   lastFrameNanos=nowNanos
   loopTicks++
   if(latestRunning) {
    elapsedAccumulator+=elapsedSeconds
    if(elapsedAccumulator>=0.001) {
     val frameElapsed=elapsedAccumulator
     try {
      val batchStarted=System.nanoTime()
      val result=withContext(Dispatchers.Default) {
       var remaining=frameElapsed
       var calls=0
       var lastAdvanceMs=0.0
       var maxAdvanceMs=0.0
       while(remaining>0.000001) {
        val dt=minOf(remaining,.016).toFloat()
        val advanceStarted=System.nanoTime()
        engine.advance(dt)
        val advanceMs=(System.nanoTime()-advanceStarted)/1_000_000.0
        lastAdvanceMs=advanceMs
        maxAdvanceMs=maxOf(maxAdvanceMs,advanceMs)
        calls++
        remaining-=dt.toDouble()
       }
       val snapshotStarted=System.nanoTime()
       val snapshot=engine.snapshot()
       val snapshotMs=(System.nanoTime()-snapshotStarted)/1_000_000.0
       Triple(snapshot,calls,lastAdvanceMs to (snapshotMs to maxAdvanceMs))
      }
      val batchMs=(System.nanoTime()-batchStarted)/1_000_000.0
      completedBatches++
      // Subtract only the elapsed interval actually simulated. Time spent
      // computing this batch remains measurable on the next loop iteration.
      elapsedAccumulator=(elapsedAccumulator-frameElapsed).coerceAtLeast(0.0)
      simulationError=null
      previousState=state
      state=result.first
      engineDiagnostic="RUNNING | ticks: $loopTicks | batches: $completedBatches | sim: ${"%.3f".format(result.first.metrics.seconds)}s | advance calls: ${result.second} | last/max advance: ${"%.1f".format(result.third.first)} / ${"%.1f".format(result.third.second.second)}ms | snapshot: ${"%.1f".format(result.third.second.first)}ms | batch: ${"%.1f".format(batchMs)}ms | backlog: ${"%.3f".format(elapsedAccumulator)}s"
     } catch (failure: Exception) {
      simulationError=failure.stackTraceToString().take(1200)
      engineDiagnostic="ENGINE ERROR after $completedBatches batches: ${failure.message}"
      running=false
      elapsedAccumulator=0.0
     }
    }
   } else {
    elapsedAccumulator=0.0
    lastFrameNanos=System.nanoTime()
    engineDiagnostic="PAUSED | ticks: $loopTicks | batches: $completedBatches"
   }
  }
 }
 LaunchedEffect(engine){while(isActive){if(engineDiagnostic.startsWith("RUNNING")||engineDiagnostic.startsWith("PAUSED")){delay(250L)}else{engineDiagnostic=engine.diagnosticStage;delay(250L)}}}
 LaunchedEffect(running){while(running){delay(500L);motionReference=latestState}}
 LaunchedEffect(vibrationAudioOn){
  if(vibrationAudioOn){
   withContext(Dispatchers.IO){
    val sampleRate=22050;val bufferSize=1024
    val minBuffer=AudioTrack.getMinBufferSize(sampleRate,AudioFormat.CHANNEL_OUT_MONO,AudioFormat.ENCODING_PCM_16BIT)
    if(minBuffer<=0)return@withContext
    val track=AudioTrack(AudioManager.STREAM_MUSIC,sampleRate,AudioFormat.CHANNEL_OUT_MONO,AudioFormat.ENCODING_PCM_16BIT,maxOf(minBuffer,bufferSize*4),AudioTrack.MODE_STREAM)
    if(track.state!=AudioTrack.STATE_INITIALIZED){track.release();return@withContext}
    val samples=ShortArray(bufferSize);var phase=0.0;var smoothedFrequency=180.0
    try{
     track.setVolume(1.0f)
     track.play()
     while(isActive){
      // One engine step is one coordinated whole-system refresh transaction:
      // all particles are advanced from the same prior snapshot and the link
      // network is committed together. Audio follows transaction cadence,
      // never particle displacement or an unrelated fixed oscillator.
      val frameDelayMs=16.0;val refreshCyclesPerSecond=if(latestRunning)latestStepsPerFrame*1000.0/frameDelayMs else 0.0
      // Keep the sound in the phone speaker's audible range; refresh speed
      // changes the pitch, while a stronger signal avoids an inaudible low-level tone.
      val targetFrequency=if(refreshCyclesPerSecond<=0.0)0.0 else (180.0+refreshCyclesPerSecond*.45).coerceIn(180.0,1000.0)
      smoothedFrequency=smoothedFrequency*.88+targetFrequency*.12
      // Keep the vibration clearly audible while scaling its intensity
      // with the same user-controlled refresh speed as the simulation.
      val amplitude=if(targetFrequency==0.0)0.0 else (6500.0+latestStepsPerFrame*2200.0).coerceIn(6500.0,14500.0)
      for(i in samples.indices){
       if(smoothedFrequency>0.0){phase+=2.0*PI*smoothedFrequency/sampleRate;if(phase>2.0*PI)phase-=2.0*PI}
       samples[i]=(sin(phase)*amplitude).toInt().toShort()
      }
      // Blocking writes prevent an ever-growing audio queue at high refresh speed.
      val written=track.write(samples,0,samples.size,AudioTrack.WRITE_BLOCKING)
      if(written<0)break
     }
    }finally{try{track.pause();track.flush();track.stop()}catch(_:Exception){};track.release()}
   }
  }
 }
 Column(Modifier.fillMaxSize().background(NBg).verticalScroll(rememberScrollState()).padding(16.dp),verticalArrangement=Arrangement.spacedBy(12.dp)){
  Text("REFRESH THEORY • OPEN SYSTEM",color=NAccent,style=MaterialTheme.typography.labelLarge)
  Text("खुला तंत्र — मुख्य प्रयोग",color=Color.White,style=MaterialTheme.typography.headlineSmall)
  Text("यहाँ कणों का आना-जाना, आपसी जुड़ाव, गति और नवीनीकरण देखा जाता है।",color=NMuted)
  Card(colors=CardDefaults.cardColors(containerColor=Color(0xFF263447))){Text("ENGINE DIAGNOSTIC: $engineDiagnostic",modifier=Modifier.padding(10.dp),color=Color.White,style=MaterialTheme.typography.bodySmall)}
  simulationError?.let { error -> Card(colors=CardDefaults.cardColors(containerColor=Color(0xFF3A1820))){Column(Modifier.padding(12.dp)){Text("SIMULATION ERROR — Engine रुक गया",color=Color(0xFFFF7777));Text(error,color=Color.White,style=MaterialTheme.typography.bodySmall)}} }
  Card(colors=CardDefaults.cardColors(containerColor=NPanel)){Column(Modifier.padding(12.dp)){ExternalWorldInputPanel(state){ observation -> internalWorldState=internalWorldEngine.observe(observation) }}}
  Card(colors=CardDefaults.cardColors(containerColor=NPanel)){Column(Modifier.padding(12.dp),verticalArrangement=Arrangement.spacedBy(6.dp)){Text("2. Internal World का पहला परीक्षण",color=NAccent,style=MaterialTheme.typography.titleMedium);Text("अभी केवल बाहरी सेंसर और Open System के कच्चे, समयानुसार माप दर्ज किए जा रहे हैं। कोई संगठन, लिंक, समानता या स्मृति-पैटर्न बनाया नहीं जा रहा।",color=NMuted,style=MaterialTheme.typography.bodySmall);Text("इस सत्र में दर्ज अवलोकन: ${internalWorldState.observations}  |  उपलब्ध नमूने: ${internalWorldState.samples.size}",color=Color.White);val latest=internalWorldState.latest;if(latest!=null){Text("नवीनतम बाहरी माप — रोशनी: %.3f  |  दृश्य बदलाव: %.4f  |  ध्वनि RMS: %.4f".format(latest.brightness,latest.visualChange,latest.soundLevel),color=Color(0xFFFFC66D),style=MaterialTheme.typography.bodySmall);Text("उसी समय Open System — कण: %.0f  |  कड़ियाँ: %d  |  W: %.3f × %.3f  |  Refresh: %.1f%%".format(latest.openParticleCount,latest.openLinks,latest.openWidth,latest.openHeight,latest.openRefreshPercent),color=Color(0xFF55E6D0),style=MaterialTheme.typography.bodySmall);Text("आंतरिक पुनर्व्यवस्था: %.6f  |  संबंध नवीनीकरण: %.3f%%  |  कण-स्थिति रिकॉर्ड: %d  |  संबंध रिकॉर्ड: %d".format(latest.internalRearrangement,latest.topologyRenewalPercent,latest.particleState.size,latest.connectionState.size),color=Color(0xFFE4A7FF),style=MaterialTheme.typography.bodySmall)}else{Text("अभी कोई बाहरी अवलोकन दर्ज नहीं हुआ है। सेंसर चालू करने पर माप यहाँ दिखेंगे।",color=Color.White)};val relation=internalWorldState.correlation;Text("बाहरी संकेत ↔ आंतरिक बदलाव (सहसंबंध)",color=Color(0xFFE4A7FF),style=MaterialTheme.typography.titleSmall);Text("जोड़े गए नमूने: ${relation.sampleCount} | दृश्य बदलाव ↔ आंतरिक पुनर्व्यवस्था: ${relation.visualVsRearrangement?.let{"%.3f".format(it)}?: "अभी गणना संभव नहीं"} | ध्वनि ↔ आंतरिक पुनर्व्यवस्था: ${relation.soundVsRearrangement?.let{"%.3f".format(it)}?: "अभी गणना संभव नहीं"}",color=Color(0xFFE4A7FF),style=MaterialTheme.typography.bodySmall);Text("दृश्य बदलाव ↔ संबंध नवीनीकरण: ${relation.visualVsTopologyRenewal?.let{"%.3f".format(it)}?: "अभी गणना संभव नहीं"} | ध्वनि ↔ संबंध नवीनीकरण: ${relation.soundVsTopologyRenewal?.let{"%.3f".format(it)}?: "अभी गणना संभव नहीं"}",color=Color(0xFFE4A7FF),style=MaterialTheme.typography.bodySmall);Text("सहसंबंध -1 से +1 तक है। यह केवल साथ-साथ बदलने का संकेत है, कारण या प्रभाव का प्रमाण नहीं। सेंसर बंद/चालू तुलना और नियंत्रित परीक्षण आगे जरूरी होंगे।",color=NMuted,style=MaterialTheme.typography.bodySmall);Text("महत्वपूर्ण: ये माप Internal World बनने का प्रमाण नहीं हैं। पहले हम निष्पक्ष रूप से देखेंगे कि सूचना के भीतर कोई संगठन और स्थिरता वास्तव में उभरती है या नहीं।",color=NMuted,style=MaterialTheme.typography.bodySmall);OutlinedButton(onClick={internalWorldState=internalWorldEngine.clear()}){Text("इस सत्र के अवलोकन साफ़ करें")}}}
  Card(colors=CardDefaults.cardColors(containerColor=NPanel)){Column(Modifier.padding(12.dp),verticalArrangement=Arrangement.spacedBy(8.dp)){Text("1. तंत्र को देखें",color=NAccent,style=MaterialTheme.typography.titleMedium);Text("हरा = सभी पुराने/मौजूदा कण (खिसकने पर भी हरा)  |  बैंगनी = उसी Refresh Cycle में आया नया कण  |  लाल = टूटकर बाहर गया पुराना कण  |  पीली लकीर = पुराने कण का खिसकाव",color=Color.White,style=MaterialTheme.typography.bodySmall);Text("रेखाएँ केवल कणों के दर्ज संबंध दिखाती हैं। वे कणों को खींचती नहीं हैं और सीधी रेखा को बचाने का कोई अलग बल नहीं लगातीं।",color=NMuted,style=MaterialTheme.typography.bodySmall);NaturalCanvas(state,motionReference);Text("धूसर टूटी रेखा: आधा सेकंड पहले कड़ी की स्थिति  |  चमकीली पीली: अभी की वास्तविक कड़ी  |  हल्की पीली जोड़ रेखाएँ: कड़ी के सिरों का वास्तविक विस्थापन  |  लाल: टूटी कड़ी  |  नारंगी: नई बनी कड़ी",color=NMuted,style=MaterialTheme.typography.bodySmall);Text("समय: %.2f सेकंड  |  कुल कण: %d  |  जमा ऊर्जा: %.2f".format(state.metrics.seconds,state.metrics.inside,state.metrics.storedEnergy),color=NMuted);Text("इस अपडेट में बाहर गए: %d  |  अंदर सफलतापूर्वक जुड़े: %d  |  अंतर: %+d".format(state.metrics.exited,state.metrics.entered,state.metrics.entryExitDifferenceThisStep),color=Color(0xFFFFC66D));Text("आखिरी Exchange घटना: बाहर %d  |  अंदर %d".format(state.metrics.exited,state.metrics.entered),color=Color(0xFFFFC66D));Text("कुल Exchange घटनाएँ: %d  |  कुल Exit: %d  |  कुल Entry: %d".format(state.metrics.exchangeEvents,state.metrics.cumulativeExits,state.metrics.cumulativeEntries),color=Color(0xFF70DCCB));Text("संगठन में जुड़े कण: %d / %d (%.1f%%)".format(state.metrics.particlesWithLinks,state.metrics.inside,state.metrics.linkedParticlePercent),color=Color(0xFF70DCCB));Text("सीमा के बाहर रास्ते में: आने वाले %d  |  बाहर जा रहे %d".format(state.metrics.incomingTransitCount,state.metrics.outgoingTransitCount),color=Color(0xFFB69CFF));if(state.metrics.inside==0){Text(if(state.sourcesOn)"WARNING: Population is empty although matter supply is ON. Reset the experiment and inspect the simulation." else "SUPPLY IS OFF: With no incoming matter, particles can leave or expire; an empty window is an expected depletion outcome in this model.",color=Color(0xFFFF9F43))};Text("सभी कणों के औसत केंद्र की माप-बिंदु से दूरी: %.4f".format(state.metrics.systemDisplacementFromPlaceCenter),color=Color.White);Text("पूरे तंत्र के कण: %d  |  तंत्र का फैलाव: %.3f".format(state.metrics.inside,state.metrics.patternRadiusOfGyration),color=Color(0xFFFFC66D));Text("सबसे बड़े जुड़े समूह की चौड़ाई × ऊँचाई: %.3f × %.3f  |  समूह सदस्यता बदलाव: %.1f%%".format(state.metrics.patternWidth,state.metrics.patternHeight,state.metrics.patternChange),color=NMuted);Text("समूह के कणों के बीच दूरी में बदलाव: %.2f%%".format(state.metrics.patternShapeChangePercent),color=Color(0xFFFF9F43));Text("पिछले स्क्रीन अपडेट में कणों का औसत वास्तविक खिसकाव: %.5f".format(visibleFrameMotion(state,previousState).first),color=Color(0xFF55E6D0));Text("पिछले स्क्रीन अपडेट में अधिकतम वास्तविक खिसकाव: %.5f".format(visibleFrameMotion(state,previousState).second),color=Color(0xFF55E6D0));Text("2. पूरे तंत्र को बड़ा करके देखें",color=NAccent,style=MaterialTheme.typography.titleMedium);Text("लाल = बाहर गया कण / टूटा संबंध  |  बैंगनी = नया आया कण  |  नारंगी = नया बना संबंध  |  पीली लकीर = विस्थापन",color=Color.White,style=MaterialTheme.typography.bodySmall);Text("W केवल शुरुआती आकृति है, उसे कोई बल स्थिर नहीं रखता। हरे बिंदु = सभी पुराने/मौजूदा कण, खिसकने पर भी हरे ही रहेंगे; बैंगनी = उसी Refresh Cycle में आया नया कण; लाल = टूटकर बाहर गया पुराना कण और टूटे संबंध; पीली लकीर = पुराने कण का वास्तविक विस्थापन; नारंगी मोटी रेखाएँ = नए संबंध।",color=NMuted,style=MaterialTheme.typography.bodySmall);ZoomedPattern(state,motionReference);Text("3. हर कण की गति और पूरा Pattern Motion",color=NAccent,style=MaterialTheme.typography.titleMedium);Text("साझा पहचान वाले कणों की पिछली स्क्रीन स्थिति से तुलना। नया आया कण इस सूची में तभी आएगा जब उसका पिछला समान ID उपलब्ध होगा।",color=NMuted,style=MaterialTheme.typography.bodySmall);Text("पूरे तंत्र का केंद्र: (%.4f, %.4f)  |  पिछले चरण में केंद्र का खिसकाव: %.5f".format(state.metrics.systemCenterX,state.metrics.systemCenterY,state.metrics.systemCenterMovementPerStep),color=Color.White);Text("पूरे तंत्र का घूर्णन: %.4f° प्रति चरण  |  आंतरिक पुनर्व्यवस्था: %.5f".format(state.metrics.systemRotationDegreesPerStep,state.metrics.internalRearrangementPerStep),color=Color(0xFFFFC66D));Text("पूरे तंत्र का आकार: %.4f × %.4f  |  आकार परिवर्तन: %.3f%%".format(state.metrics.wholeSystemWidth,state.metrics.wholeSystemHeight,state.metrics.wholeSystemShapeChangePercent),color=NMuted);Text("W के सबसे बड़े जुड़े समूह का केंद्र: (%.5f, %.5f)  |  इस चरण में केंद्र का स्थानांतरण: %.5f".format(state.metrics.patternCenterX,state.metrics.patternCenterY,state.metrics.patternCenterShift),color=Color(0xFF55E6D0));Text("W की आंतरिक स्थानिक पुनर्व्यवस्था (केंद्र का स्थानांतरण हटाकर): %.6f प्रति चरण".format(state.metrics.patternInternalRearrangementPerStep),color=Color(0xFFE4A7FF));Text("ध्यान दें: पहली संख्या W-समूह के केंद्र की गति है; दूसरी उसके केंद्र के सापेक्ष कणों की औसत पुनर्व्यवस्था है। दोनों अलग-अलग माप हैं और Refresh के अलावा सामान्य गति/बलों से भी बदल सकते हैं।",color=NMuted,style=MaterialTheme.typography.bodySmall);val recentW=state.history.filter{state.metrics.seconds-it.seconds<=10f};val recentWidths=recentW.map{it.patternWidth}+state.metrics.patternWidth;val recentHeights=recentW.map{it.patternHeight}+state.metrics.patternHeight;Text("W का वास्तविक आकार (सबसे बड़ा जुड़ा समूह): %.4f × %.4f".format(state.metrics.patternWidth,state.metrics.patternHeight),color=Color(0xFF55E6D0));Text("पिछले 10 सेकंड में W चौड़ाई: औसत %.4f | न्यूनतम %.4f | अधिकतम %.4f".format(recentWidths.average(),recentWidths.minOrNull()?:0f,recentWidths.maxOrNull()?:0f),color=Color(0xFF55E6D0),style=MaterialTheme.typography.bodySmall);Text("पिछले 10 सेकंड में W ऊँचाई: औसत %.4f | न्यूनतम %.4f | अधिकतम %.4f".format(recentHeights.average(),recentHeights.minOrNull()?:0f,recentHeights.maxOrNull()?:0f),color=Color(0xFF55E6D0),style=MaterialTheme.typography.bodySmall);Text("इस चरण में वास्तविक आकार बदलाव ΔW / ΔH: %+.5f / %+.5f  |  क्षेत्रफल बदलाव: %+.3f%%".format(state.metrics.patternWidthChangeThisStep,state.metrics.patternHeightChangeThisStep,state.metrics.patternSizeChangePercentThisStep),color=Color(0xFFFFC66D));Text(if(state.metrics.refreshOccurredThisStep) "यह माप वाले चरण में Exit + Entry हुआ है; बदलाव को Refresh वाले चरण के साथ दर्ज किया गया।" else "इस माप वाले चरण में Refresh exchange नहीं हुआ; बदलाव सामान्य गति/स्थानीय बलों से आया।",color=NMuted,style=MaterialTheme.typography.bodySmall);Text("ऊपर का बड़ा दृश्य auto-zoom करता है; वास्तविक आकार के लिए संख्यात्मक W × H देखें। पहला दृश्य fixed scale पर है।",color=NMuted,style=MaterialTheme.typography.bodySmall);Column(verticalArrangement=Arrangement.spacedBy(3.dp)){Text("कणों की सूची: पहले 80 / ${state.particles.size} कण",color=NMuted,style=MaterialTheme.typography.labelSmall);state.particles.sortedBy{it.id}.take(80).forEach{p->val old=previousState.particles.firstOrNull{it.id==p.id};if(old!=null){val dx=p.x-old.x;val dy=p.y-old.y;val distance=kotlin.math.sqrt(dx*dx+dy*dy);Text("कण ${p.id}: Δx ${"%.5f".format(dx)}  Δy ${"%.5f".format(dy)}  कुल खिसकाव ${"%.5f".format(distance)}",color=if(distance>.00001f)Color(0xFF70DCCB) else NMuted,style=MaterialTheme.typography.labelSmall)}}};Text("4. Connection Map — कौन-सा कण किससे जुड़ा है",color=NAccent,style=MaterialTheme.typography.titleMedium);Text("नीचे हर सक्रिय कड़ी का वास्तविक endpoint-ID जोड़ा है। कणों की जगह बदलने पर ID वही रहता है; नया कण नया ID पाता है।",color=NMuted,style=MaterialTheme.typography.bodySmall);Column(verticalArrangement=Arrangement.spacedBy(3.dp)){Text("सक्रिय कड़ियाँ: ${state.links.size}  |  नीचे पहले 120 कड़ियों की लंबाई और बदलाव:",color=Color.White,style=MaterialTheme.typography.bodySmall);state.links.sortedWith(compareBy({minOf(it.a,it.b)},{maxOf(it.a,it.b)})).take(120).forEach{link->val a=state.particles.firstOrNull{it.id==link.a};val b=state.particles.firstOrNull{it.id==link.b};val oldA=previousState.particles.firstOrNull{it.id==link.a};val oldB=previousState.particles.firstOrNull{it.id==link.b};val length=if(a!=null&&b!=null){val dx=b.x-a.x;val dy=b.y-a.y;kotlin.math.sqrt(dx*dx+dy*dy)}else 0f;val oldLength=if(oldA!=null&&oldB!=null){val dx=oldB.x-oldA.x;val dy=oldB.y-oldA.y;kotlin.math.sqrt(dx*dx+dy*dy)}else null;val delta=oldLength?.let{length-it};Text("कण ${link.a} ↔ कण ${link.b}  |  लंबाई %.5f  |  बदलाव %s".format(length,delta?.let{"%+.5f".format(it)}?:"नया/पहली बार"),color=if(delta!=null&&kotlin.math.abs(delta)>.00001f)Color(0xFFFFC66D) else Color(0xFF70DCCB),style=MaterialTheme.typography.bodySmall)}}}}
  Card(colors=CardDefaults.cardColors(containerColor=NPanel)){Column(Modifier.padding(12.dp),verticalArrangement=Arrangement.spacedBy(8.dp)){Text("3. इस प्रयोग का मुख्य सवाल",color=NAccent,style=MaterialTheme.typography.titleMedium);Text("क्या पूरे 80 कणों का तंत्र अपनी शुरुआती जगह से एक साथ खिसक रहा है, या केवल उसके अंदर कणों की स्थिति और आपसी दूरियाँ बदल रही हैं?",color=Color.White,style=MaterialTheme.typography.bodyLarge);Text("इसे समझने के लिए तीन बातें अलग-अलग दर्ज करें:",color=NMuted);Text("• पूरे तंत्र के सभी कणों का औसत केंद्र शुरुआती माप-बिंदु से कितनी दूर है।",color=Color.White,style=MaterialTheme.typography.bodySmall);Text("• पूरे तंत्र के औसत केंद्र में समय के साथ कितना बदलाव हो रहा है।",color=Color.White,style=MaterialTheme.typography.bodySmall);Text("• कणों के आपसी फासले और जुड़े हुए समूहों में कितना बदलाव हो रहा है।",color=Color.White,style=MaterialTheme.typography.bodySmall);Text("निष्कर्ष तभी निकालेंगे जब पूरे तंत्र का स्थानांतरण और उसकी आंतरिक बनावट का बदलाव अलग-अलग मापा जाएगा। अभी का विकृति माप सबसे बड़े जुड़े समूह पर आधारित है; इसे पूरे 300 कणों का माप नहीं मानना है।",color=Color(0xFFFFC66D),style=MaterialTheme.typography.bodySmall)}}
  Card(colors=CardDefaults.cardColors(containerColor=NPanel)){Column(Modifier.padding(12.dp),verticalArrangement=Arrangement.spacedBy(8.dp)){Text("4. प्रयोग को चलाएँ या रोकें",color=NAccent);Row(horizontalArrangement=Arrangement.spacedBy(6.dp)){Button(onClick={running=!running},modifier=Modifier.weight(1f)){Text(if(running)"रोकें" else "फिर चलाएँ")};OutlinedButton(onClick={engine.setSources(!state.sourcesOn);state=engine.snapshot()},modifier=Modifier.weight(1f)){Text(if(state.sourcesOn)"आपूर्ति बंद करें" else "आपूर्ति चालू करें")};OutlinedButton(onClick={refreshEnabled=!refreshEnabled;engine.setRefreshEnabled(refreshEnabled)},modifier=Modifier.weight(1f)){Text(if(refreshEnabled)"Refresh बंद करें" else "Refresh चालू करें")};OutlinedButton(onClick={running=false;engine.reset();refreshEnabled=true;engine.setRefreshEnabled(true);state=engine.snapshot();previousState=state;motionReference=state;running=true},modifier=Modifier.weight(1f)){Text("रीसेट करके चलाएँ")}};Text(if(state.sourcesOn)"पदार्थ और ऊर्जा की आपूर्ति चालू है।" else "आपूर्ति बंद है — पहले से मौजूद गति और ऊर्जा के कारण तंत्र चलता रहेगा।",color=NMuted);Text(if(refreshEnabled)"Refresh चालू है — पूरे तंत्र के सभी कण एक साथ अपडेट होते हैं; कुछ कणों का स्थानीय नवीनीकरण और सीमा/आयु से बाहर जाना भी सक्रिय है।" else "Refresh बंद है — सभी प्रकार का कण नवीनीकरण रुका है; मौजूदा कण चलते और संबंध बदलते रह सकते हैं। सीमा पार करने वाले कण बाहर निकल सकते हैं।",color=NAccent,style=MaterialTheme.typography.bodySmall)}}
  Card(colors=CardDefaults.cardColors(containerColor=NPanel)){Column(Modifier.padding(12.dp),verticalArrangement=Arrangement.spacedBy(8.dp)){Card(colors=CardDefaults.cardColors(containerColor=NPanel)){Column(Modifier.padding(12.dp),verticalArrangement=Arrangement.spacedBy(8.dp)){Text("5. Refresh वाइब्रेशन ऑडियो",color=NAccent,style=MaterialTheme.typography.titleMedium);Text("Refresh का निर्धारित चक्र आने पर Engine पूरे तंत्र के सभी कणों को एक साथ अपडेट करता है। वाइब्रेशन की आवृत्ति प्रति सेकंड पूरे Refresh Cycles की संख्या के अनुपात में बदलती है; यह कणों की गति या संबंधों की अलग-अलग गिनती पर आधारित नहीं है। प्रयोग रोकने पर वाइब्रेशन भी रुकता है। यह मॉडल का ध्वनि-संकेत है, वास्तविक पदार्थ की रिकॉर्ड की गई आवाज़ नहीं।",color=NMuted,style=MaterialTheme.typography.bodySmall);Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(8.dp)){Button(onClick={vibrationAudioOn=!vibrationAudioOn}){Text(if(vibrationAudioOn)"ऑडियो बंद करें" else "वाइब्रेशन ऑडियो चालू करें")};Text(if(vibrationAudioOn)"चल रहा है" else "बंद है",color=if(vibrationAudioOn)NAccent else NMuted)};NMetric("पूरे तंत्र की प्रभावी Refresh गति","${if(latestRunning)"%.2f×".format(stepsPerFrame) else "रुका हुआ"}");NMetric("Refresh Engine स्थिति",if(state.metrics.refreshEnabled)"चालू" else "बंद");NMetric("Global Refresh accumulator","%.2f / 1.00".format(state.metrics.refreshAccumulatorValue));NMetric("Global Refresh में भाग लेने वाले कण","${state.metrics.refreshedPercent.toInt()}%");NMetric("वाइब्रेशन","पूरे तंत्र के Refresh Cycle के अनुपात में")}}
   Text("6. Refresh Engine की गति नियंत्रित करें",color=NAccent);Text("${"%.2f".format(stepsPerFrame)}× Whole-System Refresh गति",color=Color.White);Slider(value=stepsPerFrame,onValueChange={stepsPerFrame=it.coerceIn(.25f,8f)},valueRange=.25f..8f);Row(horizontalArrangement=Arrangement.SpaceBetween,modifier=Modifier.fillMaxWidth()){Text("0.25× धीमा",color=NMuted);Text("8.00× तेज़",color=NMuted)};Text("तेज़ गति पर भी हर physics step 0.016 सेकंड का ही रहता है। अधिकतम 8 छोटे fixed steps प्रति स्क्रीन फ्रेम चलेंगे; कोई बड़ा time-step, अतिरिक्त बल, कृत्रिम कंपन या बदला हुआ refresh नियम नहीं जोड़ा जाता। इससे पूरे coupled simulation के मूल छोटे steps अधिक बार चलेंगे। मोबाइल पर भारी लोड हो तो गति कम करें।",color=NMuted,style=MaterialTheme.typography.bodySmall);Text("8× गति पर CPU और battery का उपयोग बढ़ सकता है; यदि फोन गर्म हो या ऐप धीमा पड़े तो slider घटाएँ।",color=Color(0xFFFFC66D),style=MaterialTheme.typography.bodySmall)}}
  Card(colors=CardDefaults.cardColors(containerColor=NPanel)){Column(Modifier.padding(12.dp),verticalArrangement=Arrangement.spacedBy(8.dp)){Text("7. सिस्टम की गति बनाम पैटर्न का बदलाव",color=NAccent);Text("यहाँ स्थानांतरण और आंतरिक बदलाव अलग-अलग मापे जाते हैं। आंतरिक बनावट का प्रतिशत सभी उन कणों के आपसी जोड़ों की दूरी में बदलाव से निकाला जाता है जो लगातार दोनों चरणों में मौजूद हैं; पूरे तंत्र के केंद्र का स्थानांतरण हटाकर तुलना होती है। नए/बदले कण इस प्रतिशत में शामिल नहीं हैं, इसलिए उनके प्रभाव को अलग दर्ज करना होगा।",color=NMuted,style=MaterialTheme.typography.bodySmall);NMetric("पूरे Open System के केंद्र का बदलाव / चरण","%.5f".format(state.metrics.systemCenterMovementPerStep));NMetric("केंद्र का सामूहिक खिसकाव / चरण","%.5f".format(state.metrics.systemCenterMovementPerStep));NMetric("केंद्र हटाने के बाद औसत आंतरिक स्थानिक बदलाव / चरण","%.6f".format(state.metrics.internalRearrangementPerStep));NMetric("आंतरिक आकार-विकृति (केवल दूरी बदलाव, %)","%.4f%%".format(state.metrics.wholeSystemShapeChangePercent));NMetric("आंतरिक घूर्णन / चरण","%.5f°".format(state.metrics.systemRotationDegreesPerStep));NMetric("पूरे तंत्र की चौड़ाई × ऊँचाई","%.4f × %.4f".format(state.metrics.wholeSystemWidth,state.metrics.wholeSystemHeight));NMetric("पूरे तंत्र का लंबाई/चौड़ाई अनुपात","%.2f : 1".format(state.metrics.wholeSystemAspectRatio));NMetric("मुख्य जुड़े समूह का लंबाई/चौड़ाई अनुपात","%.2f : 1".format(state.metrics.largestPatternAspectRatio));NMetric("सबसे बड़े जुड़े पैटर्न के केंद्र का बदलाव / चरण","%.5f".format(state.metrics.patternCenterShift));NMetric("W-पैटर्न का आंतरिक स्थानिक बदलाव / चरण (केंद्र हटाकर)","%.6f".format(state.metrics.patternInternalRearrangementPerStep));
NMetric("मुख्य पैटर्न में कण",state.metrics.largestPattern.toString());
NMetric("मुख्य पैटर्न से बाहर कण","${(state.metrics.inside-state.metrics.largestPattern).coerceAtLeast(0)}");
NMetric("कुल कणों में मुख्य पैटर्न का हिस्सा","%.1f%%".format(if(state.metrics.inside<=0)0f else state.metrics.largestPattern*100f/state.metrics.inside));
NMetric("अलग जुड़े हुए समूह",state.metrics.clusters.toString());NMetric("कम-से-कम एक संबंध वाले कण",state.metrics.particlesWithLinks.toString());NMetric("संबंध वाले कणों का हिस्सा","%.1f%%".format(state.metrics.linkedParticlePercent));NMetric("पिछले चरण के पुराने संबंधों में बचे","%.1f%%".format(state.metrics.oldLinkRetentionPercent));NMetric("बची हुई कड़ियों की औसत लंबाई में बदलाव","%.5f".format(state.metrics.avgRetainedLinkLengthChange));NMetric("बची हुई कड़ियों का औसत कोण बदलाव","%.2f°".format(state.metrics.avgRetainedLinkAngleChangeDegrees));NMetric("ज्यामिति बदली हुई पुरानी कड़ियाँ",state.metrics.linksWithGeometryChange.toString());NMetric("जाँची गई बची पुरानी कड़ियाँ",state.metrics.retainedConnectionCount.toString());NMetric("कड़ियों का Topology Renewal सूचक","%.1f%%".format(state.metrics.topologyRenewalPercent));NMetric("पैटर्न के अंदर आपसी दूरियों की विकृति","%.3f%%".format(state.metrics.patternShapeChangePercent));NMetric("पैटर्न की चौड़ाई × ऊँचाई","%.4f × %.4f".format(state.metrics.patternWidth,state.metrics.patternHeight));NMetric("पिछले चरण से पैटर्न की समानता","%.2f%%".format(state.metrics.patternSimilarityPercent));
Text("समानता का आधार: सबसे बड़ा जुड़ा समूह (${state.metrics.largestPattern} / ${state.metrics.inside} कण)। यदि यह समूह बहुत छोटा है, तो ऊँची समानता पूरे Open System की निरंतरता नहीं बताती।",color=Color(0xFFFFC66D),style=MaterialTheme.typography.bodySmall);Text("पूरे तंत्र की संबंध-स्थिति: यहाँ जुड़े कणों का हिस्सा उन अलग-अलग कणों को गिनता है जिनका कम-से-कम एक सक्रिय संबंध है; यह एक ही समूह में जुड़े होने का प्रमाण नहीं है। पुराने संबंधों में बचे प्रतिशत की गणना पिछले चरण के संबंधों में से इस चरण में कायम संबंधों से होती है। नए संबंध अलग माप में दिखते हैं।",color=Color(0xFFFFC66D),style=MaterialTheme.typography.bodySmall);Text("ध्यान दें: यदि सिस्टम का केंद्र आगे बढ़ता है लेकिन अंदर की दूरियाँ/आकार लगभग नहीं बदलते, तो यह मुख्यतः स्थानांतरण है। यदि अंदर की दूरियाँ बदलती हैं, तो यह आंतरिक विकृति है। पैटर्न का केंद्र बदलना अपने-आप में आकृति बदलने का प्रमाण नहीं है।",color=Color(0xFFFFC66D),style=MaterialTheme.typography.bodySmall)}}
  Card(colors=CardDefaults.cardColors(containerColor=NPanel)){Column(Modifier.padding(12.dp),verticalArrangement=Arrangement.spacedBy(8.dp)){Text("8. समय के साथ बदलाव",color=NAccent);Text("यह आलेख समय के साथ केंद्र की दूरी, पीले समूह की चौड़ाई-ऊँचाई और आकार की समानता में बदलाव दिखाता है। अलग-अलग रेखाओं के माप अलग हैं।",color=NMuted,style=MaterialTheme.typography.bodySmall);HistoryChart(state.history);Text("दर्ज माप: ${state.history.size}  |  ताज़ा समय: %.1f सेकंड  |  लगातार दो मापों की समानता: %.1f%%".format(state.history.lastOrNull()?.seconds?:0f,state.history.lastOrNull()?.patternSimilarityPercent?:0f),color=NMuted)}}
  Card(colors=CardDefaults.cardColors(containerColor=NPanel)){Column(Modifier.padding(12.dp),verticalArrangement=Arrangement.spacedBy(8.dp)){Text("9. शुरुआती बनावट से तुलना",color=NAccent);Text("यह पूरे वर्तमान कण-समूह की तुलना शुरुआती W बनावट से करता है। इसमें केवल सबसे बड़ा समूह नहीं, सभी कण शामिल हैं। यह कणों की पहचान सुरक्षित रहने का प्रमाण नहीं है।",color=NMuted,style=MaterialTheme.typography.bodySmall);InitialPatternHistoryChart(state.history);NMetric("शुरुआती W जैसी बनावट की समानता","%.1f%%".format(state.metrics.initialPatternSimilarityPercent));NMetric("शुरुआती जगह पर W-पैटर्न के बचे रहने का माप","%.1f%%".format(state.metrics.fixedPlaceSimilarityPercent));NMetric("पिछले 10 सेकंड — औसत समानता","%.1f%%".format(state.metrics.initialSimilarityLast10sAverage));NMetric("पिछले 10 सेकंड — न्यूनतम / अधिकतम","%.1f%% / %.1f%%".format(state.metrics.initialSimilarityLast10sMinimum,state.metrics.initialSimilarityLast10sMaximum));NMetric("पूरे प्रयोग — औसत समानता","%.1f%%".format(state.metrics.initialSimilarityAverage));NMetric("पूरे प्रयोग — न्यूनतम / अधिकतम","%.1f%% / %.1f%%".format(state.metrics.initialSimilarityMinimum,state.metrics.initialSimilarityMaximum))}}
  Card(colors=CardDefaults.cardColors(containerColor=NPanel)){Column(Modifier.padding(12.dp),verticalArrangement=Arrangement.spacedBy(7.dp)){Text("10. प्रयोग के विस्तृत माप",color=NAccent);NMetric("Matter inside",state.metrics.inside.toString());NMetric("Interactions / links",state.metrics.links.toString());NMetric("इस चरण में पुराने टूटे संबंध",state.metrics.brokenLinksThisStep.toString());NMetric("इस चरण में नए बने संबंध",state.metrics.newLinksThisStep.toString());NMetric("नए संबंध के लिए पास में उपलब्ध जोड़े",state.metrics.eligibleLinkCandidatesThisStep.toString());NMetric("इस चरण में बिना बदले रह गए टूटे संबंध",(state.metrics.brokenLinksThisStep-state.metrics.newLinksThisStep).coerceAtLeast(0).toString());NMetric("अब तक अपूरित टूटे संबंध",(state.metrics.totalBrokenLinks-state.metrics.totalNewLinks).coerceAtLeast(0).toString());NMetric("Refresh से टूटे पुराने संबंध",state.metrics.refreshedLinkBreaksThisStep.toString());NMetric("कण Refresh होने से टूटे संबंध",state.metrics.linksBrokenByParticleRefreshThisStep.toString());NMetric("दूरी बढ़ने से टूटे संबंध",state.metrics.linksBrokenByDistanceThisStep.toString());NMetric("दूरी से टूटे संबंधों की औसत दूरी","%.4f".format(state.metrics.averageBrokenLinkDistanceThisStep));NMetric("दूरी से टूटे संबंधों की अधिकतम दूरी","%.4f".format(state.metrics.maxBrokenLinkDistanceThisStep));NMetric("अब तक कुल टूटे / नए संबंध","${state.metrics.totalBrokenLinks} / ${state.metrics.totalNewLinks}");NMetric("Detected groups",state.metrics.clusters.toString());NMetric("Active distributed Reaction Areas",state.reactionAreas.size.toString());NMetric("Largest connected group (not whole system)",state.metrics.largestPattern.toString());NMetric("Largest group / all particles","${state.metrics.largestPattern} / ${state.metrics.inside} (${ "%.1f".format(state.metrics.largestGroupPercent) }%)");NMetric("Particles outside largest group",state.metrics.particlesOutsideLargestGroup.toString());NMetric("Isolated particles (zero links)",state.metrics.isolatedParticles.toString());NMetric("Group sizes, largest first",state.metrics.groupSizeSummary.ifBlank{"—"});NMetric("All-particle geometric center (x, y)","%.3f, %.3f".format(state.metrics.systemCenterX,state.metrics.systemCenterY));NMetric("All-particle center distance from fixed place center","%.4f".format(state.metrics.systemDisplacementFromPlaceCenter));NMetric("All-particle center movement / step","%.4f".format(state.metrics.systemCenterMovementPerStep));NMetric("Whole-system rotation / step (degrees)","%.4f°".format(state.metrics.systemRotationDegreesPerStep));NMetric("All-particle width × height","%.4f × %.4f".format(state.metrics.wholeSystemWidth,state.metrics.wholeSystemHeight));NMetric("All-particle aspect ratio","%.2f : 1".format(state.metrics.wholeSystemAspectRatio));NMetric("Largest-group aspect ratio","%.2f : 1".format(state.metrics.largestPatternAspectRatio));NMetric("Largest-group center (x, y)","%.2f, %.2f".format(state.metrics.patternCenterX,state.metrics.patternCenterY));NMetric("Largest-group center movement / step","%.3f".format(state.metrics.patternCenterShift));NMetric("Largest-group center distance from place center","%.3f".format(state.metrics.centerDriftFromReference));NMetric("Largest-group radius (RMS)","%.3f".format(state.metrics.patternRadiusOfGyration));NMetric("Internal shape deformation (%)","%.2f".format(state.metrics.patternShapeChangePercent));NMetric("Adjacent-step pattern similarity (%)","%.1f%%".format(state.metrics.patternSimilarityPercent));NMetric("Similarity to initial pattern (%)","%.1f%%".format(state.metrics.initialPatternSimilarityPercent));NMetric("Pattern footprint (width × height)","%.2f × %.2f".format(state.metrics.patternWidth,state.metrics.patternHeight));NMetric("Pattern membership change","%.1f%%".format(state.metrics.patternChange));NMetric("Matter entered / exited","${state.metrics.entered} / ${state.metrics.exited}");NMetric("Occupied cells retained (%)","%.1f%%".format(state.metrics.occupiedCellsRetainedPercent));NMetric("Occupied-region renewal / change (%)","%.1f%%".format(state.metrics.occupiedRegionRenewalPercent));NMetric("New / vacated occupied cells","${state.metrics.occupiedCellsAdded} / ${state.metrics.occupiedCellsVacated}");NMetric("Occupied-region shift (grid units)","%.4f".format(state.metrics.occupiedRegionShift));NMetric("Local replacements","${state.metrics.localReplacements}");NMetric("सीमा के पास कण (|x| या |y| ≥ 0.85)",state.metrics.boundaryZoneParticles.toString());NMetric("इस Refresh Cycle में पर्यावरण से प्रवेश",state.metrics.entered.toString());NMetric("इस Refresh Cycle में सीमा पार करके बाहर",state.metrics.exited.toString());NMetric("Entry − Exit (जनसंख्या बदलाव)",state.metrics.entryExitDifferenceThisStep.toString());NMetric("इस चरण में Refresh हुए कण (%)","%.1f%%".format(state.metrics.refreshedPercent));NMetric("अब तक कुल स्थानीय Refresh","${state.metrics.totalLocalRefreshes}");NMetric("अब तक कुल बदले गए कण","${state.metrics.totalAllReplacements}");NMetric("प्रयोग के दौरान स्थानीय Refresh का अनुपात","%.2f%%".format(if(state.metrics.inside==0)0f else state.metrics.totalLocalRefreshes*100f/state.metrics.inside));NMetric("Average old-to-new particle renewal distance","%.4f".format(state.metrics.averageRefreshShift));NMetric("Average renewal displacement X / Y","%.4f / %.4f".format(state.metrics.averageRefreshShiftX,state.metrics.averageRefreshShiftY));NMetric("Energy added / lost","%.2f / %.2f".format(state.metrics.energyAdded,state.metrics.energyLost));NMetric("सक्रिय संबंधों की स्प्रिंग ऊर्जा","%.5f".format(state.metrics.activeSpringPotential));NMetric("इस चरण में टूटे संबंधों की स्प्रिंग ऊर्जा","%.5f".format(state.metrics.brokenSpringPotentialThisStep));NMetric("नए संबंधों की शुरुआती स्प्रिंग ऊर्जा","%.5f".format(state.metrics.formedSpringPotentialThisStep));NMetric("कणों की गतिज ऊर्जा (mass = 1)","%.5f".format(state.metrics.kineticEnergy));NMetric("विद्युत-जैसी अंतःक्रिया की संभावित ऊर्जा","%.6f".format(state.metrics.electrostaticPotential));NMetric("कुल यांत्रिक + विद्युत-जैसी ऊर्जा","%.5f".format(state.metrics.mechanicalEnergy))}}
  Text("ENERGY NOTE: Energy values are normalized toy-model spring/kinetic estimates, not chemical bond energies. New links are assigned their current distance as rest length, so their initial spring potential is zero by construction. Broken-link potential is measured immediately before removal. Kinetic energy assumes unit particle mass. These values do not yet form a complete conserved-energy ledger because random driving, damping, source energy, and refresh exchange are not fully itemized.\nEXPERIMENT NOTE: This branch tests continuous local refresh while allowing free motion. The experiment starts with a connected W-shaped system. Its local links are flexible: they can stretch, break, and reform during refresh; no global force locks the W geometry in place; any net system movement must emerge from particle dynamics and matter exchange. The fixed observation-space center is only a measuring reference. This is an exploratory hypothesis model, not validated physics. A reference center is recorded at initialization for measurement only; it does not attract or constrain particles. The all-particle geometric center (equal particle weights in this prototype) is measured against the fixed observation-window center (0, 0); it is not yet a mass-weighted center of mass. The largest connected group is measured separately and is not automatically assumed to be the whole Open System; the window center never moves and exerts no force. The system starts as a symmetric population around that center, then may drift freely. The internal pattern center is measured separately. Occupied-region renewal is estimated from a fixed 20×20 occupancy grid: retained cells, newly occupied cells, vacated cells, and the shift of the occupied-cell centroid are compared between consecutive steps. This is an operational spatial-occupancy proxy, not proof that physical space itself is renewed. Grid resolution and cell boundaries affect the measurements. Pattern similarity compares the largest connected group before and after a step after independently centering and uniformly size-normalizing each shape on a 20×20 grid; it is therefore a shape-resemblance score, not identity continuity, and may hide absolute size changes. Pattern width, height, and membership are measured separately. The score is not forced toward 100%. Similarity is also stored in one-second history samples so longer-term rises, falls, and repeated resemblance can be inspected; the adjacent-step score compares consecutive shapes, while the separate initial-pattern score compares the current largest connected group with the initial largest connected group captured at initialization/reset. Both use translation- and scale-normalized shape cells, so neither measures absolute size nor proves continuity of particle identity. The initial reference is a fixed recorded shape, not a force or target; the simulation is not pushed to reproduce it. The screen also reports the average, minimum, and maximum initial-pattern similarity across the recorded run and within the latest 10-second sample window. These statistics summarize the sampled one-second history plus the current reading; they are descriptive summaries, not evidence of a physical law. No target shape or direction is imposed. Particles interact through generic short-range repulsion and weak nearby attraction; these are provisional test rules, not established laws for the imagined substance. Random motion, matter/energy supply, and local constituent renewal are included. Turning sources OFF stops energy input and incoming matter at the boundary. Local refresh remains independently controlled by the Refresh switch; existing motion and stored energy continue to evolve.",color=NMuted,style=MaterialTheme.typography.bodySmall)
 }
}
private fun visibleFrameMotion(current:OpenSnapshot,previous:OpenSnapshot):Pair<Float,Float>{val old=previous.particles.associateBy{it.id};val shifts=current.particles.mapNotNull{p->val q=old[p.id]?:return@mapNotNull null;kotlin.math.sqrt((p.x-q.x)*(p.x-q.x)+(p.y-q.y)*(p.y-q.y))};return if(shifts.isEmpty())0f to 0f else shifts.average().toFloat() to (shifts.maxOrNull()?:0f)}
@Composable private fun NaturalCanvas(state:OpenSnapshot,previous:OpenSnapshot){
 Canvas(Modifier.fillMaxWidth().height(300.dp).background(Color(0xFF0B1B2D),RoundedCornerShape(12.dp))){
  val m=18.dp.toPx();val left=m;val top=m;val w=size.width-2*m;val h=size.height-2*m
  val scale=minOf(w/2.5f,h/2.5f)
  fun mapPoint(x:Float,y:Float)=Offset(left+w*.5f+x*scale,top+h*.5f-y*scale)
  val pts=state.particles.associate{it.id to mapPoint(it.x,it.y)}
  val oldById=previous.particles.associateBy{it.id};val oldPts=previous.particles.associate{it.id to mapPoint(it.x,it.y)}
  state.reactionAreas.forEach{area->val p=mapPoint(area.x,area.y);drawCircle(Color(0xFFFFC66D).copy(alpha=.15f),13.dp.toPx(),p);drawCircle(Color(0xFFFFC66D),8.dp.toPx(),p,style=Stroke(1.6.dp.toPx()))}
  state.links.forEach{link->
   val a=pts[link.a];val b=pts[link.b]
   if(a!=null&&b!=null){
    val oa=oldPts[link.a];val ob=oldPts[link.b]
    val linkColor=when{link.restLength<.045f->Color(0xFF55E6D0);link.restLength<.10f->Color(0xFF64A8FF);link.restLength<.20f->Color(0xFFB69CFF);link.restLength<.34f->Color(0xFFFFC66D);else->Color(0xFFFF9F43)}
    val linkWidth=when{link.restLength<.045f->2.8f;link.restLength<.10f->2.5f;link.restLength<.20f->2.3f;link.restLength<.34f->2.1f;else->1.9f}
    drawLine(linkColor.copy(alpha=.96f),a,b,linkWidth.dp.toPx())
    if(oa!=null&&ob!=null){
     val da=(a-oa).getDistance();val db=(b-ob).getDistance()
     val oldVector=ob-oa;val newVector=b-a
     val lengthChange=kotlin.math.abs(newVector.getDistance()-oldVector.getDistance())
     val oldAngle=kotlin.math.atan2(oldVector.y,oldVector.x)
     val newAngle=kotlin.math.atan2(newVector.y,newVector.x)
     var angleChange=kotlin.math.abs(newAngle-oldAngle)
     if(angleChange>Math.PI.toFloat())angleChange=(2f*Math.PI.toFloat()-angleChange)
     val movement=(da+db)*.5f
     if(movement>.65f||lengthChange>.65f||angleChange>.012f){
      // Dashed grey = measured bond position half a second earlier.
      drawLine(Color(0xFF8996A8),oa,ob,2.dp.toPx(),pathEffect=androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(5f,4f)))
      // Bright gold = the same bond at its current measured position.
      drawLine(Color(0xFFFFC66D),a,b,3.6.dp.toPx())
      // Endpoint connectors reveal actual sliding, stretching and rotation.
      drawLine(Color(0xFFFFE0A3),oa,a,2.dp.toPx())
      drawLine(Color(0xFFFFE0A3),ob,b,2.dp.toPx())
      drawCircle(Color(0xFFFFE0A3),3.dp.toPx(),a)
      drawCircle(Color(0xFFFFE0A3),3.dp.toPx(),b)
     }
    }
   }
  }
  // Refresh handoff overlay: dashed red = old edge; bright violet = the
  // same surviving neighbour relation after the particle identity is replaced.
  state.refreshLinkVisualsThisStep.forEach{edge->
   val oldA=mapPoint(edge.oldAx,edge.oldAy);val oldB=mapPoint(edge.oldBx,edge.oldBy)
   val newA=mapPoint(edge.newAx,edge.newAy);val newB=mapPoint(edge.newBx,edge.newBy)
   drawLine(Color(0xFFFF6B6B),oldA,oldB,4.dp.toPx(),pathEffect=androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(5f,4f)))
   drawLine(Color(0xFFE4A7FF),newA,newB,4.dp.toPx())
   drawLine(Color(0xFFFFC66D),oldA,newA,1.8.dp.toPx())
   drawLine(Color(0xFFFFC66D),oldB,newB,1.8.dp.toPx())
   drawCircle(Color(0xFFE4A7FF),4.dp.toPx(),newA);drawCircle(Color(0xFFE4A7FF),4.dp.toPx(),newB)
  }
  // Movement arrows are magnified 10x for visibility; simulation coordinates are untouched.
  state.particles.forEach{p->val now=pts[p.id]?:return@forEach;val old=oldPts[p.id]?:return@forEach;val dx=now.x-old.x;val dy=now.y-old.y
   if(kotlin.math.sqrt(dx*dx+dy*dy)>.00008f){val tip=Offset(now.x+dx*10f,now.y+dy*10f);val angle=kotlin.math.atan2(dy,dx);val head=5.dp.toPx()
    drawLine(Color(0xFFFFC66D),now,tip,2.dp.toPx())
    drawLine(Color(0xFFFFC66D),tip,Offset(tip.x-head*kotlin.math.cos(angle-.55f),tip.y-head*kotlin.math.sin(angle-.55f)),2.dp.toPx())
    drawLine(Color(0xFFFFC66D),tip,Offset(tip.x-head*kotlin.math.cos(angle+.55f),tip.y-head*kotlin.math.sin(angle+.55f)),2.dp.toPx())
   }
  }
  state.outgoingParticlesThisStep.forEach{p->val point=mapPoint(p.x,p.y);val tail=mapPoint(p.x-p.vx*.12f,p.y-p.vy*.12f);drawLine(Color(0xFFFF5252),tail,point,3.dp.toPx());drawCircle(Color(0xFFFF5252),5.dp.toPx(),point)}
  state.incomingParticlesThisStep.forEach{p->val point=mapPoint(p.x,p.y);val live=state.particles.firstOrNull{it.id==p.id};val target=live?.let{mapPoint(it.x,it.y)};if(target!=null){drawLine(Color(0xFFB69CFF),point,target,3.dp.toPx());drawCircle(Color(0xFFB69CFF),5.dp.toPx(),point);drawCircle(Color(0xFFB69CFF).copy(alpha=.35f),8.dp.toPx(),target)}}
  state.brokenLinksVisualThisStep.forEach{l->drawLine(Color(0xFFFF5252),mapPoint(l.ax,l.ay),mapPoint(l.bx,l.by),2.dp.toPx(),pathEffect=androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(7f,5f)))}
  state.newLinksThisStep.forEach{l->val a=pts[l.a];val b=pts[l.b];if(a!=null&&b!=null)drawLine(Color(0xFFFF9F43),a,b,2.5.dp.toPx())}
  state.particles.forEach{p->val point=pts[p.id]?:return@forEach;drawCircle(if(oldById[p.id]==null||p.age<1.2f)Color(0xFFB69CFF) else NAccent,5.8.dp.toPx(),point);drawCircle(Color(0xFF071525).copy(alpha=.65f),1.7.dp.toPx(),point)}
  // White crosshair marks the measured centroid of every live particle, not the canvas midpoint.
  val center=mapPoint(state.metrics.systemCenterX,state.metrics.systemCenterY);drawCircle(Color.White,7.dp.toPx(),center,style=Stroke(2.dp.toPx()));drawLine(Color.White,Offset(center.x-12.dp.toPx(),center.y),Offset(center.x+12.dp.toPx(),center.y),2.dp.toPx());drawLine(Color.White,Offset(center.x,center.y-12.dp.toPx()),Offset(center.x,center.y+12.dp.toPx()),2.dp.toPx())
 }
}
@Composable private fun ZoomedPattern(state:OpenSnapshot,previous:OpenSnapshot){
 Canvas(Modifier.fillMaxWidth().height(420.dp).background(Color(0xFF0B1B2D),RoundedCornerShape(10.dp))){
  val pad=28.dp.toPx()
  // Shared previous/current frame: current-only auto-fit hides whole-pattern translation.
  val allParticles=previous.particles+state.particles
  val minX=(allParticles.minOfOrNull{it.x}?:-1f)
  val maxX=(allParticles.maxOfOrNull{it.x}?:1f)
  val minY=(allParticles.minOfOrNull{it.y}?:-1f)
  val maxY=(allParticles.maxOfOrNull{it.y}?:1f)
  val spanX=(maxX-minX).coerceAtLeast(.08f)
  val spanY=(maxY-minY).coerceAtLeast(.08f)
  val scale=minOf((size.width-2*pad)/spanX,(size.height-2*pad)/spanY)
  val cx=(minX+maxX)*.5f;val cy=(minY+maxY)*.5f
  fun point(x:Float,y:Float)=Offset(size.width*.5f+(x-cx)*scale,size.height*.5f-(y-cy)*scale)
  val pts=state.particles.associate{it.id to point(it.x,it.y)}
  val byId=state.particles.associateBy{it.id}
  val neighbors=state.links.flatMap{listOf(it.a to it.b,it.b to it.a)}.groupBy({it.first},{it.second})
  // Draw each actual live bond first, as a thin line, so adjacent nodes do not merge into a solid W.
  val previousParticles=previous.particles.associateBy{it.id}
  // Show old and current geometry for every continuing bond, including subtle movement.
  state.links.forEach{link->
   val a=pts[link.a];val b=pts[link.b]
   if(a!=null&&b!=null){
    val oldA=previousParticles[link.a]?.let{point(it.x,it.y)}
    val oldB=previousParticles[link.b]?.let{point(it.x,it.y)}
    if(oldA!=null&&oldB!=null){
     drawLine(Color(0xFF8996A8).copy(alpha=.9f),oldA,oldB,2.dp.toPx(),pathEffect=androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(5f,4f)))
     drawLine(Color(0xFFFFD27A),oldA,a,1.8.dp.toPx())
     drawLine(Color(0xFFFFD27A),oldB,b,1.8.dp.toPx())
     drawCircle(Color(0xFFFFD27A),3.dp.toPx(),oldA)
     drawCircle(Color(0xFFFFD27A),3.dp.toPx(),oldB)
     drawCircle(Color(0xFFFFF0C2),2.dp.toPx(),a)
     drawCircle(Color(0xFFFFF0C2),2.dp.toPx(),b)
     val oldMid=Offset((oldA.x+oldB.x)*.5f,(oldA.y+oldB.y)*.5f)
     val newMid=Offset((a.x+b.x)*.5f,(a.y+b.y)*.5f)
     drawLine(Color(0xFFFFB84D),oldMid,newMid,2.dp.toPx())
    }
    val linkColor=when{link.restLength<.045f->Color(0xFF55E6D0);link.restLength<.10f->Color(0xFF64A8FF);link.restLength<.20f->Color(0xFFB69CFF);link.restLength<.34f->Color(0xFFFFC66D);else->Color(0xFFFF9F43)}
    val linkWidth=when{link.restLength<.045f->2.0f;link.restLength<.10f->1.8f;link.restLength<.20f->1.6f;link.restLength<.34f->1.4f;else->1.2f}
    drawLine(linkColor.copy(alpha=.98f),a,b,linkWidth.dp.toPx())
   }
  }
  state.brokenLinksVisualThisStep.forEach{edge->
   drawLine(Color(0xFFFF6262),point(edge.ax,edge.ay),point(edge.bx,edge.by),1.5.dp.toPx(),pathEffect=androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(5f,4f)))
  }
  state.newLinksThisStep.forEach{link->
   val a=pts[link.a];val b=pts[link.b]
   if(a!=null&&b!=null)drawLine(Color(0xFFFFA34B),a,b,2.dp.toPx())
  }
  state.particles.forEach{p->
   val at=pts[p.id]?:return@forEach
   drawCircle(Color(0xFF55DCC4),3.1.dp.toPx(),at)
   drawCircle(Color(0xFF071525),1.15.dp.toPx(),at)
   // Put each particle ID on alternating sides of its local connection direction.
   val adjacent=(neighbors[p.id]?:emptyList()).mapNotNull{byId[it]}
   val tangent=if(adjacent.isNotEmpty()){
    val mx=adjacent.map{it.x-p.x}.average().toFloat()
    val my=adjacent.map{it.y-p.y}.average().toFloat()
    val length=kotlin.math.sqrt(mx*mx+my*my).coerceAtLeast(.0001f)
    Offset(-my/length,mx/length)
   }else Offset(0f,-1f)
   val slot=(p.id%4L).toInt()
   val side=if(slot==0||slot==2)1f else -1f
   val along=if(slot<2)-1f else 1f
   val offset=(9f+(slot%2)*4f).dp.toPx()
   val tx=at.x+tangent.x*offset*side+along*3.dp.toPx()
   val ty=at.y+tangent.y*offset*side-2.dp.toPx()
   val label=p.id.toString()
   val textSize=5.4f.dp.toPx()
   val ink=android.graphics.Paint().apply{color=android.graphics.Color.WHITE;this.textSize=textSize;isAntiAlias=true;style=android.graphics.Paint.Style.FILL}
   val bounds=android.graphics.Rect()
   ink.getTextBounds(label,0,label.length,bounds)
   val bg=android.graphics.RectF(tx-2.dp.toPx(),ty-bounds.height()-2.dp.toPx(),tx+bounds.width()+2.dp.toPx(),ty+2.dp.toPx())
   val plate=android.graphics.Paint().apply{color=android.graphics.Color.rgb(7,21,37);isAntiAlias=true;style=android.graphics.Paint.Style.FILL}
   drawContext.canvas.nativeCanvas.drawRoundRect(bg,2.dp.toPx(),2.dp.toPx(),plate)
   drawContext.canvas.nativeCanvas.drawText(label,tx,ty,ink)
  }
  state.outgoingParticlesThisStep.forEach{p->drawCircle(Color(0xFFFF5252),4.dp.toPx(),point(p.x,p.y))}
  state.incomingParticlesThisStep.forEach{p->drawCircle(Color(0xFFB69CFF),4.dp.toPx(),point(p.x,p.y))}
 }
}
@Composable private fun HistoryChart(history:List<OpenHistoryPoint>){
 Canvas(Modifier.fillMaxWidth().height(150.dp).background(Color(0xFF0B1B2D),RoundedCornerShape(10.dp))){
  val left=24.dp.toPx();val right=size.width-10.dp.toPx();val top=12.dp.toPx();val bottom=size.height-22.dp.toPx();drawLine(NMuted.copy(alpha=.5f),Offset(left,bottom),Offset(right,bottom),1.dp.toPx());drawLine(NMuted.copy(alpha=.5f),Offset(left,top),Offset(left,bottom),1.dp.toPx())
  if(history.size>1){val maxD=(history.maxOf{it.allCenterDistance}).coerceAtLeast(.001f);val maxW=(history.maxOf{it.patternWidth}).coerceAtLeast(.001f);val maxH=(history.maxOf{it.patternHeight}).coerceAtLeast(.001f);val maxInternal=(history.maxOf{it.patternInternalRearrangementPerStep}).coerceAtLeast(.000001f);for(i in 1 until history.size){val a=history[i-1];val b=history[i];val x1=left+(right-left)*(i-1).toFloat()/(history.size-1);val x2=left+(right-left)*i.toFloat()/(history.size-1);val y1=bottom-(bottom-top)*(a.allCenterDistance/maxD);val y2=bottom-(bottom-top)*(b.allCenterDistance/maxD);drawLine(Color(0xFF55E6D0),Offset(x1,y1),Offset(x2,y2),2.dp.toPx());val w1=bottom-(bottom-top)*(a.patternWidth/maxW);val w2=bottom-(bottom-top)*(b.patternWidth/maxW);drawLine(Color(0xFFFFC66D),Offset(x1,w1),Offset(x2,w2),2.dp.toPx());val h1=bottom-(bottom-top)*(a.patternHeight/maxH);val h2=bottom-(bottom-top)*(b.patternHeight/maxH);drawLine(Color(0xFFFF9F43),Offset(x1,h1),Offset(x2,h2),2.dp.toPx());val sim1=bottom-(bottom-top)*(a.patternSimilarityPercent.coerceIn(0f,100f)/100f);val sim2=bottom-(bottom-top)*(b.patternSimilarityPercent.coerceIn(0f,100f)/100f);drawLine(Color(0xFFB69CFF),Offset(x1,sim1),Offset(x2,sim2),2.dp.toPx());val internal1=bottom-(bottom-top)*(a.patternInternalRearrangementPerStep/maxInternal);val internal2=bottom-(bottom-top)*(b.patternInternalRearrangementPerStep/maxInternal);drawLine(Color(0xFFE4A7FF),Offset(x1,internal1),Offset(x2,internal2),2.dp.toPx())}}
 }
 Row(horizontalArrangement=Arrangement.spacedBy(14.dp)){Text("● केंद्र की दूरी",color=Color(0xFF55E6D0),style=MaterialTheme.typography.labelSmall);Text("● समूह की चौड़ाई",color=Color(0xFFFFC66D),style=MaterialTheme.typography.labelSmall);Text("● समूह की ऊँचाई",color=Color(0xFFFF9F43),style=MaterialTheme.typography.labelSmall);Text("● समानता (0–100%)",color=Color(0xFFB69CFF),style=MaterialTheme.typography.labelSmall);Text("● W का आंतरिक बदलाव",color=Color(0xFFE4A7FF),style=MaterialTheme.typography.labelSmall)}
}
@Composable private fun InitialPatternHistoryChart(history:List<OpenHistoryPoint>){
 Canvas(Modifier.fillMaxWidth().height(150.dp).background(Color(0xFF0B1B2D),RoundedCornerShape(10.dp))){
  val left=24.dp.toPx();val right=size.width-10.dp.toPx();val top=12.dp.toPx();val bottom=size.height-22.dp.toPx();drawLine(NMuted.copy(alpha=.5f),Offset(left,bottom),Offset(right,bottom),1.dp.toPx());drawLine(NMuted.copy(alpha=.5f),Offset(left,top),Offset(left,bottom),1.dp.toPx())
  if(history.size>1){for(i in 1 until history.size){val a=history[i-1];val b=history[i];val x1=left+(right-left)*(i-1).toFloat()/(history.size-1);val x2=left+(right-left)*i.toFloat()/(history.size-1);val y1=bottom-(bottom-top)*(a.initialPatternSimilarityPercent.coerceIn(0f,100f)/100f);val y2=bottom-(bottom-top)*(b.initialPatternSimilarityPercent.coerceIn(0f,100f)/100f);drawLine(Color(0xFFB69CFF),Offset(x1,y1),Offset(x2,y2),2.dp.toPx());val f1=bottom-(bottom-top)*(a.fixedPlaceSimilarityPercent.coerceIn(0f,100f)/100f);val f2=bottom-(bottom-top)*(b.fixedPlaceSimilarityPercent.coerceIn(0f,100f)/100f);drawLine(Color(0xFFFFC66D),Offset(x1,f1),Offset(x2,f2),2.dp.toPx())}}
 }
 Row(horizontalArrangement=Arrangement.spacedBy(12.dp)){Text("● शुरुआती W जैसी बनावट (आकार/स्थान हटाकर)",color=Color(0xFFB69CFF),style=MaterialTheme.typography.labelSmall);Text("● शुरुआती जगह पर बची बनावट",color=Color(0xFFFFC66D),style=MaterialTheme.typography.labelSmall)}
}
@Composable private fun NMetric(label:String,value:String){Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween,verticalAlignment=Alignment.CenterVertically){Text(label,color=NMuted,modifier=Modifier.weight(1f));Text(value,color=Color.White)}}
