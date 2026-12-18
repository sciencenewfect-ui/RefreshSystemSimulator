package com.refreshsystem.simulator

import kotlin.random.Random

data class OpenParticle(val id:Long,val x:Float,val y:Float,val vx:Float,val vy:Float,val energy:Float,val age:Float)
data class OpenLink(val a:Long,val b:Long)
data class OpenMetrics(val inside:Int=0,val links:Int=0,val clusters:Int=0,val largestPattern:Int=0,val patternChange:Float=0f,val entered:Int=0,val exited:Int=0,val localReplacements:Int=0,val refreshedPercent:Float=0f,val averageRefreshShift:Float=0f,val patternCenterX:Float=0f,val patternCenterY:Float=0f,val patternCenterShift:Float=0f,val patternWidth:Float=0f,val patternHeight:Float=0f,val centerDriftFromReference:Float=0f,val patternRadiusOfGyration:Float=0f,val patternShapeChangePercent:Float=0f,val systemCenterX:Float=0f,val systemCenterY:Float=0f,val systemDisplacementFromPlaceCenter:Float=0f,val systemCenterMovementPerStep:Float=0f,val energyAdded:Float=0f,val energyLost:Float=0f,val storedEnergy:Float=0f,val seconds:Float=0f,val averageRefreshShiftX:Float=0f,val averageRefreshShiftY:Float=0f,val occupiedCellsRetainedPercent:Float=0f,val occupiedRegionRenewalPercent:Float=0f,val occupiedCellsAdded:Int=0,val occupiedCellsVacated:Int=0,val occupiedRegionShift:Float=0f,val patternSimilarityPercent:Float=0f,val initialPatternSimilarityPercent:Float=0f)
data class OpenHistoryPoint(val seconds:Float,val allCenterDistance:Float,val largestGroupSize:Int,val patternRadius:Float,val patternCenterX:Float,val patternCenterY:Float,val patternWidth:Float,val patternHeight:Float,val membershipChange:Float,val shapeChangePercent:Float,val patternSimilarityPercent:Float=0f,val initialPatternSimilarityPercent:Float=0f)
data class OpenSnapshot(val particles:List<OpenParticle>,val links:List<OpenLink>,val metrics:OpenMetrics,val sourcesOn:Boolean,val history:List<OpenHistoryPoint>,val largestGroupIds:Set<Long>)

