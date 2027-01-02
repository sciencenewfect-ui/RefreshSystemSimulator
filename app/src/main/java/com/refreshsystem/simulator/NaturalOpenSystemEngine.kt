package com.refreshsystem.simulator

import kotlin.random.Random

data class OpenParticle(val id:Long,val x:Float,val y:Float,val vx:Float,val vy:Float,val energy:Float,val age:Float,val charge:Float=0f)
data class OpenLink(val a:Long,val b:Long,val restLength:Float=.028f)
data class BrokenLinkVisual(val ax:Float,val ay:Float,val bx:Float,val by:Float)
data class RefreshLinkVisual(val oldAx:Float,val oldAy:Float,val oldBx:Float,val oldBy:Float,val newAx:Float,val newAy:Float,val newBx:Float,val newBy:Float)
data class ReactionArea(val anchorId:Long,val x:Float,val y:Float,val vulnerability:Float,val active:Boolean=true)
data class OpenMetrics(val inside:Int=0,val links:Int=0,val clusters:Int=0,val largestPattern:Int=0,val patternChange:Float=0f,val entered:Int=0,val exited:Int=0,val localReplacements:Int=0,val refreshedPercent:Float=0f,val averageRefreshShift:Float=0f,val patternCenterX:Float=0f,val patternCenterY:Float=0f,val patternCenterShift:Float=0f,val patternWidth:Float=0f,val patternHeight:Float=0f,val centerDriftFromReference:Float=0f,val patternRadiusOfGyration:Float=0f,val patternShapeChangePercent:Float=0f,val systemCenterX:Float=0f,val systemCenterY:Float=0f,val systemDisplacementFromPlaceCenter:Float=0f,val systemCenterMovementPerStep:Float=0f,val internalRearrangementPerStep:Float=0f,val wholeSystemShapeChangePercent:Float=0f,val energyAdded:Float=0f,val energyLost:Float=0f,val storedEnergy:Float=0f,val seconds:Float=0f,val averageRefreshShiftX:Float=0f,val averageRefreshShiftY:Float=0f,val occupiedCellsRetainedPercent:Float=0f,val occupiedRegionRenewalPercent:Float=0f,val occupiedCellsAdded:Int=0,val occupiedCellsVacated:Int=0,val occupiedRegionShift:Float=0f,val patternSimilarityPercent:Float=0f,val initialPatternSimilarityPercent:Float=0f,val initialSimilarityAverage:Float=0f,val initialSimilarityMinimum:Float=0f,val initialSimilarityMaximum:Float=0f,val initialSimilarityLast10sAverage:Float=0f,val initialSimilarityLast10sMinimum:Float=0f,val initialSimilarityLast10sMaximum:Float=0f,val fixedPlaceSimilarityPercent:Float=0f,val brokenLinksThisStep:Int=0,val newLinksThisStep:Int=0,val refreshedLinkBreaksThisStep:Int=0,val totalBrokenLinks:Long=0L,val totalNewLinks:Long=0L,val boundaryZoneParticles:Int=0,val boundaryReplacementsThisStep:Int=0,val boundaryExitReplacementsThisStep:Int=0,val ageReplacementsThisStep:Int=0,val particlesWithLinks:Int=0,val linkedParticlePercent:Float=0f,val oldLinkRetentionPercent:Float=0f,val activeSpringPotential:Float=0f,val brokenSpringPotentialThisStep:Float=0f,val formedSpringPotentialThisStep:Float=0f,val kineticEnergy:Float=0f,val mechanicalEnergy:Float=0f,val eligibleLinkCandidatesThisStep:Int=0,val linksBrokenByParticleRefreshThisStep:Int=0,val linksBrokenByDistanceThisStep:Int=0,val averageBrokenLinkDistanceThisStep:Float=0f,val maxBrokenLinkDistanceThisStep:Float=0f,val refreshEnabled:Boolean=true,val refreshAccumulatorValue:Float=0f,val refreshCursorIndex:Int=0,val totalLocalRefreshes:Long=0L,val totalAllReplacements:Long=0L,val wholeSystemWidth:Float=0f,val wholeSystemHeight:Float=0f,val wholeSystemAspectRatio:Float=0f,val largestPatternAspectRatio:Float=0f,val incomingTransitCount:Int=0,val outgoingTransitCount:Int=0,val entryExitDifferenceThisStep:Int=0,val cumulativeEntries:Long=0L,val cumulativeExits:Long=0L,val exchangeEvents:Long=0L,val systemRotationDegreesPerStep:Float=0f,val largestGroupPercent:Float=0f,val particlesOutsideLargestGroup:Int=0,val isolatedParticles:Int=0,val groupSizeSummary:String="",val avgRetainedLinkLengthChange:Float=0f,val avgRetainedLinkAngleChangeDegrees:Float=0f,val linksWithGeometryChange:Int=0,val retainedConnectionCount:Int=0,val topologyRenewalPercent:Float=0f,val patternWidthChangeThisStep:Float=0f,val patternHeightChangeThisStep:Float=0f,val patternSizeChangePercentThisStep:Float=0f,val refreshOccurredThisStep:Boolean=false,val electrostaticPotential:Float=0f,val patternInternalRearrangementPerStep:Float=0f)
data class OpenHistoryPoint(val seconds:Float,val allCenterDistance:Float,val largestGroupSize:Int,val patternRadius:Float,val patternCenterX:Float,val patternCenterY:Float,val patternWidth:Float,val patternHeight:Float,val membershipChange:Float,val shapeChangePercent:Float,val patternSimilarityPercent:Float=0f,val initialPatternSimilarityPercent:Float=0f,val fixedPlaceSimilarityPercent:Float=0f,val patternInternalRearrangementPerStep:Float=0f)
data class OpenSnapshot(val particles:List<OpenParticle>,val links:List<OpenLink>,val metrics:OpenMetrics,val sourcesOn:Boolean,val history:List<OpenHistoryPoint>,val largestGroupIds:Set<Long>,val newLinksThisStep:List<OpenLink> = emptyList(),val brokenLinksVisualThisStep:List<BrokenLinkVisual> = emptyList(),val outgoingParticlesThisStep:List<OpenParticle> = emptyList(),val incomingParticlesThisStep:List<OpenParticle> = emptyList(),val boundaryReservoirParticles:List<OpenParticle> = emptyList(),val reactionAreas:List<ReactionArea> = emptyList(),val refreshLinkVisualsThisStep:List<RefreshLinkVisual> = emptyList())

