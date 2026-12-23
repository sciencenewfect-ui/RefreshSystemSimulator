package com.refreshsystem.simulator

import kotlin.random.Random

data class OpenParticle(val id:Long,val x:Float,val y:Float,val vx:Float,val vy:Float,val energy:Float,val age:Float)
data class OpenLink(val a:Long,val b:Long,val restLength:Float=.028f)
data class BrokenLinkVisual(val ax:Float,val ay:Float,val bx:Float,val by:Float)
data class OpenMetrics(val inside:Int=0,val links:Int=0,val clusters:Int=0,val largestPattern:Int=0,val patternChange:Float=0f,val entered:Int=0,val exited:Int=0,val localReplacements:Int=0,val refreshedPercent:Float=0f,val averageRefreshShift:Float=0f,val patternCenterX:Float=0f,val patternCenterY:Float=0f,val patternCenterShift:Float=0f,val patternWidth:Float=0f,val patternHeight:Float=0f,val centerDriftFromReference:Float=0f,val patternRadiusOfGyration:Float=0f,val patternShapeChangePercent:Float=0f,val systemCenterX:Float=0f,val systemCenterY:Float=0f,val systemDisplacementFromPlaceCenter:Float=0f,val systemCenterMovementPerStep:Float=0f,val internalRearrangementPerStep:Float=0f,val wholeSystemShapeChangePercent:Float=0f,val energyAdded:Float=0f,val energyLost:Float=0f,val storedEnergy:Float=0f,val seconds:Float=0f,val averageRefreshShiftX:Float=0f,val averageRefreshShiftY:Float=0f,val occupiedCellsRetainedPercent:Float=0f,val occupiedRegionRenewalPercent:Float=0f,val occupiedCellsAdded:Int=0,val occupiedCellsVacated:Int=0,val occupiedRegionShift:Float=0f,val patternSimilarityPercent:Float=0f,val initialPatternSimilarityPercent:Float=0f,val initialSimilarityAverage:Float=0f,val initialSimilarityMinimum:Float=0f,val initialSimilarityMaximum:Float=0f,val initialSimilarityLast10sAverage:Float=0f,val initialSimilarityLast10sMinimum:Float=0f,val initialSimilarityLast10sMaximum:Float=0f,val fixedPlaceSimilarityPercent:Float=0f,val brokenLinksThisStep:Int=0,val newLinksThisStep:Int=0,val refreshedLinkBreaksThisStep:Int=0,val totalBrokenLinks:Long=0L,val totalNewLinks:Long=0L,val boundaryZoneParticles:Int=0,val boundaryReplacementsThisStep:Int=0,val boundaryExitReplacementsThisStep:Int=0,val ageReplacementsThisStep:Int=0,val particlesWithLinks:Int=0,val linkedParticlePercent:Float=0f,val oldLinkRetentionPercent:Float=0f,val activeSpringPotential:Float=0f,val brokenSpringPotentialThisStep:Float=0f,val formedSpringPotentialThisStep:Float=0f,val kineticEnergy:Float=0f,val mechanicalEnergy:Float=0f,val eligibleLinkCandidatesThisStep:Int=0,val linksBrokenByParticleRefreshThisStep:Int=0,val linksBrokenByDistanceThisStep:Int=0,val averageBrokenLinkDistanceThisStep:Float=0f,val maxBrokenLinkDistanceThisStep:Float=0f,val refreshEnabled:Boolean=true,val refreshAccumulatorValue:Float=0f,val refreshCursorIndex:Int=0,val totalLocalRefreshes:Long=0L,val totalAllReplacements:Long=0L,val wholeSystemWidth:Float=0f,val wholeSystemHeight:Float=0f,val wholeSystemAspectRatio:Float=0f,val largestPatternAspectRatio:Float=0f)
data class OpenHistoryPoint(val seconds:Float,val allCenterDistance:Float,val largestGroupSize:Int,val patternRadius:Float,val patternCenterX:Float,val patternCenterY:Float,val patternWidth:Float,val patternHeight:Float,val membershipChange:Float,val shapeChangePercent:Float,val patternSimilarityPercent:Float=0f,val initialPatternSimilarityPercent:Float=0f,val fixedPlaceSimilarityPercent:Float=0f)
data class OpenSnapshot(val particles:List<OpenParticle>,val links:List<OpenLink>,val metrics:OpenMetrics,val sourcesOn:Boolean,val history:List<OpenHistoryPoint>,val largestGroupIds:Set<Long>,val newLinksThisStep:List<OpenLink> = emptyList(),val brokenLinksVisualThisStep:List<BrokenLinkVisual> = emptyList(),val outgoingParticlesThisStep:List<OpenParticle> = emptyList(),val incomingParticlesThisStep:List<OpenParticle> = emptyList())