/** Exploratory open-system toy model. The observation window imposes no target pattern. */
class NaturalOpenSystemEngine(seed:Int=2026,private val capacity:Int=150) {
 private val random=Random(seed); private val particles=mutableListOf<OpenParticle>(); private val links=mutableListOf<OpenLink>()
 private var nextId=1L; private var driftX=0f; private var driftY=0f; private var referenceCenterX=0f; private var referenceCenterY=0f; private var sourcesOn=true; private var seconds=0f; private var storedEnergy=45f; private var metrics=OpenMetrics(); private val history=mutableListOf<OpenHistoryPoint>(); private var nextHistoryAt=0f; private var initialPatternCells:Set<Int> = emptySet()
 init { initializePopulation(); initialPatternCells=normalizedPatternCells(particles.filter{it.id in largest(particles.map{p->p.id},links)}); referenceCenterX=0f; referenceCenterY=0f }
 fun setSources(on:Boolean){sourcesOn=on}
 fun reset(){particles.clear();links.clear();history.clear();nextHistoryAt=0f;nextId=1L;driftX=0f;driftY=0f;seconds=0f;storedEnergy=45f;sourcesOn=true;initializePopulation();initialPatternCells=normalizedPatternCells(particles.filter{it.id in largest(particles.map{p->p.id},links)});referenceCenterX=0f;referenceCenterY=0f;metrics=OpenMetrics()}
 fun snapshot()=OpenSnapshot(particles.toList(),links.toList(),metrics,sourcesOn,history.toList(),largest(particles.map{it.id},links))
 fun step(rawDt:Float):OpenSnapshot {
  val dt=rawDt.coerceIn(0f,.06f); if(dt<=0f)return snapshot(); seconds+=dt
  val oldParticles=particles.toList(); val oldOccupiedCells=occupiedCells(oldParticles); val oldOccupiedRegionCenter=occupiedCellCenter(oldOccupiedCells); val oldSystemCenter=centroid(particles); val oldLargest=largest(particles.map{it.id},links); val oldPatternCells=normalizedPatternCells(particles.filter{it.id in oldLargest}); val oldCenter=centroid(particles.filter{it.id in oldLargest}); val energyIn=if(sourcesOn)2.4f*dt else 0f; storedEnergy+=energyIn
  val oldLinks=links.associateBy{key(it.a,it.b)}; val moved=mutableListOf<OpenParticle>(); var exited=0; var replaced=0; var refreshed=0; var refreshShiftTotal=0f; var refreshShiftXTotal=0f; var refreshShiftYTotal=0f
  // Hypothesis under test: no imposed global drift, center-attractor, shape lock, or preferred direction. Any net motion must emerge from particle motion and exchange.
  val interactionForce=particles.associate{it.id to (0f to 0f)}.toMutableMap()
  for(i in particles.indices)for(j in i+1 until particles.size){
   val a=particles[i];val b=particles[j];val dx=b.x-a.x;val dy=b.y-a.y;val d2=dx*dx+dy*dy
   if(d2>0.0001f&&d2<0.16f){
    val distance=kotlin.math.sqrt(d2);val unitX=dx/distance;val unitY=dy/distance
    val magnitude=if(distance<.055f) -.10f*(.055f-distance)/.055f else .035f*(.40f-distance)/.40f
    val ax=interactionForce.getValue(a.id);val bx=interactionForce.getValue(b.id)
    interactionForce[a.id]=(ax.first+unitX*magnitude) to (ax.second+unitY*magnitude)
    interactionForce[b.id]=(bx.first-unitX*magnitude) to (bx.second-unitY*magnitude)
   }
  }
  particles.forEach{p->
   val drive=(storedEnergy/90f).coerceIn(0f,1.2f); val jitter=if(storedEnergy>.05f).13f else .008f
   val force=interactionForce.getValue(p.id)
   val vx=(p.vx+force.first*dt+(random.nextFloat()-.5f)*jitter*dt).coerceIn(-.65f,.65f)
   val vy=(p.vy+force.second*dt+(random.nextFloat()-.5f)*jitter*dt).coerceIn(-.65f,.65f)
   val nx=p.x+(vx+driftX)*dt; val ny=p.y+(vy+driftY)*dt
   val localRefresh = sourcesOn && random.nextFloat() < .04f*dt
   if(localRefresh && moved.size<capacity){ val refreshAngle=random.nextFloat()*6.2831855f; val refreshDistance=random.nextFloat()*.18f
    val nxr=(p.x+driftX*dt+kotlin.math.cos(refreshAngle)*refreshDistance).coerceIn(-.98f,.98f); val nyr=(p.y+driftY*dt+kotlin.math.sin(refreshAngle)*refreshDistance).coerceIn(-.98f,.98f); val dxr=nxr-p.x; val dyr=nyr-p.y; refreshShiftTotal+=kotlin.math.sqrt(dxr*dxr+dyr*dyr); refreshShiftXTotal+=dxr; refreshShiftYTotal+=dyr; moved+=particle(nxr,nyr,(p.energy*.35f).coerceAtLeast(.15f)); replaced++; refreshed++ }
   else if(kotlin.math.abs(nx)>1.02f||kotlin.math.abs(ny)>1.02f||p.age>42f){exited++;if(sourcesOn&&moved.size<capacity){moved+=particle(if(random.nextBoolean())-1f else 1f,random.nextFloat()*1.8f-.9f,.4f);replaced++}}
   else moved+=p.copy(x=nx,y=ny,vx=vx*(if(storedEnergy>.02f).994f else .965f),vy=vy*(if(storedEnergy>.02f).994f else .965f),energy=(p.energy+drive*.012f*dt).coerceAtMost(1.5f),age=p.age+dt)
  }
  var entered=replaced
  if(sourcesOn)repeat(random.nextInt(0,5)){if(moved.size<capacity&&random.nextFloat()<.65f){val edge=random.nextInt(4);val x=if(edge==0)-1f else if(edge==1)1f else random.nextFloat()*1.8f-.9f;val y=if(edge==2)-1f else if(edge==3)1f else random.nextFloat()*1.8f-.9f;moved+=particle(x,y,.55f);entered++}}
  particles.clear();particles.addAll(moved)
  val next=mutableListOf<OpenLink>();var formed=0
  for(i in particles.indices)for(j in i+1 until particles.size){val a=particles[i];val b=particles[j];val k=key(a.id,b.id);val dx=a.x-b.x;val dy=a.y-b.y;val d2=dx*dx+dy*dy
   if(k in oldLinks){if(d2<.16f*.16f&&random.nextFloat()>.10f*dt)next+=OpenLink(a.id,b.id)}
   else if(d2<.13f*.13f&&storedEnergy>.1f&&random.nextFloat()<.9f*dt){next+=OpenLink(a.id,b.id);formed++}
  }
  links.clear();links.addAll(next);val loss=minOf(storedEnergy,energyIn*.45f+particles.size*dt*.0012f+formed*.001f);storedEnergy=(storedEnergy-loss).coerceAtLeast(0f)
  val newSystemCenter=centroid(particles);val systemMovement=if(oldSystemCenter==null||newSystemCenter==null)0f else kotlin.math.sqrt((newSystemCenter.first-oldSystemCenter.first)*(newSystemCenter.first-oldSystemCenter.first)+(newSystemCenter.second-oldSystemCenter.second)*(newSystemCenter.second-oldSystemCenter.second));val systemDisplacement=if(newSystemCenter==null)0f else kotlin.math.sqrt(newSystemCenter.first*newSystemCenter.first+newSystemCenter.second*newSystemCenter.second);val newLargest=largest(particles.map{it.id},links);val newPattern=particles.filter{it.id in newLargest};val newCenter=centroid(newPattern);val centerShift=if(oldCenter==null||newCenter==null)0f else kotlin.math.sqrt((newCenter.first-oldCenter.first)*(newCenter.first-oldCenter.first)+(newCenter.second-oldCenter.second)*(newCenter.second-oldCenter.second));val patternWidth=if(newPattern.isEmpty())0f else newPattern.maxOf{it.x}-newPattern.minOf{it.x};val patternHeight=if(newPattern.isEmpty())0f else newPattern.maxOf{it.y}-newPattern.minOf{it.y};val centerDrift=if(newCenter==null)0f else kotlin.math.sqrt((newCenter.first-referenceCenterX)*(newCenter.first-referenceCenterX)+(newCenter.second-referenceCenterY)*(newCenter.second-referenceCenterY));val patternRadius=if(newCenter==null||newPattern.isEmpty())0f else kotlin.math.sqrt(newPattern.map{val dx=it.x-newCenter.first;val dy=it.y-newCenter.second;(dx*dx+dy*dy).toDouble()}.average()).toFloat();val union=oldLargest union newLargest;val changed=(oldLargest-newLargest).size+(newLargest-oldLargest).size;val oldById=oldParticles.associateBy{it.id};val newById=particles.associateBy{it.id};val shared=(oldLargest intersect newLargest).filter{it in oldById&&it in newById};var pairDelta=0.0;var pairBase=0.0;var pairCount=0;for(i in shared.indices)for(j in i+1 until shared.size){val a0=oldById.getValue(shared[i]);val b0=oldById.getValue(shared[j]);val a1=newById.getValue(shared[i]);val b1=newById.getValue(shared[j]);val d0=kotlin.math.sqrt((a0.x-b0.x)*(a0.x-b0.x)+(a0.y-b0.y)*(a0.y-b0.y));val d1=kotlin.math.sqrt((a1.x-b1.x)*(a1.x-b1.x)+(a1.y-b1.y)*(a1.y-b1.y));pairDelta+=kotlin.math.abs(d1-d0);pairBase+=d0;pairCount++};val shapeChange=if(pairCount==0||pairBase<1e-8)0f else (pairDelta/pairBase*100.0).toFloat();val groups=components(particles.map{it.id},links)
  val newOccupiedCells=occupiedCells(particles);val occupiedUnion=oldOccupiedCells union newOccupiedCells;val occupiedIntersection=oldOccupiedCells intersect newOccupiedCells;val occupiedCellsAdded=(newOccupiedCells-oldOccupiedCells).size;val occupiedCellsVacated=(oldOccupiedCells-newOccupiedCells).size;val occupiedCellsRetainedPercent=if(occupiedUnion.isEmpty())0f else occupiedIntersection.size*100f/occupiedUnion.size;val occupiedRegionRenewalPercent=if(occupiedUnion.isEmpty())0f else (occupiedCellsAdded+occupiedCellsVacated)*100f/occupiedUnion.size;val newOccupiedRegionCenter=occupiedCellCenter(newOccupiedCells);val occupiedRegionShift=if(oldOccupiedRegionCenter==null||newOccupiedRegionCenter==null)0f else kotlin.math.sqrt((newOccupiedRegionCenter.first-oldOccupiedRegionCenter.first)*(newOccupiedRegionCenter.first-oldOccupiedRegionCenter.first)+(newOccupiedRegionCenter.second-oldOccupiedRegionCenter.second)*(newOccupiedRegionCenter.second-oldOccupiedRegionCenter.second))
  val newPatternCells=normalizedPatternCells(newPattern);val patternCellUnion=oldPatternCells union newPatternCells;val patternSimilarityPercent=if(patternCellUnion.isEmpty())0f else (oldPatternCells intersect newPatternCells).size*100f/patternCellUnion.size;val initialPatternUnion=initialPatternCells union newPatternCells;val initialPatternSimilarityPercent=if(initialPatternUnion.isEmpty())0f else (initialPatternCells intersect newPatternCells).size*100f/initialPatternUnion.size
  metrics=OpenMetrics(particles.size,links.size,groups.size,groups.maxOfOrNull{it.size}?:0,if(union.isEmpty())0f else changed*100f/union.size,entered,exited,replaced,if(particles.isEmpty())0f else refreshed*100f/particles.size,if(refreshed==0)0f else refreshShiftTotal/refreshed,newCenter?.first?:0f,newCenter?.second?:0f,centerShift,patternWidth,patternHeight,centerDrift,patternRadius,shapeChange,newSystemCenter?.first?:0f,newSystemCenter?.second?:0f,systemDisplacement,systemMovement,energyIn,loss,storedEnergy,seconds,if(refreshed==0)0f else refreshShiftXTotal/refreshed,if(refreshed==0)0f else refreshShiftYTotal/refreshed,occupiedCellsRetainedPercent,occupiedRegionRenewalPercent,occupiedCellsAdded,occupiedCellsVacated,occupiedRegionShift,patternSimilarityPercent,initialPatternSimilarityPercent)
  if(seconds>=nextHistoryAt){history+=OpenHistoryPoint(seconds,systemDisplacement,newLargest.size,patternRadius,newCenter?.first?:0f,newCenter?.second?:0f,patternWidth,patternHeight,if(union.isEmpty())0f else changed*100f/union.size,shapeChange,patternSimilarityPercent,initialPatternSimilarityPercent);if(history.size>1800)history.removeAt(0);nextHistoryAt=seconds+1f}
  return snapshot()
 }
 private fun initializePopulation(){
  // W is a recognizable initial condition only; no force preserves its geometry.
  val vertices=listOf(-.48f to -.20f,-.24f to .20f,0f to -.20f,.24f to .20f,.48f to -.20f)
  for(segment in 0 until vertices.lastIndex){val a=vertices[segment];val b=vertices[segment+1];repeat(19){i->val t=i/18f;val x=a.first+(b.first-a.first)*t+(random.nextFloat()-.5f)*.012f;val y=a.second+(b.second-a.second)*t+(random.nextFloat()-.5f)*.012f;particles+=particle(x,y,random.nextFloat()*.8f)}}
  repeat(12){val x=(random.nextFloat()-.5f)*1.5f;val y=(random.nextFloat()-.5f)*1.5f;particles+=particle(x,y,random.nextFloat()*.5f)}
  for(i in particles.indices)for(j in i+1 until particles.size){val a=particles[i];val b=particles[j];val dx=a.x-b.x;val dy=a.y-b.y;if(dx*dx+dy*dy<.13f*.13f)links+=OpenLink(a.id,b.id)}
 }
 private fun normalizedPatternCells(group:List<OpenParticle>):Set<Int>{if(group.isEmpty())return emptySet();val cx=(group.sumOf{it.x.toDouble()}/group.size).toFloat();val cy=(group.sumOf{it.y.toDouble()}/group.size).toFloat();val maxRadius=group.maxOf{p->kotlin.math.max(kotlin.math.abs(p.x-cx),kotlin.math.abs(p.y-cy))}.coerceAtLeast(.001f);val cells=mutableSetOf<Int>();group.forEach{p->val nx=((p.x-cx)/maxRadius).coerceIn(-1f,1f);val ny=((p.y-cy)/maxRadius).coerceIn(-1f,1f);val gx=(((nx+1f)*10f).toInt()).coerceIn(0,19);val gy=(((ny+1f)*10f).toInt()).coerceIn(0,19);cells+=gy*20+gx};return cells}
 private fun occupiedCells(group:List<OpenParticle>):Set<Int>{val cells=mutableSetOf<Int>();group.forEach{p->val gx=(((p.x+1f)*10f).toInt()).coerceIn(0,19);val gy=(((p.y+1f)*10f).toInt()).coerceIn(0,19);cells+=gy*20+gx};return cells}
 private fun occupiedCellCenter(cells:Set<Int>):Pair<Float,Float>?=if(cells.isEmpty())null else ((cells.sumOf{((it%20)+.5).toDouble()}/cells.size/10.0)-1.0).toFloat() to ((cells.sumOf{((it/20)+.5).toDouble()}/cells.size/10.0)-1.0).toFloat()
 private fun centroid(group:List<OpenParticle>):Pair<Float,Float>?=if(group.isEmpty())null else (group.sumOf{it.x.toDouble()}/group.size).toFloat() to (group.sumOf{it.y.toDouble()}/group.size).toFloat()
 private fun particle(x:Float,y:Float,e:Float)=OpenParticle(nextId++,x,y,(random.nextFloat()-.5f)*.35f,(random.nextFloat()-.5f)*.35f,e,0f)
 private fun key(a:Long,b:Long):Long{val lo=minOf(a,b);val hi=maxOf(a,b);return(lo shl 32)or(hi and 0xffffffffL)}
 private fun components(ids:List<Long>,edges:List<OpenLink>):List<Set<Long>>{val adj=ids.associateWith{mutableSetOf<Long>()}.toMutableMap();edges.forEach{if(it.a in adj&&it.b in adj){adj.getValue(it.a).add(it.b);adj.getValue(it.b).add(it.a)}};val seen=mutableSetOf<Long>();val result=mutableListOf<Set<Long>>();ids.forEach{start->if(seen.add(start)){val stack=ArrayDeque<Long>();val group=mutableSetOf<Long>();stack.add(start);while(stack.isNotEmpty()){val id=stack.removeLast();group.add(id);adj[id].orEmpty().forEach{if(seen.add(it))stack.add(it)}};result+=group}};return result}
 private fun largest(ids:List<Long>,edges:List<OpenLink>)=components(ids,edges).maxByOrNull{it.size}?:emptySet()
}