/** Exploratory open-system toy model. The observation window imposes no target pattern. */
class NaturalOpenSystemEngine(seed:Int=2026,private val capacity:Int=800) {
 private var diagnosticStageNanos=System.nanoTime(); @Volatile var diagnosticStage:String="READY"
  set(value){val now=System.nanoTime();val elapsedMs=(now-diagnosticStageNanos)/1_000_000.0;field=if(field=="READY")value else "$value | previous stage ${"%.2f".format(elapsedMs)} ms";diagnosticStageNanos=now}
 private val random=Random(seed); private val particles=mutableListOf<OpenParticle>(); private val links=mutableListOf<OpenLink>()
 private var nextId=1L; private var refreshAccumulator=0f; private var lastExchangeEntered=0; private var lastExchangeExited=0; private var lastExchangeTime=0f; private var cumulativeEntries=0L; private var cumulativeExits=0L; private var exchangeEvents=0L; private var driftX=0f; private var driftY=0f; private var referenceCenterX=0f; private var referenceCenterY=0f; private var sourcesOn=true; private var refreshEnabled=true; private var refreshSpeedMultiplier=1f; private var seconds=0f; private var storedEnergy=45f; private var metrics=OpenMetrics(); private val history=mutableListOf<OpenHistoryPoint>(); private var nextHistoryAt=0f; private var totalBrokenLinks=0L; private var totalNewLinks=0L; private var totalLocalRefreshes=0L; private var totalAllReplacements=0L; private var lastNewLinks=emptyList<OpenLink>(); private var lastBrokenLinkVisuals=emptyList<BrokenLinkVisual>(); private var lastRefreshLinkVisuals=emptyList<RefreshLinkVisual>(); private var lastOutgoingParticles=emptyList<OpenParticle>(); private var lastIncomingParticles=emptyList<OpenParticle>(); private val boundaryReservoir=mutableListOf<OpenParticle>(); private var initialPatternCells:Set<Int> = emptySet(); private var initialFixedPlaceCells:Set<Int> = emptySet(); private var reactionAreas=emptyList<ReactionArea>()
 init { initializePopulation(); initializeReactionAreas(); initialPatternCells=normalizedPatternCells(particles); initialFixedPlaceCells=occupiedCells(particles); referenceCenterX=0f; referenceCenterY=0f; initializeMetricsFromPopulation() }
 private fun initializeMetricsFromPopulation(){
  val ids=particles.map{it.id}
  val groups=components(ids,links)
  val initialLargest=largest(ids,links)
  val initialGroup=particles.filter{it.id in initialLargest}
  val initialCenter=centroid(particles)
  val groupCenter=centroid(initialGroup)
  val linkedIds=links.flatMap{listOf(it.a,it.b)}.toSet()
  val minX=particles.minOfOrNull{it.x}?:0f
  val maxX=particles.maxOfOrNull{it.x}?:0f
  val minY=particles.minOfOrNull{it.y}?:0f
  val maxY=particles.maxOfOrNull{it.y}?:0f
  metrics=OpenMetrics(inside=particles.size,links=links.size,clusters=groups.size,largestPattern=initialLargest.size,patternWidth=if(initialGroup.isEmpty())0f else initialGroup.maxOf{it.x}-initialGroup.minOf{it.x},patternHeight=if(initialGroup.isEmpty())0f else initialGroup.maxOf{it.y}-initialGroup.minOf{it.y},patternCenterX=groupCenter?.first?:0f,patternCenterY=groupCenter?.second?:0f,systemCenterX=initialCenter?.first?:0f,systemCenterY=initialCenter?.second?:0f,systemDisplacementFromPlaceCenter=if(initialCenter==null)0f else kotlin.math.sqrt(initialCenter.first*initialCenter.first+initialCenter.second*initialCenter.second),storedEnergy=storedEnergy,seconds=0f,patternSimilarityPercent=100f,initialPatternSimilarityPercent=100f,particlesWithLinks=linkedIds.size,linkedParticlePercent=if(particles.isEmpty())0f else linkedIds.size*100f/particles.size,largestGroupPercent=if(particles.isEmpty())0f else initialLargest.size*100f/particles.size,particlesOutsideLargestGroup=(particles.size-initialLargest.size).coerceAtLeast(0),isolatedParticles=(particles.size-linkedIds.size).coerceAtLeast(0),groupSizeSummary=groups.sortedByDescending{it.size}.take(12).joinToString(" / "){it.size.toString()},wholeSystemWidth=maxX-minX,wholeSystemHeight=maxY-minY,wholeSystemAspectRatio=if(maxY-minY>0.000001f)(maxX-minX)/(maxY-minY) else 0f)
 }
 fun setSources(on:Boolean){sourcesOn=on}
 fun setRefreshEnabled(on:Boolean){refreshEnabled=on}
 fun setRefreshSpeed(multiplier:Float){refreshSpeedMultiplier=multiplier.coerceIn(.25f,3.75f)}
 fun reset(){particles.clear();links.clear();history.clear();nextHistoryAt=0f;nextId=1L;refreshAccumulator=0f;lastExchangeEntered=0;lastExchangeExited=0;lastExchangeTime=0f;cumulativeEntries=0L;cumulativeExits=0L;exchangeEvents=0L;refreshSpeedMultiplier=1f;driftX=0f;driftY=0f;seconds=0f;storedEnergy=45f;sourcesOn=true;refreshEnabled=true;totalBrokenLinks=0L;totalNewLinks=0L;totalLocalRefreshes=0L;totalAllReplacements=0L;lastNewLinks=emptyList();lastBrokenLinkVisuals=emptyList();lastRefreshLinkVisuals=emptyList();lastOutgoingParticles=emptyList();lastIncomingParticles=emptyList();boundaryReservoir.clear();reactionAreas=emptyList();initializePopulation();initializeReactionAreas();initialPatternCells=normalizedPatternCells(particles);initialFixedPlaceCells=occupiedCells(particles);referenceCenterX=0f;referenceCenterY=0f;initializeMetricsFromPopulation() }
 fun snapshot()=OpenSnapshot(particles.toList(),links.toList(),metrics,sourcesOn,history.toList(),largest(particles.map{it.id},links),lastNewLinks,lastBrokenLinkVisuals,lastOutgoingParticles,lastIncomingParticles,boundaryReservoir.toList(),reactionAreas,lastRefreshLinkVisuals)
 fun advance(rawDt:Float) {
  diagnosticStage="ADVANCE: START"
  val dt=rawDt.coerceIn(0f,.016f); if(dt<=0f)return; seconds+=dt; val oldById=particles.associateBy{it.id}
  // Speed control scales the time of the complete coupled simulation transaction.
  // Keep the refresh impulse coefficient fixed so it is not multiplied twice.
  val refreshRate=if(refreshEnabled)10f else 0f; val oldParticles=particles.toList();
  // Keep entry traces visible long enough to follow their path into the live pattern.
  lastIncomingParticles=lastIncomingParticles.mapNotNull{trace->
   val target=particles.firstOrNull{it.id==trace.id}?:return@mapNotNull null
   val age=trace.age+dt
   if(age>=.42f)null else {
    val dx=target.x-trace.x;val dy=target.y-trace.y;val distance=kotlin.math.sqrt(dx*dx+dy*dy)
    if(distance<=.002f)trace.copy(x=target.x,y=target.y,age=age)
    else {val travel=(.72f*dt).coerceAtMost(distance);trace.copy(x=trace.x+dx/distance*travel,y=trace.y+dy/distance*travel,age=age)}
   }
  }; val oldOccupiedCells=occupiedCells(oldParticles); val oldOccupiedRegionCenter=occupiedCellCenter(oldOccupiedCells); val oldSystemCenter=centroid(particles); val oldLargest=largest(particles.map{it.id},links); val oldPatternCells=normalizedPatternCells(oldParticles); val oldCenter=centroid(particles.filter{it.id in oldLargest});val oldLargestParticles=oldParticles.filter{it.id in oldLargest};val oldPatternWidth=if(oldLargestParticles.isEmpty())0f else oldLargestParticles.maxOf{it.x}-oldLargestParticles.minOf{it.x};val oldPatternHeight=if(oldLargestParticles.isEmpty())0f else oldLargestParticles.maxOf{it.y}-oldLargestParticles.minOf{it.y}; val energyIn=if(sourcesOn)2.4f*dt else 0f; storedEnergy+=energyIn
  diagnosticStage="ADVANCE: FORCE SETUP COMPLETE"
  val replacementIds=mutableMapOf<Long,Long>(); val moved=mutableListOf<OpenParticle>(); var entered=0; var exited=0; var replaced=0; var refreshed=0; var boundaryReplacements=0; var boundaryExitReplacements=0; var ageReplacements=0; var refreshShiftTotal=0f; var refreshShiftXTotal=0f; var refreshShiftYTotal=0f
  // Existing links also exert a local spring-like restoring force. Each link keeps
  // the distance at which it formed; this is not a global anchor or W-shape lock.
  val linkForces=mutableMapOf<Long,Pair<Float,Float>>()
  val particleById=particles.associateBy{it.id}
  for(link in links){
   val a=particleById[link.a]?:continue;val b=particleById[link.b]?:continue
   val dx=b.x-a.x;val dy=b.y-a.y;val d2=dx*dx+dy*dy
   if(d2>1e-8f){
    val d=kotlin.math.sqrt(d2);val ux=dx/d;val uy=dy/d
    val stretch=d-link.restLength
    // Local bond elasticity plus damping of relative motion along this bond.
    // This preserves neither the W shape nor a global position; bonds may rotate,
    // reorganize, and break when their extension exceeds the rupture threshold.
    val relativeSpeed=(b.vx-a.vx)*ux+(b.vy-a.vy)*uy
    val strength=(stretch*28.0f+relativeSpeed*.32f).coerceIn(-.12f,.12f)
    val fx=ux*strength;val fy=uy*strength
    val af=linkForces[a.id]?: (0f to 0f);val bf=linkForces[b.id]?: (0f to 0f)
    linkForces[a.id]=(af.first+fx to af.second+fy)
    linkForces[b.id]=(bf.first-fx to bf.second-fy)
   }
  }
  // Non-bonded particles use excluded-volume repulsion only. Cohesion is
  // represented by the flexible local links above; applying a second attractive
  // force to already bonded particles (and across nearby W arms) caused the
  // initial chain to bunch into compact clumps. No global shape or position lock.
  val bondedKeys=links.map{key(it.a,it.b)}.toHashSet()
  // Spatial buckets restrict short-range force checks to nearby particles.
  val cellSize=.30f
  fun cellOf(x:Float,y:Float)=kotlin.math.floor(x/cellSize).toInt() to kotlin.math.floor(y/cellSize).toInt()
  val spatialBuckets=mutableMapOf<Pair<Int,Int>,MutableList<OpenParticle>>()
  for(p in particles)spatialBuckets.getOrPut(cellOf(p.x,p.y)){mutableListOf()}+=p
  fun nearby(p:OpenParticle):Sequence<OpenParticle>{
   val (cx,cy)=cellOf(p.x,p.y)
   return sequence{for(ix in cx-1..cx+1)for(iy in cy-1..cy+1)for(q in spatialBuckets[ix to iy].orEmpty())yield(q)}
  }
  diagnosticStage="ADVANCE: LOCAL FORCE CALCULATION START"
  val localForces=particles.associate{p->
   var fx=0f;var fy=0f
   for(q in nearby(p)){if(q.id==p.id||key(p.id,q.id) in bondedKeys)continue
    val dx=q.x-p.x;val dy=q.y-p.y;val d2=dx*dx+dy*dy
    val contactDistance=.0065f
    if(d2>1e-10f&&d2<contactDistance*contactDistance){
     val d=kotlin.math.sqrt(d2)
     val strength=((contactDistance-d)*.65f).coerceIn(0f,.012f)
     fx-=(dx/d)*strength;fy-=(dy/d)*strength
    }
   }
   p.id to (fx to fy)
  }
  diagnosticStage="ADVANCE: LOCAL FORCE CALCULATION COMPLETE"
  // Independent electrostatic-like interaction with the same finite cutoff.
  diagnosticStage="ADVANCE: ELECTRIC FORCE CALCULATION START"
  val electricForces=particles.associate{p->
   var fx=0f;var fy=0f
   for(q in nearby(p)){if(q.id==p.id)continue
    val dx=q.x-p.x;val dy=q.y-p.y;val d2=dx*dx+dy*dy
    if(d2>1e-8f&&d2<.30f*.30f){
     val d=kotlin.math.sqrt(d2)
     val magnitude=(-.000012f*p.charge*q.charge/(d2+.0004f)).coerceIn(-.008f,.008f)
     fx+=(dx/d)*magnitude;fy+=(dy/d)*magnitude
    }
   }
   p.id to (fx to fy)
  }
  diagnosticStage="ADVANCE: ELECTRIC FORCE CALCULATION COMPLETE"
  // No imposed collective translation or rotation during refresh.
  // Observe any shared motion or rotation that emerges from local forces,
  // particle motion, link changes and the paired Exit+Entry exchange.
  particles.forEachIndexed{particleIndex,p->
   val drive=(storedEnergy/90f).coerceIn(0f,1.2f); val localThermalEnergy=(p.energy+storedEnergy/particles.size.coerceAtLeast(1)).coerceIn(0f,2f); val thermalAmplitude=(.0015f+kotlin.math.sqrt(localThermalEnergy)*.0035f).coerceAtMost(.0065f)
   val force=localForces[p.id]?: (0f to 0f);val bondForce=linkForces[p.id]?: (0f to 0f);val electric=electricForces[p.id]?: (0f to 0f)
   val thermalStep=kotlin.math.sqrt(dt)
   val vx=(p.vx+(force.first+bondForce.first+electric.first)*dt+(random.nextFloat()-.5f)*thermalAmplitude*thermalStep).coerceIn(-.55f,.55f)
   val vy=(p.vy+(force.second+bondForce.second+electric.second)*dt+(random.nextFloat()-.5f)*thermalAmplitude*thermalStep).coerceIn(-.18f,.18f)
   // Independent thermal-like fluctuation: each particle receives a small
   // stochastic impulse scaled by its local energy and the shared energy pool.
   // This is an exploratory Brownian-style term, not a calibrated temperature
   // or molecular collision model. It is not coupled to W geometry or refresh site.
   // No imposed collective vibration or translation is applied.
   val nx=p.x+(vx+driftX)*dt
   val ny=p.y+(vy+driftY)*dt
   // Keep the particle's position governed only by its own velocity
   // and local interaction forces. Collective motion/rotation is measured,
   // never injected as a predetermined refresh response.
   // Record the actual displacement produced by this integration step.
   // Previously these values were hard-coded to zero, which made the
   // refresh-displacement metrics report no movement even when particles moved.
   val refreshX=nx-p.x
   val refreshY=ny-p.y
   val refreshedX=nx
   val refreshedY=ny
   // Keep particles inside the observation domain during ordinary motion.
   // A particle is counted as an exit only at the shared Exchange boundary,
   // where one outgoing particle and one incoming particle are committed
   // together. This prevents unmatched boundary losses between cycles.
   moved+=p.copy(x=refreshedX,y=refreshedY,vx=vx*(if(storedEnergy>.02f).985f else .98f),vy=vy*(if(storedEnergy>.02f).985f else .98f),energy=(p.energy+drive*.012f*dt).coerceAtMost(1.5f),age=p.age+dt)
   refreshShiftTotal+=kotlin.math.sqrt(refreshX*refreshX+refreshY*refreshY);refreshShiftXTotal+=refreshX;refreshShiftYTotal+=refreshY
  }
  // Five simultaneous local refresh exchanges per shared system refresh event:
  // one active particle exits and one new particle enters in each of the five W layers.
  // The incoming particle occupies the outgoing particle's local site and inherits
  // its local links, so identity renews without deleting the local structure.
  if(refreshEnabled&&sourcesOn&&storedEnergy>.05f){
   refreshAccumulator+=refreshRate*dt
   while(refreshAccumulator>=1f){
    refreshAccumulator-=1f
    if(moved.isNotEmpty()){
     // Build one adjacency index for this transaction. The former implementation
     // scanned every link for every particle and then scanned all particles again
     // for each neighbour, creating millions of comparisons per refresh cycle.
     // This indexed pass keeps the same local vulnerability score in O(N + E).
     val movedById=moved.associateBy{it.id}
     val incidentById=mutableMapOf<Long,MutableList<OpenLink>>()
     for(link in links){
      incidentById.getOrPut(link.a){mutableListOf()}.add(link)
      incidentById.getOrPut(link.b){mutableListOf()}.add(link)
     }
     val candidates=moved.map{p->
      val incident=incidentById[p.id].orEmpty()
      var strain=0f
      for(link in incident){
       val otherId=if(link.a==p.id)link.b else link.a
       val q=movedById[otherId]?:continue
       val dx=q.x-p.x;val dy=q.y-p.y
       strain+=kotlin.math.abs(kotlin.math.sqrt(dx*dx+dy*dy)-link.restLength)
      }
      p to (incident.size*.10f-strain)
     }
     // Select from the most vulnerable local sites, but do not lock Exit to
     // one location. Small stochastic variation lets different weak/strained
     // regions participate as the actual local state evolves.
     val ranked=candidates.sortedBy{it.second}
     val vulnerableCount=maxOf(1,(ranked.size*.30f).toInt())
     val vulnerable=ranked.take(vulnerableCount)
     // Keep all 25 material-following reaction areas (5 in each of 5 W layers).
     // Each shared system refresh selects one live anchor from every layer,
     // so all five layers exchange simultaneously in the same transaction.
     val selectedAreas=reactionAreas.mapNotNull{area->
      val anchor=moved.firstOrNull{it.id==area.anchorId} ?: return@mapNotNull null
      area.copy(x=anchor.x,y=anchor.y,active=true)
     }
     reactionAreas=selectedAreas
     // Reaction areas are initialized in five consecutive groups of five.
     // Pick exactly one participating site per W layer in this shared cycle.
     val departingList=selectedAreas.chunked(5).take(5).mapNotNull{layerAreas->
      layerAreas.mapNotNull{area->movedById[area.anchorId]}.shuffled(random).firstOrNull()
     }.distinctBy{it.id}
     if(departingList.isNotEmpty())exchangeEvents++
     for(departing in departingList){
      // Exit direction follows the constituent's own motion. If it is nearly
      // stationary, use the local imbalance of its neighbours as the direction.
      val neighbours=incidentById[departing.id].orEmpty().mapNotNull{link->movedById[if(link.a==departing.id)link.b else link.a]}
      var outX=departing.vx
      var outY=departing.vy
      if(kotlin.math.abs(outX)+kotlin.math.abs(outY)<.0001f){
       outX=departing.x-(neighbours.map{it.x}.average().takeIf{it.isFinite()}?.toFloat()?:departing.x)
       outY=departing.y-(neighbours.map{it.y}.average().takeIf{it.isFinite()}?.toFloat()?:departing.y)
      }
      val outLength=kotlin.math.sqrt(outX*outX+outY*outY).coerceAtLeast(.0001f)
      outX/=outLength;outY/=outLength
      // Commit a local identity exchange at the selected Reaction Area.
      // The incoming particle occupies the departing particle's reaction site;
      // this preserves locality without imposing a global W-shape or motion.
      moved.removeAll{it.id==departing.id}
      val outgoing=departing.copy(x=departing.x+outX*.10f,y=departing.y+outY*.10f,
       vx=outX*.32f,vy=outY*.32f,age=0f)
      lastOutgoingParticles=lastOutgoingParticles+outgoing
      exited++

      // Local recovery: entry is initiated at the same reaction site, while
      // its identity and subsequent links are new. The site may change on the
      // next event because the vulnerable-site selection is recalculated.
      // Entry is an open-system momentum exchange, not a perfectly
      // motion-matched identity swap. Give the incoming particle a small,
      // bounded environment-relative velocity difference. The resulting
      // spring response is local and may propagate only through real links.
      val exchangeVx=(random.nextFloat()-.5f)*.12f
      val exchangeVy=(random.nextFloat()-.5f)*.12f
      val incoming=particle(departing.x,departing.y,.4f).copy(
       vx=(departing.vx+exchangeVx).coerceIn(-.55f,.55f),
       vy=(departing.vy+exchangeVy).coerceIn(-.18f,.18f),age=0f
      )
      // The entry perturbs only the departing particle's surviving neighbours.
      // Their response is distributed locally; no global vibration/translation
      // is imposed and distant links receive no direct impulse.
      val localNeighbours=neighbours.distinctBy{it.id}
      if(localNeighbours.isNotEmpty()){
       val recoilX=-exchangeVx/localNeighbours.size
       val recoilY=-exchangeVy/localNeighbours.size
       for(neighbour in localNeighbours){
        val index=moved.indexOfFirst{it.id==neighbour.id}
        if(index>=0){
         val current=moved[index]
         moved[index]=current.copy(
          vx=(current.vx+recoilX).coerceIn(-.55f,.55f),
          vy=(current.vy+recoilY).coerceIn(-.18f,.18f)
         )
        }
       }
      }
      replacementIds[departing.id]=incoming.id
      moved+=incoming
      lastIncomingParticles=lastIncomingParticles+incoming.copy(
       x=departing.x+outX*.12f,y=departing.y+outY*.12f,
       vx=-outX*.72f,vy=-outY*.72f,age=0f
      )
      entered++
      replaced++
      boundaryReplacements++
      boundaryExitReplacements++
      lastExchangeExited++
      lastExchangeEntered++
      lastExchangeTime=seconds
      cumulativeExits++
      cumulativeEntries++
     }
    }
   }
  }
  diagnosticStage="ADVANCE: REFRESH TRANSACTION COMPLETE"
  // Transit markers are visual history only; entry/exit counts above describe
  // events in this transaction and are not inferred from the marker lists.
  lastRefreshLinkVisuals=emptyList()
  lastIncomingParticles=lastIncomingParticles.filter{p->moved.any{it.id==p.id}}
  lastOutgoingParticles=lastOutgoingParticles.map{p->p.copy(x=p.x+p.vx*dt,y=p.y+p.vy*dt,age=p.age+dt)}
   .filter{it.age<.45f}
  lastIncomingParticles=lastIncomingParticles.filter{it.age<.42f}
  particles.clear();particles.addAll(moved)
  // Keep each independently tracked Reaction Area attached to its local
  // constituent as the system moves. If that anchor is refreshed, transfer
  // the area's identity to the incoming constituent at the same local site.
  // Areas whose anchor genuinely disappears become inactive; they are not
  // pulled toward a replacement elsewhere in the pattern.
  val liveAreaParticles=particles.associateBy{it.id}
  reactionAreas=reactionAreas.mapNotNull{area->
   val mappedAnchor=replacementIds[area.anchorId]?:area.anchorId
   val localAnchor=liveAreaParticles[mappedAnchor]?:return@mapNotNull null
   area.copy(anchorId=localAnchor.id,x=localAnchor.x,y=localAnchor.y,active=true)
  }.distinctBy{it.anchorId}
  // Refresh से बदले गए कण पुराने संबंध को विरासत में नहीं लेते।
  // पुराने ID मौजूद हों और दूरी सीमा में हो, तभी पुराना संबंध जारी रहता है।
  val next=mutableListOf<OpenLink>()
  for(link in links){
   // Transfer each outgoing endpoint to its simultaneous incoming identity.
   val mappedA=replacementIds[link.a]?:link.a
   val mappedB=replacementIds[link.b]?:link.b
   val a=liveAreaParticles[mappedA];val b=liveAreaParticles[mappedB]
   if(a!=null&&b!=null){val dx=a.x-b.x;val dy=a.y-b.y;if(dx*dx+dy*dy<maxOf(link.restLength*4f,.045f).let{it*it})next+=OpenLink(mappedA,mappedB,link.restLength)}
  }
  val retainedOldKeys=next.map{key(it.a,it.b)}.toSet()
  // Record the actual old-to-new edge handoff whenever a refreshed particle
  // inherits a surviving neighbour relation. These are visual measurements,
  // not extra forces or fabricated links.
  lastRefreshLinkVisuals=links.mapNotNull{oldLink->
   if(oldLink.a !in replacementIds&&oldLink.b !in replacementIds)return@mapNotNull null
   val mappedA=replacementIds[oldLink.a]?:oldLink.a
   val mappedB=replacementIds[oldLink.b]?:oldLink.b
   if(key(mappedA,mappedB) !in retainedOldKeys)return@mapNotNull null
   val oa=oldById[oldLink.a]?:return@mapNotNull null
   val ob=oldById[oldLink.b]?:return@mapNotNull null
   val na=liveAreaParticles[mappedA]?:return@mapNotNull null
   val nb=liveAreaParticles[mappedB]?:return@mapNotNull null
   RefreshLinkVisual(oa.x,oa.y,ob.x,ob.y,na.x,na.y,nb.x,nb.y)
  }

  diagnosticStage="ADVANCE: LINK REBUILD COMPLETE"
  val oldParticleById=oldParticles.associateBy{it.id}
  lastBrokenLinkVisuals=links.filter{key(it.a,it.b) !in retainedOldKeys}.mapNotNull{link->
   val a=oldParticleById[link.a];val b=oldParticleById[link.b]
   if(a==null||b==null)null else BrokenLinkVisual(a.x,a.y,b.x,b.y)
  }
  diagnosticStage="ADVANCE: LINK METRICS COMPLETE"
  val brokenThisStep=(links.size-retainedOldKeys.size).coerceAtLeast(0)
  // Classify every lost old link by its actual cause after the particle set is committed.
  // A missing endpoint means the particle was removed by the paired refresh;
  // if both endpoints remain, loss of the old link is due to separation/distance.
  val brokenByParticleRefresh=links.count{link->
   link.a !in liveAreaParticles||link.b !in liveAreaParticles
  }
  val brokenByDistance=links.count{link->
   link.a in liveAreaParticles&&link.b in liveAreaParticles&&key(link.a,link.b) !in retainedOldKeys
  }
  val brokenDistances=links.filter{link->key(link.a,link.b) !in retainedOldKeys}.mapNotNull{link->val a=liveAreaParticles[link.a];val b=liveAreaParticles[link.b];if(a==null||b==null)null else kotlin.math.sqrt((a.x-b.x)*(a.x-b.x)+(a.y-b.y)*(a.y-b.y))}
  val averageBrokenDistance=if(brokenDistances.isEmpty())0f else brokenDistances.average().toFloat()
  val maxBrokenDistance=brokenDistances.maxOrNull()?:0f
  val refreshedBreaks=brokenByParticleRefresh
  val oldLinkRetentionPercent=if(links.isEmpty())100f else retainedOldKeys.size*100f/links.size
  // Compare the geometry of each old connection with its mapped surviving connection.
  // This separates bond sliding/stretching from link deletion and link creation.
  var retainedLengthDelta=0.0;var retainedAngleDelta=0.0;var retainedGeometryCount=0;var geometryChangedCount=0
  for(oldLink in links){
   val mappedA=replacementIds[oldLink.a]?:oldLink.a;val mappedB=replacementIds[oldLink.b]?:oldLink.b
   if(key(mappedA,mappedB) !in retainedOldKeys)continue
   val beforeA=oldParticleById[oldLink.a]?:continue;val beforeB=oldParticleById[oldLink.b]?:continue
   val afterA=liveAreaParticles[mappedA]?:continue;val afterB=liveAreaParticles[mappedB]?:continue
   val oldDx=beforeB.x-beforeA.x;val oldDy=beforeB.y-beforeA.y;val newDx=afterB.x-afterA.x;val newDy=afterB.y-afterA.y
   val oldLength=kotlin.math.sqrt(oldDx*oldDx+oldDy*oldDy);val newLength=kotlin.math.sqrt(newDx*newDx+newDy*newDy)
   val lengthDelta=kotlin.math.abs(newLength-oldLength)
   var angleDelta=kotlin.math.abs(Math.toDegrees((kotlin.math.atan2(newDy,newDx)-kotlin.math.atan2(oldDy,oldDx)).toDouble()).toFloat())
   if(angleDelta>180f)angleDelta=360f-angleDelta
   retainedLengthDelta+=lengthDelta.toDouble();retainedAngleDelta+=angleDelta.toDouble();retainedGeometryCount++
   if(lengthDelta>.0015f||angleDelta>3f)geometryChangedCount++
  }
  val avgRetainedLengthChange=if(retainedGeometryCount==0)0f else (retainedLengthDelta/retainedGeometryCount).toFloat()
  val avgRetainedAngleChange=if(retainedGeometryCount==0)0f else (retainedAngleDelta/retainedGeometryCount).toFloat()

  diagnosticStage="ADVANCE: GEOMETRY METRICS COMPLETE"
  // Electrostatic-like pair potential for the independent charge interaction.
  // This is a normalized toy-model ledger term, not calibrated Coulomb energy.
  var electrostaticPotential=0f
  // Match the finite interaction range used by electricForces; evaluate each
  // nearby pair once instead of scanning every possible particle pair.
  for(a in particles)for(b in nearby(a)){
   if(b.id<=a.id)continue
   val dx=b.x-a.x;val dy=b.y-a.y;val d2=dx*dx+dy*dy
   if(d2<.30f*.30f){
    val d=kotlin.math.sqrt(d2+.0004f)
    electrostaticPotential+=(-.000012f*a.charge*b.charge/d)
   }
  }
  // Exploratory spring-potential bookkeeping (not chemical bond energy).
  // A stretched spring stores 1/2*k*(r-r0)^2; deleting it removes that
  // stored potential from the active-link ledger. New links start at r0.
  val springK=14.0f
  var brokenSpringPotential=0f
  for(link in links){
   if(key(link.a,link.b) !in retainedOldKeys){
    val a=oldParticleById[link.a];val b=oldParticleById[link.b]
    if(a!=null&&b!=null){
     val dx=b.x-a.x;val dy=b.y-a.y
     val stretch=kotlin.math.sqrt(dx*dx+dy*dy)-link.restLength
     brokenSpringPotential+=.5f*springK*stretch*stretch
    }
   }
  }
  var formedSpringPotential=0f
  val linked=retainedOldKeys.toMutableSet()
  val previousLinkKeys=links.map{key(it.a,it.b)}.toHashSet()
  val formedNow=mutableListOf<OpenLink>()
  var newThisStep=0
  var eligibleCandidatesThisStep=0
  // Immediate neighbour renewal: every broken relation is handled in this
  // same simulation transaction, not queued for a later refresh cycle.
  // A surviving endpoint first seeks its nearest currently-unlinked neighbour.
  // For a stretched/broken bond where both endpoints survive, both endpoints
  // may seek a new local neighbour. This is a topology update, not a chemical
  // bond model; distance and degree limits are experimental assumptions.
  val degree=mutableMapOf<Long,Int>()
  next.forEach { link ->
   degree[link.a]=(degree[link.a]?:0)+1
   degree[link.b]=(degree[link.b]?:0)+1
  }
  val liveById=particles.associateBy{it.id}
  val brokenRelations=links.filter{key(it.a,it.b) !in retainedOldKeys}
  val repairEndpoints=(brokenRelations.flatMap{listOf(it.a,it.b)}+lastIncomingParticles.map{it.id}).distinct()
   .filter{it in liveById}.sorted()
  // Build all locally valid repair options so iteration order does not
  // make an endpoint lose its only chance when its nearest candidate is taken.
  val availableCandidates=mutableListOf<Pair<Long,OpenLink>>()
  // Build a local spatial index for link repair. Only particles within the
  // 0.085 interaction radius can form a replacement link; scanning all 800
  // particles for every broken endpoint made this stage O(E*N) on each frame.
  // Adjacent buckets cover the complete search radius without changing the
  // distance threshold or the set of physically eligible candidates.
  val repairCellSize=.085f
  fun repairCell(x:Float,y:Float)=kotlin.math.floor(x/repairCellSize).toInt() to kotlin.math.floor(y/repairCellSize).toInt()
  val repairBuckets=mutableMapOf<Pair<Int,Int>,MutableList<OpenParticle>>()
  for(particle in particles)repairBuckets.getOrPut(repairCell(particle.x,particle.y)){mutableListOf()}+=particle
  fun repairNearby(origin:OpenParticle):Sequence<OpenParticle>{
   val (cx,cy)=repairCell(origin.x,origin.y)
   return sequence{for(ix in cx-1..cx+1)for(iy in cy-1..cy+1)yieldAll(repairBuckets[ix to iy].orEmpty())}
  }
  diagnosticStage="ADVANCE: LINK REPAIR SCAN START | endpoints: ${repairEndpoints.size} | buckets: ${repairBuckets.size}"
  var processedRepairEndpoints=0
  var inspectedRepairParticles=0
  for(endpointId in repairEndpoints){
   val origin=liveById[endpointId]
   if(origin!=null){
    val (cx,cy)=repairCell(origin.x,origin.y)
    for(ix in cx-1..cx+1)for(iy in cy-1..cy+1){
     val bucket=repairBuckets[ix to iy]?:continue
     for(candidate in bucket){
      inspectedRepairParticles++
      if(candidate.id==endpointId)continue
      val candidateKey=key(endpointId,candidate.id)
      if(candidateKey in linked||candidateKey in previousLinkKeys)continue
      val dx=candidate.x-origin.x;val dy=candidate.y-origin.y
      val distanceSquared=dx*dx+dy*dy
      if(distanceSquared<=.085f*.085f)availableCandidates+=endpointId to OpenLink(endpointId,candidate.id,kotlin.math.sqrt(distanceSquared))
     }
    }
   }
   processedRepairEndpoints++
   diagnosticStage="ADVANCE: LINK REPAIR SCAN $processedRepairEndpoints/${repairEndpoints.size} | inspected: $inspectedRepairParticles | candidates: ${availableCandidates.size}"
  }
  diagnosticStage="ADVANCE: LINK REPAIR CANDIDATES READY | count: ${availableCandidates.size}"
  eligibleCandidatesThisStep=availableCandidates.size
  // Prefer shorter local links globally; update degrees after each accepted
  // link. No target shape or forced network is introduced.
  val maxLocalConnections=10
  val orderedRepairOptions=availableCandidates.sortedBy{it.second.restLength}
  for((endpointId,freshLink) in orderedRepairOptions){
   val linkKey=key(freshLink.a,freshLink.b)
   if(linkKey in linked)continue
   if((degree[endpointId]?:0)>=maxLocalConnections||(degree[freshLink.b]?:0)>=maxLocalConnections)continue
   next+=freshLink
   formedNow+=freshLink
   linked+=linkKey
   degree[freshLink.a]=(degree[freshLink.a]?:0)+1
   degree[freshLink.b]=(degree[freshLink.b]?:0)+1
   newThisStep++
  }
  diagnosticStage="ADVANCE: LINK REPAIR COMPLETE"
  // Connectivity is observed, never artificially repaired or locked.
  val liveComponents=components(particles.map{it.id},next)
  val topologyUnion=links.size+newThisStep
  val topologyRenewal=if(topologyUnion==0)0f else (brokenThisStep+newThisStep)*100f/topologyUnion
  totalBrokenLinks+=brokenThisStep;totalNewLinks+=newThisStep;lastNewLinks=formedNow
  links.clear();links.addAll(next);val loss=minOf(storedEnergy,energyIn*.45f+particles.size*dt*.0012f);storedEnergy=(storedEnergy-loss).coerceAtLeast(0f)
  val newSystemCenter=centroid(particles);val systemMovement=if(oldSystemCenter==null||newSystemCenter==null)0f else kotlin.math.sqrt((newSystemCenter.first-oldSystemCenter.first)*(newSystemCenter.first-oldSystemCenter.first)+(newSystemCenter.second-oldSystemCenter.second)*(newSystemCenter.second-oldSystemCenter.second));val systemDisplacement=if(newSystemCenter==null)0f else kotlin.math.sqrt(newSystemCenter.first*newSystemCenter.first+newSystemCenter.second*newSystemCenter.second);val newById=particles.associateBy{it.id};val sharedSystemIds=oldById.keys.intersect(newById.keys);var internalShiftTotal=0.0;var internalShiftCount=0;if(oldSystemCenter!=null&&newSystemCenter!=null){for(id in sharedSystemIds){val before=oldById.getValue(id);val after=newById.getValue(id);val beforeX=before.x-oldSystemCenter.first;val beforeY=before.y-oldSystemCenter.second;val afterX=after.x-newSystemCenter.first;val afterY=after.y-newSystemCenter.second;val dx=afterX-beforeX;val dy=afterY-beforeY;internalShiftTotal+=kotlin.math.sqrt(dx*dx+dy*dy).toDouble();internalShiftCount++}};val internalRearrangement=if(internalShiftCount==0)0f else (internalShiftTotal/internalShiftCount).toFloat();var rotationCross=0.0;var rotationDot=0.0;if(oldSystemCenter!=null&&newSystemCenter!=null){for(id in sharedSystemIds){val before=oldById.getValue(id);val after=newById.getValue(id);val bx=before.x-oldSystemCenter.first;val by=before.y-oldSystemCenter.second;val ax=after.x-newSystemCenter.first;val ay=after.y-newSystemCenter.second;rotationCross+=bx.toDouble()*ay.toDouble()-by.toDouble()*ax.toDouble();rotationDot+=bx.toDouble()*ax.toDouble()+by.toDouble()*ay.toDouble()}};val systemRotationDegrees=if(sharedSystemIds.size<3)0f else Math.toDegrees(kotlin.math.atan2(rotationCross,rotationDot)).toFloat();var wholePairDelta=0.0;var wholePairBase=0.0;var wholePairCount=0;val sharedIds=sharedSystemIds.toList();val wholeSample=sharedIds.filterIndexed{index,_->index%8==0};for(i in wholeSample.indices)for(j in i+1 until wholeSample.size){val beforeA=oldById.getValue(wholeSample[i]);val beforeB=oldById.getValue(wholeSample[j]);val afterA=newById.getValue(wholeSample[i]);val afterB=newById.getValue(wholeSample[j]);val beforeDistance=kotlin.math.sqrt((beforeA.x-beforeB.x)*(beforeA.x-beforeB.x)+(beforeA.y-beforeB.y)*(beforeA.y-beforeB.y));val afterDistance=kotlin.math.sqrt((afterA.x-afterB.x)*(afterA.x-afterB.x)+(afterA.y-afterB.y)*(afterA.y-afterB.y));wholePairDelta+=kotlin.math.abs(afterDistance-beforeDistance).toDouble();wholePairBase+=beforeDistance.toDouble();wholePairCount++};val wholeSystemShapeChange=if(wholePairCount==0||wholePairBase<1e-8)0f else (wholePairDelta/wholePairBase*100.0).toFloat();val newLargest=largest(particles.map{it.id},links);val newPattern=particles.filter{it.id in newLargest};val newCenter=centroid(newPattern);val centerShift=if(oldCenter==null||newCenter==null)0f else kotlin.math.sqrt((newCenter.first-oldCenter.first)*(newCenter.first-oldCenter.first)+(newCenter.second-oldCenter.second)*(newCenter.second-oldCenter.second));val sharedPatternIds=(oldLargest intersect newLargest).filter{it in oldById&&it in newById};var patternInternalShiftTotal=0.0;for(id in sharedPatternIds){val before=oldById.getValue(id);val after=newById.getValue(id);val beforeX=before.x-(oldCenter?.first?:0f);val beforeY=before.y-(oldCenter?.second?:0f);val afterX=after.x-(newCenter?.first?:0f);val afterY=after.y-(newCenter?.second?:0f);val dx=afterX-beforeX;val dy=afterY-beforeY;patternInternalShiftTotal+=kotlin.math.sqrt(dx*dx+dy*dy).toDouble()};val patternInternalRearrangement=if(sharedPatternIds.isEmpty())0f else (patternInternalShiftTotal/sharedPatternIds.size).toFloat();val patternWidth=if(newPattern.isEmpty())0f else newPattern.maxOf{it.x}-newPattern.minOf{it.x};val patternHeight=if(newPattern.isEmpty())0f else newPattern.maxOf{it.y}-newPattern.minOf{it.y};val centerDrift=if(newCenter==null)0f else kotlin.math.sqrt((newCenter.first-referenceCenterX)*(newCenter.first-referenceCenterX)+(newCenter.second-referenceCenterY)*(newCenter.second-referenceCenterY));val patternRadius=if(newCenter==null||newPattern.isEmpty())0f else kotlin.math.sqrt(newPattern.map{val dx=it.x-newCenter.first;val dy=it.y-newCenter.second;(dx*dx+dy*dy).toDouble()}.average()).toFloat();val union=oldLargest union newLargest;val changed=(oldLargest-newLargest).size+(newLargest-oldLargest).size;val shared=(oldLargest intersect newLargest).filter{it in oldById&&it in newById};var pairDelta=0.0;var pairBase=0.0;var pairCount=0;val patternSample=shared.filterIndexed{index,_->index%8==0};for(i in patternSample.indices)for(j in i+1 until patternSample.size){val a0=oldById.getValue(patternSample[i]);val b0=oldById.getValue(patternSample[j]);val a1=newById.getValue(patternSample[i]);val b1=newById.getValue(patternSample[j]);val d0=kotlin.math.sqrt((a0.x-b0.x)*(a0.x-b0.x)+(a0.y-b0.y)*(a0.y-b0.y));val d1=kotlin.math.sqrt((a1.x-b1.x)*(a1.x-b1.x)+(a1.y-b1.y)*(a1.y-b1.y));pairDelta+=kotlin.math.abs(d1-d0);pairBase+=d0;pairCount++};val shapeChange=if(pairCount==0||pairBase<1e-8)0f else (pairDelta/pairBase*100.0).toFloat();val groups=components(particles.map{it.id},links)
  val newOccupiedCells=occupiedCells(particles);val occupiedUnion=oldOccupiedCells union newOccupiedCells;val occupiedIntersection=oldOccupiedCells intersect newOccupiedCells;val occupiedCellsAdded=(newOccupiedCells-oldOccupiedCells).size;val occupiedCellsVacated=(oldOccupiedCells-newOccupiedCells).size;val occupiedCellsRetainedPercent=if(occupiedUnion.isEmpty())0f else occupiedIntersection.size*100f/occupiedUnion.size;val occupiedRegionRenewalPercent=if(occupiedUnion.isEmpty())0f else (occupiedCellsAdded+occupiedCellsVacated)*100f/occupiedUnion.size;val newOccupiedRegionCenter=occupiedCellCenter(newOccupiedCells);val occupiedRegionShift=if(oldOccupiedRegionCenter==null||newOccupiedRegionCenter==null)0f else kotlin.math.sqrt((newOccupiedRegionCenter.first-oldOccupiedRegionCenter.first)*(newOccupiedRegionCenter.first-oldOccupiedRegionCenter.first)+(newOccupiedRegionCenter.second-oldOccupiedRegionCenter.second)*(newOccupiedRegionCenter.second-oldOccupiedRegionCenter.second))
  val newPatternCells=normalizedPatternCells(particles);val patternCellUnion=oldPatternCells union newPatternCells;val patternSimilarityPercent=if(patternCellUnion.isEmpty())0f else (oldPatternCells intersect newPatternCells).size*100f/patternCellUnion.size;val initialPatternUnion=initialPatternCells union newPatternCells;val initialPatternSimilarityPercent=if(initialPatternUnion.isEmpty())0f else (initialPatternCells intersect newPatternCells).size*100f/initialPatternUnion.size;val fixedPlaceUnion=initialFixedPlaceCells union newOccupiedCells;val fixedPlaceSimilarityPercent=if(fixedPlaceUnion.isEmpty())0f else (initialFixedPlaceCells intersect newOccupiedCells).size*100f/fixedPlaceUnion.size
  val sortedGroupSizes=groups.map{it.size}.sortedDescending();val largestGroupSize=sortedGroupSizes.firstOrNull()?:0;val liveLinkedIds=links.asSequence().flatMap{sequenceOf(it.a,it.b)}.toSet();val isolatedParticleCount=particles.count{it.id !in liveLinkedIds};metrics=OpenMetrics(particles.size,links.size,groups.size,largestGroupSize,if(union.isEmpty())0f else changed*100f/union.size,lastExchangeEntered,lastExchangeExited,replaced,if(particles.isEmpty())0f else refreshed*100f/particles.size,if(refreshed==0)0f else refreshShiftTotal/refreshed,newCenter?.first?:0f,newCenter?.second?:0f,centerShift,patternWidth,patternHeight,centerDrift,patternRadius,shapeChange,newSystemCenter?.first?:0f,newSystemCenter?.second?:0f,systemDisplacement,systemMovement,internalRearrangement,wholeSystemShapeChange,energyIn,loss,storedEnergy,seconds,if(refreshed==0)0f else refreshShiftXTotal/refreshed,if(refreshed==0)0f else refreshShiftYTotal/refreshed,occupiedCellsRetainedPercent,occupiedRegionRenewalPercent,occupiedCellsAdded,occupiedCellsVacated,occupiedRegionShift,patternSimilarityPercent,initialPatternSimilarityPercent).copy(fixedPlaceSimilarityPercent=fixedPlaceSimilarityPercent,brokenLinksThisStep=brokenThisStep,newLinksThisStep=newThisStep,refreshedLinkBreaksThisStep=refreshedBreaks,totalBrokenLinks=totalBrokenLinks,totalNewLinks=totalNewLinks,boundaryZoneParticles=particles.count{ kotlin.math.abs(it.x)>=.85f || kotlin.math.abs(it.y)>=.85f },boundaryReplacementsThisStep=boundaryReplacements,boundaryExitReplacementsThisStep=boundaryExitReplacements,ageReplacementsThisStep=ageReplacements,particlesWithLinks=liveLinkedIds.size,linkedParticlePercent=if(particles.isEmpty())0f else liveLinkedIds.size*100f/particles.size,oldLinkRetentionPercent=oldLinkRetentionPercent,activeSpringPotential=links.sumOf{link->val a=liveById[link.a];val b=liveById[link.b];if(a==null||b==null)0.0 else {val dx=b.x-a.x;val dy=b.y-a.y;val stretch=kotlin.math.sqrt(dx*dx+dy*dy)-link.restLength;(.5*springK*stretch*stretch).toDouble()}}.toFloat(),brokenSpringPotentialThisStep=brokenSpringPotential,formedSpringPotentialThisStep=formedSpringPotential,eligibleLinkCandidatesThisStep=eligibleCandidatesThisStep,linksBrokenByParticleRefreshThisStep=brokenByParticleRefresh,linksBrokenByDistanceThisStep=brokenByDistance,averageBrokenLinkDistanceThisStep=averageBrokenDistance,maxBrokenLinkDistanceThisStep=maxBrokenDistance,refreshEnabled=refreshEnabled,refreshAccumulatorValue=refreshAccumulator,refreshCursorIndex=0,totalLocalRefreshes=totalLocalRefreshes,totalAllReplacements=totalAllReplacements,wholeSystemWidth=if(particles.isEmpty())0f else particles.maxOf{it.x}-particles.minOf{it.x},wholeSystemHeight=if(particles.isEmpty())0f else particles.maxOf{it.y}-particles.minOf{it.y},wholeSystemAspectRatio=(if(particles.isEmpty())0f else particles.maxOf{it.x}-particles.minOf{it.x})/((if(particles.isEmpty())0f else particles.maxOf{it.y}-particles.minOf{it.y}).coerceAtLeast(0.000001f)),largestPatternAspectRatio=patternWidth/patternHeight.coerceAtLeast(0.000001f),kineticEnergy=particles.sumOf{p->(.5*(p.vx*p.vx+p.vy*p.vy)).toDouble()}.toFloat(),mechanicalEnergy=particles.sumOf{p->(.5*(p.vx*p.vx+p.vy*p.vy)).toDouble()}.toFloat()+electrostaticPotential+links.sumOf{link->val a=liveById[link.a];val b=liveById[link.b];if(a==null||b==null)0.0 else {val dx=b.x-a.x;val dy=b.y-a.y;val stretch=kotlin.math.sqrt(dx*dx+dy*dy)-link.restLength;(.5*springK*stretch*stretch).toDouble()}}.toFloat(),initialSimilarityAverage=(history.map{it.initialPatternSimilarityPercent}+initialPatternSimilarityPercent).average().toFloat(),initialSimilarityMinimum=(history.map{it.initialPatternSimilarityPercent}+initialPatternSimilarityPercent).minOrNull()?:initialPatternSimilarityPercent,initialSimilarityMaximum=(history.map{it.initialPatternSimilarityPercent}+initialPatternSimilarityPercent).maxOrNull()?:initialPatternSimilarityPercent,initialSimilarityLast10sAverage=(history.filter{seconds-it.seconds<=10f}.map{it.initialPatternSimilarityPercent}+initialPatternSimilarityPercent).average().toFloat(),initialSimilarityLast10sMinimum=(history.filter{seconds-it.seconds<=10f}.map{it.initialPatternSimilarityPercent}+initialPatternSimilarityPercent).minOrNull()?:initialPatternSimilarityPercent,initialSimilarityLast10sMaximum=(history.filter{seconds-it.seconds<=10f}.map{it.initialPatternSimilarityPercent}+initialPatternSimilarityPercent).maxOrNull()?:initialPatternSimilarityPercent,incomingTransitCount=lastIncomingParticles.size,outgoingTransitCount=lastOutgoingParticles.size,entryExitDifferenceThisStep=lastExchangeEntered-lastExchangeExited,cumulativeEntries=cumulativeEntries,cumulativeExits=cumulativeExits,exchangeEvents=exchangeEvents,systemRotationDegreesPerStep=systemRotationDegrees,largestGroupPercent=if(particles.isEmpty())0f else largestGroupSize*100f/particles.size,particlesOutsideLargestGroup=(particles.size-largestGroupSize).coerceAtLeast(0),isolatedParticles=isolatedParticleCount,groupSizeSummary=sortedGroupSizes.take(8).joinToString(" / "),avgRetainedLinkLengthChange=avgRetainedLengthChange,avgRetainedLinkAngleChangeDegrees=avgRetainedAngleChange,linksWithGeometryChange=geometryChangedCount,retainedConnectionCount=retainedGeometryCount,topologyRenewalPercent=topologyRenewal,patternWidthChangeThisStep=patternWidth-oldPatternWidth,patternHeightChangeThisStep=patternHeight-oldPatternHeight,patternSizeChangePercentThisStep=if(oldPatternWidth*oldPatternHeight<=1e-8f)0f else ((patternWidth*patternHeight-oldPatternWidth*oldPatternHeight)/(oldPatternWidth*oldPatternHeight))*100f,refreshOccurredThisStep=lastExchangeEntered>0||lastExchangeExited>0,electrostaticPotential=electrostaticPotential,patternInternalRearrangementPerStep=patternInternalRearrangement)
  diagnosticStage="ADVANCE: METRICS COMPLETE"
  if(seconds>=nextHistoryAt){history+=OpenHistoryPoint(seconds,systemDisplacement,newLargest.size,patternRadius,newCenter?.first?:0f,newCenter?.second?:0f,patternWidth,patternHeight,if(union.isEmpty())0f else changed*100f/union.size,shapeChange,patternSimilarityPercent,initialPatternSimilarityPercent,fixedPlaceSimilarityPercent,patternInternalRearrangement);if(history.size>300)history.removeAt(0);nextHistoryAt=seconds+1f}
 }
 fun step(rawDt:Float):OpenSnapshot { advance(rawDt); return snapshot() }
 private fun initializeReactionAreas(){
  // Five material-following reaction sites are initialized independently
  // inside each of the five W layers: 25 sites in total.
  val vertices=listOf(-0.70f to 0.34f,-0.35f to -0.34f,0.00f to 0.34f,0.35f to -0.34f,0.70f to 0.34f)
  val used=mutableSetOf<Long>()
  reactionAreas=(0 until 5).flatMap{layer->
   val layerParticles=particles.subList(layer*160,(layer+1)*160)
   vertices.mapNotNull{vertex->
    val anchor=layerParticles.asSequence().filter{it.id !in used}.minByOrNull{p->
     val dx=p.x-vertex.first;val dy=p.y-(vertex.second+(layer-4.5f)*.055f);dx*dx+dy*dy
    }?:return@mapNotNull null
    used+=anchor.id
    ReactionArea(anchor.id,anchor.x,anchor.y,0f,true)
   }
  }
 }
 private fun initializePopulation(){
  // Five distinct W layers, each containing 160 particles along its own
  // sequential W backbone. Layer offsets make the five strands visible as
  // a distributed stack while allowing all bonds to move and rupture.
  val vertices=listOf(-0.70f to 0.34f,-0.35f to -0.34f,0.00f to 0.34f,0.35f to -0.34f,0.70f to 0.34f)
  val segmentLengths=vertices.zipWithNext{a,b->val dx=b.first-a.first;val dy=b.second-a.second;kotlin.math.sqrt(dx*dx+dy*dy)}
  val totalLength=segmentLengths.sum()
  val layerIds=Array(5){LongArray(160)}
  for(layer in 0 until 5){
   val yOffset=(layer-4.5f)*.055f
   for(i in 0 until 160){
    val distance=totalLength*i/159f
    var remaining=distance;var segment=0
    while(segment<segmentLengths.lastIndex&&remaining>segmentLengths[segment]){remaining-=segmentLengths[segment];segment++}
    val a=vertices[segment];val b=vertices[segment+1]
    val t=(remaining/segmentLengths[segment].coerceAtLeast(.000001f)).coerceIn(0f,1f)
    val p=particle(a.first+(b.first-a.first)*t,a.second+(b.second-a.second)*t+yOffset,random.nextFloat()*.8f).copy(vx=0f,vy=0f)
    particles+=p;layerIds[layer][i]=p.id
   }
  }
  val added=mutableSetOf<Long>()
  fun addInitialLink(a:OpenParticle,b:OpenParticle){
   if(a.id==b.id)return
   val k=key(a.id,b.id);if(!added.add(k))return
   val dx=b.x-a.x;val dy=b.y-a.y
   links+=OpenLink(a.id,b.id,kotlin.math.sqrt(dx*dx+dy*dy))
  }
  // Each W layer begins as a simple sequential chain: 1-2-...-80.
  for(layer in 0 until 5)for(i in 0 until 159){
   val a=particles.first{it.id==layerIds[layer][i]}
   val b=particles.first{it.id==layerIds[layer][i+1]}
   addInitialLink(a,b)
  }
  // Corresponding particle indices are connected across all ten layers.
  // These are ordinary breakable links, not a visual overlay or shape lock.
  for(i in 0 until 160)for(layer in 0 until 4){
   val a=particles.first{it.id==layerIds[layer][i]}
   val b=particles.first{it.id==layerIds[layer+1][i]}
   addInitialLink(a,b)
  }
 }
 private fun normalizedPatternCells(group:List<OpenParticle>):Set<Int>{if(group.isEmpty())return emptySet();val cx=(group.sumOf{it.x.toDouble()}/group.size).toFloat();val cy=(group.sumOf{it.y.toDouble()}/group.size).toFloat();val maxRadius=group.maxOf{p->kotlin.math.max(kotlin.math.abs(p.x-cx),kotlin.math.abs(p.y-cy))}.coerceAtLeast(.001f);val cells=mutableSetOf<Int>();group.forEach{p->val nx=((p.x-cx)/maxRadius).coerceIn(-1f,1f);val ny=((p.y-cy)/maxRadius).coerceIn(-1f,1f);val gx=(((nx+1f)*10f).toInt()).coerceIn(0,19);val gy=(((ny+1f)*10f).toInt()).coerceIn(0,19);cells+=gy*20+gx};return cells}
 private fun occupiedCells(group:List<OpenParticle>):Set<Int>{val cells=mutableSetOf<Int>();group.forEach{p->val gx=(((p.x+1f)*10f).toInt()).coerceIn(0,19);val gy=(((p.y+1f)*10f).toInt()).coerceIn(0,19);cells+=gy*20+gx};return cells}
 private fun occupiedCellCenter(cells:Set<Int>):Pair<Float,Float>?=if(cells.isEmpty())null else ((cells.sumOf{((it%20)+.5).toDouble()}/cells.size/10.0)-1.0).toFloat() to ((cells.sumOf{((it/20)+.5).toDouble()}/cells.size/10.0)-1.0).toFloat()
 private fun centroid(group:List<OpenParticle>):Pair<Float,Float>?=if(group.isEmpty())null else (group.sumOf{it.x.toDouble()}/group.size).toFloat() to (group.sumOf{it.y.toDouble()}/group.size).toFloat()
 private fun particle(x:Float,y:Float,e:Float)=OpenParticle(nextId++,x,y,(random.nextFloat()-.5f)*.04f,(random.nextFloat()-.5f)*.04f,e,0f,if(nextId%2L==0L).35f else -.35f)
 private fun key(a:Long,b:Long):Long{val lo=minOf(a,b);val hi=maxOf(a,b);return(lo shl 32)or(hi and 0xffffffffL)}
 private fun components(ids:List<Long>,edges:List<OpenLink>):List<Set<Long>>{val adj=ids.associateWith{mutableSetOf<Long>()}.toMutableMap();edges.forEach{if(it.a in adj&&it.b in adj){adj.getValue(it.a).add(it.b);adj.getValue(it.b).add(it.a)}};val seen=mutableSetOf<Long>();val result=mutableListOf<Set<Long>>();ids.forEach{start->if(seen.add(start)){val stack=ArrayDeque<Long>();val group=mutableSetOf<Long>();stack.add(start);while(stack.isNotEmpty()){val id=stack.removeLast();group.add(id);adj[id].orEmpty().forEach{if(seen.add(it))stack.add(it)}};result+=group}};return result}
 private fun largest(ids:List<Long>,edges:List<OpenLink>)=components(ids,edges).maxByOrNull{it.size}?:emptySet()
}