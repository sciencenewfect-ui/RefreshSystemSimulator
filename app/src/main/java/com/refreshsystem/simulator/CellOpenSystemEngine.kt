package com.refreshsystem.simulator

import kotlin.math.sqrt
import kotlin.random.Random

data class CellPoint(val x: Float, val y: Float) {
    operator fun plus(p: CellPoint) = CellPoint(x + p.x, y + p.y)
    operator fun minus(p: CellPoint) = CellPoint(x - p.x, y - p.y)
    operator fun times(k: Float) = CellPoint(x * k, y * k)
    fun length() = sqrt(x*x + y*y)
}
enum class MatterKind { A, B, C }
data class CellParticle(val id: Long, val kind: MatterKind, val position: CellPoint, val age: Float, val energy: Float)
data class CellBond(val a: Long, val b: Long)
data class CellMetrics(
    val particleCount: Int = 0, val bonds: Int = 0, val clusters: Int = 0, val largestCluster: Int = 0,
    val patternChangePercent: Float = 0f, val bondsFormed: Int = 0, val bondsBroken: Int = 0,
    val inflow: Int = 0, val outflow: Int = 0, val localReplacements: Int = 0,
    val energyInput: Float = 0f, val energyDissipated: Float = 0f, val storedEnergy: Float = 0f,
    val refreshCycle: Long = 0L
)
data class CellOpenSnapshot(val particles: List<CellParticle>, val bonds: List<CellBond>, val metrics: CellMetrics, val runningSeconds: Float, val speed: Float)

/** Abstract cell-like experiment, not molecular dynamics or a real-cell model. */
class CellOpenSystemEngine(private val seed: Int = 73, private val capacity: Int = 120) {
    private val random = Random(seed)
    private val particles = mutableListOf<CellParticle>()
    private val bonds = mutableListOf<CellBond>()
    private var nextId = 1L
    private var seconds = 0f
    private var cycle = 0L
    private var speed = 1f
    private var storedEnergy = 55f
    private var metrics = CellMetrics()

    init { repeat(72) { particles += newParticle(randomInside(), randomKind()) } }
    fun setSpeed(value: Float) { speed = value.coerceIn(0.5f, 4f) }
    fun reset() {
        particles.clear(); bonds.clear(); nextId = 1L; seconds = 0f; cycle = 0L; storedEnergy = 55f
        repeat(72) { particles += newParticle(randomInside(), randomKind()) }; metrics = CellMetrics()
    }
    fun snapshot() = CellOpenSnapshot(particles.toList(), bonds.toList(), metrics, seconds, speed)

    fun step(realDt: Float): CellOpenSnapshot {
        val dt = realDt.coerceIn(0f, .1f) * speed
        if (dt <= 0f) return snapshot()
        seconds += dt; cycle++
        val previous = particles.toList()
        val previousPairs = bonds.map { key(it.a, it.b) }.toSet()
        val energyIn = 9f * dt
        storedEnergy += energyIn
        val updated = mutableListOf<CellParticle>()
        var out = 0
        var replacements = 0
        previous.forEach { p ->
            val delta = CellPoint((random.nextFloat()-.5f)*.055f, (random.nextFloat()-.5f)*.055f)
            val moved = clampInside(p.position + delta)
            if (random.nextFloat() < .035f*dt && previous.size > 30) {
                out++
                updated += newParticle(p.position, randomKind())
                replacements++
            } else updated += p.copy(position=moved, age=p.age+dt, energy=(p.energy+storedEnergy/capacity*.015f).coerceAtMost(2f))
        }
        val extraIn = if (updated.size < capacity && random.nextFloat() < .7f*dt) 1 else 0
        val inflow = minOf(out + extraIn, capacity-updated.size)
        repeat(inflow) { updated += newParticle(randomBoundary(), randomKind()) }
        while (updated.size > capacity) updated.removeAt(random.nextInt(updated.size))
        particles.clear(); particles.addAll(updated)

        val nextBonds = mutableListOf<CellBond>()
        var formed = 0; var broken = 0
        for (i in particles.indices) for (j in i+1 until particles.size) {
            val a=particles[i]; val b=particles[j]; val pair=key(a.id,b.id)
            val close=(a.position-b.position).length() < .145f
            if (pair in previousPairs) {
                if (random.nextFloat() >= .08f*dt) nextBonds += CellBond(a.id,b.id) else broken++
            } else if (close && storedEnergy > 2f && random.nextFloat() < .65f*dt) {
                nextBonds += CellBond(a.id,b.id); formed++
            }
        }
        bonds.clear(); bonds.addAll(nextBonds)
        val dissipation=(energyIn*.72f + formed*.015f + particles.size*dt*.008f).coerceAtMost(storedEnergy)
        storedEnergy=(storedEnergy-dissipation).coerceAtLeast(0f)

        val oldMembers=largestComponent(previous.map { it.id }, previousPairs)
        val newPairs=bonds.map { key(it.a,it.b) }.toSet()
        val newMembers=largestComponent(particles.map { it.id },newPairs)
        val union=oldMembers union newMembers
        val changes=(oldMembers subtract newMembers).size+(newMembers subtract oldMembers).size
        val sizes=components(particles.map { it.id },newPairs).map { it.size }
        metrics=CellMetrics(particles.size,bonds.size,sizes.size,sizes.maxOrNull()?:0,
            if(union.isEmpty()) 0f else changes*100f/union.size,formed,broken,inflow,out,replacements,
            energyIn,dissipation,storedEnergy,cycle)
        return snapshot()
    }
    private fun components(ids: List<Long>, pairs: Set<Long>): List<Set<Long>> {
        val adj=ids.associateWith { mutableSetOf<Long>() }.toMutableMap()
        pairs.forEach { packed ->
            val a=packed shr 32; val b=packed and 0xffffffffL
            if(a in adj && b in adj) { adj.getValue(a).add(b); adj.getValue(b).add(a) }
        }
        val seen=mutableSetOf<Long>(); val result=mutableListOf<Set<Long>>()
        ids.forEach { start -> if(seen.add(start)) {
            val stack=ArrayDeque<Long>(); val group=mutableSetOf<Long>(); stack.add(start)
            while(stack.isNotEmpty()) { val id=stack.removeLast(); group.add(id); adj[id].orEmpty().forEach { if(seen.add(it)) stack.add(it) } }
            result += group
        } }
        return result
    }
    private fun largestComponent(ids: List<Long>, pairs: Set<Long>) = components(ids,pairs).maxByOrNull { it.size } ?: emptySet()
    private fun key(a:Long,b:Long):Long { val lo=minOf(a,b); val hi=maxOf(a,b); return (lo shl 32) or (hi and 0xffffffffL) }
    private fun randomKind()=MatterKind.values()[random.nextInt(MatterKind.values().size)]
    private fun randomInside():CellPoint { val angle=random.nextFloat()*(Math.PI*2).toFloat(); val r=sqrt(random.nextFloat())*.82f; return CellPoint(kotlin.math.cos(angle)*r,kotlin.math.sin(angle)*r) }
    private fun randomBoundary():CellPoint { val a=random.nextFloat()*(Math.PI*2).toFloat(); return CellPoint(kotlin.math.cos(a)*.94f,kotlin.math.sin(a)*.94f) }
    private fun clampInside(p:CellPoint):CellPoint { val r=p.length(); return if(r<=.94f) p else p*(.94f/r) }
    private fun newParticle(pos:CellPoint,kind:MatterKind)=CellParticle(nextId++,kind,pos,0f,.5f+random.nextFloat()*.5f)
}