/** Exploratory open-system toy model. The observation window imposes no target pattern. */
class NaturalOpenSystemEngine(seed:Int=2026,private val capacity:Int=80) {
 private val random=Random(seed); private val particles=mutableListOf<OpenParticle>(); private val links=mutableListOf<OpenLink>()
 private var nextId=1L; private var refreshAccumulator=0f; private var exchangeAccumulator=0f; private var refreshCursor=0; private var driftX=0f; private var driftY=0f; private var referenceCenterX=0f; private var referenceCenterY=0f; private var sourcesOn=true; private var refreshEnabled=true; private var seconds=0f; private var storedEnergy=45f; private var metrics=OpenMetrics(); private val history=mutableListOf<OpenHistoryPoint>(); private var nextHistoryAt=0f; private var totalBrokenLinks=0L; private var totalNewLinks=0L; private var totalLocalRefreshes=0L; private var totalAllReplacements=0L; private var lastNewLinks=emptyList<OpenLink>(); private var lastBrokenLinkVisuals=emptyList<BrokenLinkVisual>(); private var lastOutgoingParticles=emptyList<OpenParticle>(); private var lastIncomingParticles=emptyList<OpenParticle>(); private var initialPatternCells:Set<Int> = emptySet(); private var initialFixedPlaceCells:Set<Int> = emptySet()
 init { initializePopulation(); initialPatternCells=normalizedPatternCells(particles); initialFixedPlaceCells=occupiedCells(particles); referenceCenterX=0f; referenceCenterY=0f }
 fun setSources(on:Boolean){sourcesOn=on}
 fun setRefreshEnabled(on:Boolean){refreshEnabled=on}
 fun reset(){particles.clear();links.clear();history.clear();nextHistoryAt=0f;nextId=1L;refreshAccumulator=0f;exchangeAccumulator=0f;refreshCursor=0;driftX=0f;driftY=0f;seconds=0f;storedEnergy=45f;sourcesOn=true;refreshEnabled=true;totalBrokenLinks=0L;totalNewLinks=0L;totalLocalRefreshes=0L;totalAllReplacements=0L;lastNewLinks=emptyList();lastBrokenLinkVisuals=emptyList();lastOutgoingParticles=emptyList();lastIncomingParticles=emptyList();initializePopulation();initialPatternCells=normalizedPatternCells(particles);initialFixedPlaceCells=occupiedCells(particles);referenceCenterX=0f;referenceCenterY=0f;val ids=particles.map{it.id};val groups=components(ids,links);val initialLargest=largest(ids,links);val initialGroup=particles.filter{it.id in initialLargest};val initialCenter=centroid(particles);val groupCenter=centroid(initialGroup);metrics=OpenMetrics(inside=particles.size,links=links.size,clusters=groups.size,largestPattern=initialLargest.size,patternWidth=if(initialGroup.isEmpty())0f else initialGroup.maxOf{it.x}-initialGroup.minOf{it.x},patternHeight=if(initialGroup.isEmpty())0f else initialGroup.maxOf{it.y}-initialGroup.minOf{it.y},patternCenterX=groupCenter?.first?:0f,patternCenterY=groupCenter?.second?:0f,systemCenterX=initialCenter?.first?:0f,systemCenterY=initialCenter?.second?:0f,systemDisplacementFromPlaceCenter=if(initialCenter==null)0f else kotlin.math.sqrt(initialCenter.first*initialCenter.first+initialCenter.second*initialCenter.second),storedEnergy=storedEnergy,seconds=0f,patternSimilarityPercent=100f,initialPatternSimilarityPercent=100f)}
 fun snapshot()=OpenSnapshot(particles.toList(),links.toList(),metrics,sourcesOn,history.toList(),largest(particles.map{it.id},links),lastNewLinks,lastBrokenLinkVisuals,lastOutgoingParticles,lastIncomingParticles)
 fun step(rawDt:Float):OpenSnapshot {
  val dt=rawDt.coerceIn(0f,.06f); if(dt<=0f)return snapshot(); seconds+=dt
  refreshAccumulator+=(if(refreshEnabled)3.2f*dt else 0f); val globalRefresh=refreshEnabled&&refreshAccumulator>=1f; if(globalRefresh)refreshAccumulator-=1f; val oldParticles=particles.toList(); val oldOccupiedCells=occupiedCells(oldParticles); val oldOccupiedRegionCenter=occupiedCellCenter(oldOccupiedCells); val oldSystemCenter=centroid(particles); val oldLargest=largest(particles.map{it.id},links); val oldPatternCells=normalizedPatternCells(oldParticles); val oldCenter=centroid(particles.filter{it.id in oldLargest}); val energyIn=if(sourcesOn)2.4f*dt else 0f; storedEnergy+=energyIn
  val oldLinks=links.associateBy{key(it.a,it.b)}; val replacementIds=mutableMapOf<Long,Long>(); val moved=mutableListOf<OpenParticle>(); var exited=0; var replaced=0; var refreshed=if(globalRefresh)particles.size else 0; var boundaryReplacements=0; var boundaryExitReplacements=0; var ageReplacements=0; var refreshShiftTotal=0f; var refreshShiftXTotal=0f; var refreshShiftYTotal=0f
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
    val strength=(stretch*14.0f+relativeSpeed*.24f).coerceIn(-.09f,.09f)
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
  val localForces=particles.associate{p->
   var fx=0f;var fy=0f
   for(q in particles){if(q.id==p.id||key(p.id,q.id) in bondedKeys)continue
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
  particles.forEachIndexed{particleIndex,p->
   val drive=(storedEnergy/90f).coerceIn(0f,1.2f); val jitter=if(storedEnergy>.05f).006f else .003f
   val force=localForces[p.id]?: (0f to 0f);val bondForce=linkForces[p.id]?: (0f to 0f)
   val vx=(p.vx+(force.first+bondForce.first)*dt+(random.nextFloat()-.5f)*jitter*dt).coerceIn(-.18f,.18f)
   val vy=(p.vy+(force.second+bondForce.second)*dt+(random.nextFloat()-.5f)*jitter*dt).coerceIn(-.18f,.18f)
   // Continuous micro-vibration: every particle oscillates on every engine
   // step; phase differs by particle, so the network is not translated as one rigid body.
   val mixedIdPhase=((p.id*1103515245L+12345L) and 0x7fffffffL).toFloat()/2147483647f*6.2831855f
   val vibrationPhase=seconds*2f*3.14159265f*18f+mixedIdPhase
   val vibrationX=.0035f*kotlin.math.sin(vibrationPhase)
   val vibrationY=.0035f*kotlin.math.sin(vibrationPhase*1.31f+mixedIdPhase*2.17f)
   val nx=p.x+(vx+driftX)*dt+vibrationX
   val ny=p.y+(vy+driftY)*dt+vibrationY
   val refreshAngle=if(globalRefresh)random.nextFloat()*6.2831855f else 0f
   val refreshDistance=if(globalRefresh).0015f+random.nextFloat()*.0015f else 0f
   val refreshX=kotlin.math.cos(refreshAngle)*refreshDistance
   val refreshY=kotlin.math.sin(refreshAngle)*refreshDistance
   val refreshedX=(nx+refreshX).coerceIn(-.98f,.98f)
   val refreshedY=(ny+refreshY).coerceIn(-.98f,.98f)
   val shouldRenew=globalRefresh&&random.nextFloat()<.025f
   if(shouldRenew&&moved.size<capacity){ val dxr=refreshedX-p.x; val dyr=refreshedY-p.y; refreshShiftTotal+=kotlin.math.sqrt(dxr*dxr+dyr*dyr); refreshShiftXTotal+=dxr; refreshShiftYTotal+=dyr; val fresh=particle(refreshedX,refreshedY,(p.energy*.35f).coerceAtLeast(.15f)).copy(vx=vx,vy=vy,age=0f); replacementIds[p.id]=fresh.id; moved+=fresh; replaced++ }
   else if(kotlin.math.abs(nx)>1.02f||kotlin.math.abs(ny)>1.02f||(refreshEnabled&&p.age>42f)){
    exited++
    if(sourcesOn&&refreshEnabled&&moved.size<capacity){
     val crossedX=kotlin.math.abs(nx)>1.02f
     val crossedY=kotlin.math.abs(ny)>1.02f
     if(crossedX||crossedY){
      // A real transit: outgoing matter leaves; replacement starts outside the
      // opposite boundary and is admitted only after crossing inward.
      val outX=if(kotlin.math.abs(nx)>1.02f) if(nx>0f)1f else -1f else 0f
      val outY=if(outX==0f) if(ny>0f)1f else -1f else 0f
      lastOutgoingParticles=lastOutgoingParticles+(p.copy(x=nx.coerceIn(-1.25f,1.25f),y=ny.coerceIn(-1.25f,1.25f),vx=outX*.72f,vy=outY*.72f,age=0f))
      if(sourcesOn&&refreshEnabled){
       val entryX=if(outX!=0f)-outX*1.16f else nx.coerceIn(-.92f,.92f)
       val entryY=if(outY!=0f)-outY*1.16f else ny.coerceIn(-.92f,.92f)
       val incoming=particle(entryX,entryY,.4f).copy(vx=outX*.72f,vy=outY*.72f,age=0f)
       lastIncomingParticles=lastIncomingParticles+incoming
       boundaryReplacements++;boundaryExitReplacements++
      }
     }else{
      // Age renewal stays local; it is not counted as matter crossing the boundary.
      val angle=random.nextFloat()*6.2831855f
      val distance=.003f+random.nextFloat()*.003f
      val fresh=particle((p.x+kotlin.math.cos(angle)*distance).coerceIn(-.98f,.98f),
       (p.y+kotlin.math.sin(angle)*distance).coerceIn(-.98f,.98f),.4f)
      moved+=fresh;replaced++;boundaryReplacements++;ageReplacements++
     }
    }
   }
   else moved+=p.copy(x=refreshedX,y=refreshedY,vx=vx*(if(storedEnergy>.02f).82f else .80f),vy=vy*(if(storedEnergy>.02f).82f else .80f),energy=(p.energy+drive*.012f*dt).coerceAtMost(1.5f),age=p.age+dt)
   if(globalRefresh){refreshShiftTotal+=kotlin.math.sqrt(refreshX*refreshX+refreshY*refreshY);refreshShiftXTotal+=refreshX;refreshShiftYTotal+=refreshY}
  }
  // Controlled continuous matter exchange: periodically release one real
  // existing particle toward the nearest boundary and launch a new particle
  // from the opposite outside margin. Admission happens only after crossing in.
  if(sourcesOn&&refreshEnabled){
   exchangeAccumulator+=dt
   while(exchangeAccumulator>=.55f&&moved.isNotEmpty()){
    exchangeAccumulator-=.55f
    val index=moved.indices.maxByOrNull{idx->maxOf(kotlin.math.abs(moved[idx].x),kotlin.math.abs(moved[idx].y))}?:0
    val leaving=moved.removeAt(index)
    val useX=kotlin.math.abs(leaving.x)>=kotlin.math.abs(leaving.y)
    val direction=if(useX)if(leaving.x>=0f)1f else -1f else if(leaving.y>=0f)1f else -1f
    val speed=.72f
    val outgoing=if(useX)leaving.copy(vx=direction*speed,vy=0f,age=0f) else leaving.copy(vx=0f,vy=direction*speed,age=0f)
    lastOutgoingParticles=lastOutgoingParticles+outgoing
    val incoming=if(useX)particle(-direction*1.16f,leaving.y.coerceIn(-.92f,.92f),.4f).copy(vx=direction*speed,vy=0f,age=0f)
      else particle(leaving.x.coerceIn(-.92f,.92f),-direction*1.16f,.4f).copy(vx=0f,vy=direction*speed,age=0f)
    lastIncomingParticles=lastIncomingParticles+incoming
    exited++;boundaryReplacements++;boundaryExitReplacements++
   }
  }
  var entered=replaced
  totalLocalRefreshes+=refreshed.toLong(); totalAllReplacements+=replaced.toLong()
  // One global refresh event updates every particle in the same transaction. A small stochastic subset is renewed locally; boundary and age exits remain separate matter-flow events.
  // Advance transit objects independently. Incoming matter joins the system
  // only after physically crossing the boundary; until then it remains purple outside.
  val advancedIncoming=lastIncomingParticles.map{p->p.copy(x=p.x+p.vx*dt,y=p.y+p.vy*dt,age=p.age+dt)}
  val admitted=advancedIncoming.filter{ kotlin.math.abs(it.x)<=.98f&&kotlin.math.abs(it.y)<=.98f }
  lastIncomingParticles=advancedIncoming.filter{it.age<8f&&kotlin.math.abs(it.x)<=1.25f&&kotlin.math.abs(it.y)<=1.25f&&it !in admitted}
  moved+=admitted
  entered=admitted.size
  lastOutgoingParticles=lastOutgoingParticles.map{p->p.copy(x=p.x+p.vx*dt,y=p.y+p.vy*dt,age=p.age+dt)}
   .filter{it.age<3.0f&&kotlin.math.abs(it.x)<=1.28f&&kotlin.math.abs(it.y)<=1.28f}
  particles.clear();particles.addAll(moved)
  // Refresh से बदले गए कण पुराने संबंध को विरासत में नहीं लेते।
  // पुराने ID मौजूद हों और दूरी सीमा में हो, तभी पुराना संबंध जारी रहता है।
  val next=mutableListOf<OpenLink>()
  for(link in links){
   val a=particles.firstOrNull{it.id==link.a};val b=particles.firstOrNull{it.id==link.b}
   if(a!=null&&b!=null){val dx=a.x-b.x;val dy=a.y-b.y;if(dx*dx+dy*dy<maxOf(link.restLength*4f,.045f).let{it*it})next+=link}
  }
  val retainedOldKeys=next.map{key(it.a,it.b)}.toSet()
  val oldParticleById=oldParticles.associateBy{it.id}
  lastBrokenLinkVisuals=links.filter{key(it.a,it.b) !in retainedOldKeys}.mapNotNull{link->
   val a=oldParticleById[link.a];val b=oldParticleById[link.b]
   if(a==null||b==null)null else BrokenLinkVisual(a.x,a.y,b.x,b.y)
  }
  val brokenThisStep=(links.size-retainedOldKeys.size).coerceAtLeast(0)
  val brokenByParticleRefresh=links.count{(it.a in replacementIds||it.b in replacementIds)&&key(it.a,it.b) !in retainedOldKeys}
  val brokenByDistance=links.count{link->key(link.a,link.b) !in retainedOldKeys&&link.a !in replacementIds&&link.b !in replacementIds}
  val brokenDistances=links.filter{link->key(link.a,link.b) !in retainedOldKeys&&link.a !in replacementIds&&link.b !in replacementIds}.mapNotNull{link->val a=particles.firstOrNull{it.id==link.a};val b=particles.firstOrNull{it.id==link.b};if(a==null||b==null)null else kotlin.math.sqrt((a.x-b.x)*(a.x-b.x)+(a.y-b.y)*(a.y-b.y))}
  val averageBrokenDistance=if(brokenDistances.isEmpty())0f else brokenDistances.average().toFloat()
  val maxBrokenDistance=brokenDistances.maxOrNull()?:0f
  val refreshedBreaks=brokenByParticleRefresh
  val oldLinkRetentionPercent=if(links.isEmpty())100f else retainedOldKeys.size*100f/links.size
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
  val repairEndpoints=brokenRelations.flatMap{listOf(it.a,it.b)}.distinct()
   .filter{it in liveById}.sorted()
  val availableCandidates=mutableListOf<Pair<Long,OpenLink>>()
  for(endpointId in repairEndpoints){
   val origin=liveById[endpointId]?:continue
   particles.asSequence()
    .filter{it.id!=endpointId&&key(endpointId,it.id) !in linked&&key(endpointId,it.id) !in previousLinkKeys}
    .map{candidate->candidate to kotlin.math.sqrt((candidate.x-origin.x)*(candidate.x-origin.x)+(candidate.y-origin.y)*(candidate.y-origin.y))}
    .filter{it.second<=.050f}
    .sortedBy{it.second}
    .firstOrNull()?.let{(candidate,distance)->availableCandidates+=endpointId to OpenLink(endpointId,candidate.id,distance)}
  }
  eligibleCandidatesThisStep=availableCandidates.size
  for((endpointId,freshLink) in availableCandidates){
   if((degree[endpointId]?:0)>=2||(degree[freshLink.b]?:0)>=2)continue
   next+=freshLink
   formedNow+=freshLink
   linked+=key(freshLink.a,freshLink.b)
   degree[freshLink.a]=(degree[freshLink.a]?:0)+1
   degree[freshLink.b]=(degree[freshLink.b]?:0)+1
   newThisStep++
  }
  totalBrokenLinks+=brokenThisStep;totalNewLinks+=newThisStep;lastNewLinks=formedNow
  links.clear();links.addAll(next);val loss=minOf(storedEnergy,energyIn*.45f+particles.size*dt*.0012f);storedEnergy=(storedEnergy-loss).coerceAtLeast(0f)
  val newSystemCenter=centroid(particles);val systemMovement=if(oldSystemCenter==null||newSystemCenter==null)0f else kotlin.math.sqrt((newSystemCenter.first-oldSystemCenter.first)*(newSystemCenter.first-oldSystemCenter.first)+(newSystemCenter.second-oldSystemCenter.second)*(newSystemCenter.second-oldSystemCenter.second));val systemDisplacement=if(newSystemCenter==null)0f else kotlin.math.sqrt(newSystemCenter.first*newSystemCenter.first+newSystemCenter.second*newSystemCenter.second);val oldById=oldParticles.associateBy{it.id};val newById=particles.associateBy{it.id};val sharedSystemIds=oldById.keys.intersect(newById.keys);var internalShiftTotal=0.0;var internalShiftCount=0;if(oldSystemCenter!=null&&newSystemCenter!=null){for(id in sharedSystemIds){val before=oldById.getValue(id);val after=newById.getValue(id);val beforeX=before.x-oldSystemCenter.first;val beforeY=before.y-oldSystemCenter.second;val afterX=after.x-newSystemCenter.first;val afterY=after.y-newSystemCenter.second;val dx=afterX-beforeX;val dy=afterY-beforeY;internalShiftTotal+=kotlin.math.sqrt(dx*dx+dy*dy).toDouble();internalShiftCount++}};val internalRearrangement=if(internalShiftCount==0)0f else (internalShiftTotal/internalShiftCount).toFloat();var wholePairDelta=0.0;var wholePairBase=0.0;var wholePairCount=0;val sharedIds=sharedSystemIds.toList();for(i in sharedIds.indices)for(j in i+1 until sharedIds.size){val beforeA=oldById.getValue(sharedIds[i]);val beforeB=oldById.getValue(sharedIds[j]);val afterA=newById.getValue(sharedIds[i]);val afterB=newById.getValue(sharedIds[j]);val beforeDistance=kotlin.math.sqrt((beforeA.x-beforeB.x)*(beforeA.x-beforeB.x)+(beforeA.y-beforeB.y)*(beforeA.y-beforeB.y));val afterDistance=kotlin.math.sqrt((afterA.x-afterB.x)*(afterA.x-afterB.x)+(afterA.y-afterB.y)*(afterA.y-afterB.y));wholePairDelta+=kotlin.math.abs(afterDistance-beforeDistance).toDouble();wholePairBase+=beforeDistance.toDouble();wholePairCount++};val wholeSystemShapeChange=if(wholePairCount==0||wholePairBase<1e-8)0f else (wholePairDelta/wholePairBase*100.0).toFloat();val newLargest=largest(particles.map{it.id},links);val newPattern=particles.filter{it.id in newLargest};val newCenter=centroid(newPattern);val centerShift=if(oldCenter==null||newCenter==null)0f else kotlin.math.sqrt((newCenter.first-oldCenter.first)*(newCenter.first-oldCenter.first)+(newCenter.second-oldCenter.second)*(newCenter.second-oldCenter.second));val patternWidth=if(newPattern.isEmpty())0f else newPattern.maxOf{it.x}-newPattern.minOf{it.x};val patternHeight=if(newPattern.isEmpty())0f else newPattern.maxOf{it.y}-newPattern.minOf{it.y};val centerDrift=if(newCenter==null)0f else kotlin.math.sqrt((newCenter.first-referenceCenterX)*(newCenter.first-referenceCenterX)+(newCenter.second-referenceCenterY)*(newCenter.second-referenceCenterY));val patternRadius=if(newCenter==null||newPattern.isEmpty())0f else kotlin.math.sqrt(newPattern.map{val dx=it.x-newCenter.first;val dy=it.y-newCenter.second;(dx*dx+dy*dy).toDouble()}.average()).toFloat();val union=oldLargest union newLargest;val changed=(oldLargest-newLargest).size+(newLargest-oldLargest).size;val shared=(oldLargest intersect newLargest).filter{it in oldById&&it in newById};var pairDelta=0.0;var pairBase=0.0;var pairCount=0;for(i in shared.indices)for(j in i+1 until shared.size){val a0=oldById.getValue(shared[i]);val b0=oldById.getValue(shared[j]);val a1=newById.getValue(shared[i]);val b1=newById.getValue(shared[j]);val d0=kotlin.math.sqrt((a0.x-b0.x)*(a0.x-b0.x)+(a0.y-b0.y)*(a0.y-b0.y));val d1=kotlin.math.sqrt((a1.x-b1.x)*(a1.x-b1.x)+(a1.y-b1.y)*(a1.y-b1.y));pairDelta+=kotlin.math.abs(d1-d0);pairBase+=d0;pairCount++};val shapeChange=if(pairCount==0||pairBase<1e-8)0f else (pairDelta/pairBase*100.0).toFloat();val groups=components(particles.map{it.id},links)
  val newOccupiedCells=occupiedCells(particles);val occupiedUnion=oldOccupiedCells union newOccupiedCells;val occupiedIntersection=oldOccupiedCells intersect newOccupiedCells;val occupiedCellsAdded=(newOccupiedCells-oldOccupiedCells).size;val occupiedCellsVacated=(oldOccupiedCells-newOccupiedCells).size;val occupiedCellsRetainedPercent=if(occupiedUnion.isEmpty())0f else occupiedIntersection.size*100f/occupiedUnion.size;val occupiedRegionRenewalPercent=if(occupiedUnion.isEmpty())0f else (occupiedCellsAdded+occupiedCellsVacated)*100f/occupiedUnion.size;val newOccupiedRegionCenter=occupiedCellCenter(newOccupiedCells);val occupiedRegionShift=if(oldOccupiedRegionCenter==null||newOccupiedRegionCenter==null)0f else kotlin.math.sqrt((newOccupiedRegionCenter.first-oldOccupiedRegionCenter.first)*(newOccupiedRegionCenter.first-oldOccupiedRegionCenter.first)+(newOccupiedRegionCenter.second-oldOccupiedRegionCenter.second)*(newOccupiedRegionCenter.second-oldOccupiedRegionCenter.second))
  val newPatternCells=normalizedPatternCells(particles);val patternCellUnion=oldPatternCells union newPatternCells;val patternSimilarityPercent=if(patternCellUnion.isEmpty())0f else (oldPatternCells intersect newPatternCells).size*100f/patternCellUnion.size;val initialPatternUnion=initialPatternCells union newPatternCells;val initialPatternSimilarityPercent=if(initialPatternUnion.isEmpty())0f else (initialPatternCells intersect newPatternCells).size*100f/initialPatternUnion.size;val fixedPlaceUnion=initialFixedPlaceCells union newOccupiedCells;val fixedPlaceSimilarityPercent=if(fixedPlaceUnion.isEmpty())0f else (initialFixedPlaceCells intersect newOccupiedCells).size*100f/fixedPlaceUnion.size
  metrics=OpenMetrics(particles.size,links.size,groups.size,groups.maxOfOrNull{it.size}?:0,if(union.isEmpty())0f else changed*100f/union.size,entered,exited,replaced,if(particles.isEmpty())0f else refreshed*100f/particles.size,if(refreshed==0)0f else refreshShiftTotal/refreshed,newCenter?.first?:0f,newCenter?.second?:0f,centerShift,patternWidth,patternHeight,centerDrift,patternRadius,shapeChange,newSystemCenter?.first?:0f,newSystemCenter?.second?:0f,systemDisplacement,systemMovement,internalRearrangement,wholeSystemShapeChange,energyIn,loss,storedEnergy,seconds,if(refreshed==0)0f else refreshShiftXTotal/refreshed,if(refreshed==0)0f else refreshShiftYTotal/refreshed,occupiedCellsRetainedPercent,occupiedRegionRenewalPercent,occupiedCellsAdded,occupiedCellsVacated,occupiedRegionShift,patternSimilarityPercent,initialPatternSimilarityPercent).copy(fixedPlaceSimilarityPercent=fixedPlaceSimilarityPercent,brokenLinksThisStep=brokenThisStep,newLinksThisStep=newThisStep,refreshedLinkBreaksThisStep=refreshedBreaks,totalBrokenLinks=totalBrokenLinks,totalNewLinks=totalNewLinks,boundaryZoneParticles=particles.count{ kotlin.math.abs(it.x)>=.85f || kotlin.math.abs(it.y)>=.85f },boundaryReplacementsThisStep=boundaryReplacements,boundaryExitReplacementsThisStep=boundaryExitReplacements,ageReplacementsThisStep=ageReplacements,particlesWithLinks=links.flatMap{listOf(it.a,it.b)}.toSet().size,linkedParticlePercent=if(particles.isEmpty())0f else links.flatMap{listOf(it.a,it.b)}.toSet().size*100f/particles.size,oldLinkRetentionPercent=oldLinkRetentionPercent,activeSpringPotential=links.sumOf{link->val a=particles.firstOrNull{it.id==link.a};val b=particles.firstOrNull{it.id==link.b};if(a==null||b==null)0.0 else {val dx=b.x-a.x;val dy=b.y-a.y;val stretch=kotlin.math.sqrt(dx*dx+dy*dy)-link.restLength;(.5*springK*stretch*stretch).toDouble()}}.toFloat(),brokenSpringPotentialThisStep=brokenSpringPotential,formedSpringPotentialThisStep=formedSpringPotential,eligibleLinkCandidatesThisStep=eligibleCandidatesThisStep,linksBrokenByParticleRefreshThisStep=brokenByParticleRefresh,linksBrokenByDistanceThisStep=brokenByDistance,averageBrokenLinkDistanceThisStep=averageBrokenDistance,maxBrokenLinkDistanceThisStep=maxBrokenDistance,refreshEnabled=refreshEnabled,refreshAccumulatorValue=refreshAccumulator,refreshCursorIndex=0,totalLocalRefreshes=totalLocalRefreshes,totalAllReplacements=totalAllReplacements,wholeSystemWidth=if(particles.isEmpty())0f else particles.maxOf{it.x}-particles.minOf{it.x},wholeSystemHeight=if(particles.isEmpty())0f else particles.maxOf{it.y}-particles.minOf{it.y},wholeSystemAspectRatio=(if(particles.isEmpty())0f else particles.maxOf{it.x}-particles.minOf{it.x})/((if(particles.isEmpty())0f else particles.maxOf{it.y}-particles.minOf{it.y}).coerceAtLeast(0.000001f)),largestPatternAspectRatio=patternWidth/patternHeight.coerceAtLeast(0.000001f),kineticEnergy=particles.sumOf{p->(.5*(p.vx*p.vx+p.vy*p.vy)).toDouble()}.toFloat(),mechanicalEnergy=particles.sumOf{p->(.5*(p.vx*p.vx+p.vy*p.vy)).toDouble()}.toFloat()+links.sumOf{link->val a=particles.firstOrNull{it.id==link.a};val b=particles.firstOrNull{it.id==link.b};if(a==null||b==null)0.0 else {val dx=b.x-a.x;val dy=b.y-a.y;val stretch=kotlin.math.sqrt(dx*dx+dy*dy)-link.restLength;(.5*springK*stretch*stretch).toDouble()}}.toFloat(),initialSimilarityAverage=(history.map{it.initialPatternSimilarityPercent}+initialPatternSimilarityPercent).average().toFloat(),initialSimilarityMinimum=(history.map{it.initialPatternSimilarityPercent}+initialPatternSimilarityPercent).minOrNull()?:initialPatternSimilarityPercent,initialSimilarityMaximum=(history.map{it.initialPatternSimilarityPercent}+initialPatternSimilarityPercent).maxOrNull()?:initialPatternSimilarityPercent,initialSimilarityLast10sAverage=(history.filter{seconds-it.seconds<=10f}.map{it.initialPatternSimilarityPercent}+initialPatternSimilarityPercent).average().toFloat(),initialSimilarityLast10sMinimum=(history.filter{seconds-it.seconds<=10f}.map{it.initialPatternSimilarityPercent}+initialPatternSimilarityPercent).minOrNull()?:initialPatternSimilarityPercent,initialSimilarityLast10sMaximum=(history.filter{seconds-it.seconds<=10f}.map{it.initialPatternSimilarityPercent}+initialPatternSimilarityPercent).maxOrNull()?:initialPatternSimilarityPercent)
  if(seconds>=nextHistoryAt){history+=OpenHistoryPoint(seconds,systemDisplacement,newLargest.size,patternRadius,newCenter?.first?:0f,newCenter?.second?:0f,patternWidth,patternHeight,if(union.isEmpty())0f else changed*100f/union.size,shapeChange,patternSimilarityPercent,initialPatternSimilarityPercent,fixedPlaceSimilarityPercent);if(history.size>1800)history.removeAt(0);nextHistoryAt=seconds+1f}
  return snapshot()
 }
 private fun initializePopulation(){
  // W-shaped initial condition: particles are distributed along four connected
  // segments. This is only the starting geometry; no global W-shape lock is used.
  // The existing local spring, repulsion, refresh and replacement rules remain active.
  val count=capacity
  val vertices=listOf(
   -0.70f to 0.34f,
   -0.35f to -0.34f,
   0.00f to 0.34f,
   0.35f to -0.34f,
   0.70f to 0.34f
  )
  val segmentLengths=vertices.zipWithNext{a,b->
   val dx=b.first-a.first;val dy=b.second-a.second
   kotlin.math.sqrt(dx*dx+dy*dy)
  }
  val totalLength=segmentLengths.sum()
  repeat(count){i->
   val distance=if(count<=1)0f else totalLength*i/(count-1).toFloat()
   var remaining=distance
   var segment=0
   while(segment<segmentLengths.lastIndex && remaining>segmentLengths[segment]){
    remaining-=segmentLengths[segment];segment++
   }
   val a=vertices[segment];val b=vertices[segment+1]
   val t=(remaining/segmentLengths[segment].coerceAtLeast(0.000001f)).coerceIn(0f,1f)
   val x=a.first+(b.first-a.first)*t
   val y=a.second+(b.second-a.second)*t
   particles+=particle(x,y,random.nextFloat()*.8f).copy(vx=0f,vy=0f)
  }
  // Preserve only local nearest-neighbour connectivity along the initial W path.
  for(i in 1 until particles.size){
   val a=particles[i-1];val b=particles[i]
   val dx=b.x-a.x;val dy=b.y-a.y
   links+=OpenLink(a.id,b.id,kotlin.math.sqrt(dx*dx+dy*dy))
  }
 }
 private fun normalizedPatternCells(group:List<OpenParticle>):Set<Int>{if(group.isEmpty())return emptySet();val cx=(group.sumOf{it.x.toDouble()}/group.size).toFloat();val cy=(group.sumOf{it.y.toDouble()}/group.size).toFloat();val maxRadius=group.maxOf{p->kotlin.math.max(kotlin.math.abs(p.x-cx),kotlin.math.abs(p.y-cy))}.coerceAtLeast(.001f);val cells=mutableSetOf<Int>();group.forEach{p->val nx=((p.x-cx)/maxRadius).coerceIn(-1f,1f);val ny=((p.y-cy)/maxRadius).coerceIn(-1f,1f);val gx=(((nx+1f)*10f).toInt()).coerceIn(0,19);val gy=(((ny+1f)*10f).toInt()).coerceIn(0,19);cells+=gy*20+gx};return cells}
 private fun occupiedCells(group:List<OpenParticle>):Set<Int>{val cells=mutableSetOf<Int>();group.forEach{p->val gx=(((p.x+1f)*10f).toInt()).coerceIn(0,19);val gy=(((p.y+1f)*10f).toInt()).coerceIn(0,19);cells+=gy*20+gx};return cells}
 private fun occupiedCellCenter(cells:Set<Int>):Pair<Float,Float>?=if(cells.isEmpty())null else ((cells.sumOf{((it%20)+.5).toDouble()}/cells.size/10.0)-1.0).toFloat() to ((cells.sumOf{((it/20)+.5).toDouble()}/cells.size/10.0)-1.0).toFloat()
 private fun centroid(group:List<OpenParticle>):Pair<Float,Float>?=if(group.isEmpty())null else (group.sumOf{it.x.toDouble()}/group.size).toFloat() to (group.sumOf{it.y.toDouble()}/group.size).toFloat()
 private fun particle(x:Float,y:Float,e:Float)=OpenParticle(nextId++,x,y,(random.nextFloat()-.5f)*.04f,(random.nextFloat()-.5f)*.04f,e,0f)
 private fun key(a:Long,b:Long):Long{val lo=minOf(a,b);val hi=maxOf(a,b);return(lo shl 32)or(hi and 0xffffffffL)}
 private fun components(ids:List<Long>,edges:List<OpenLink>):List<Set<Long>>{val adj=ids.associateWith{mutableSetOf<Long>()}.toMutableMap();edges.forEach{if(it.a in adj&&it.b in adj){adj.getValue(it.a).add(it.b);adj.getValue(it.b).add(it.a)}};val seen=mutableSetOf<Long>();val result=mutableListOf<Set<Long>>();ids.forEach{start->if(seen.add(start)){val stack=ArrayDeque<Long>();val group=mutableSetOf<Long>();stack.add(start);while(stack.isNotEmpty()){val id=stack.removeLast();group.add(id);adj[id].orEmpty().forEach{if(seen.add(it))stack.add(it)}};result+=group}};return result}
 private fun largest(ids:List<Long>,edges:List<OpenLink>)=components(ids,edges).maxByOrNull{it.size}?:emptySet()
}