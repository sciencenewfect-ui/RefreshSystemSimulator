package com.refreshsystem.simulator

import kotlin.math.abs
import kotlin.math.sqrt

/** Raw measured values paired with the Open System state at the same observation time. */
data class WorldObservation(
    val brightness: Float,
    val visualChange: Float,
    val soundLevel: Float,
    val openParticleCount: Float,
    val openWidth: Float,
    val openHeight: Float,
    val openCenterX: Float,
    val openCenterY: Float,
    val openRefreshPercent: Float
)

data class InternalWorldTrace(
    val id: Long,
    val observation: WorldObservation,
    val strength: Float,
    val age: Int
)

data class InternalWorldLink(val fromId: Long, val toId: Long, val similarity: Float)

data class InternalWorldSnapshot(
    val traces: List<InternalWorldTrace> = emptyList(),
    val links: List<InternalWorldLink> = emptyList(),
    val observations: Long = 0,
    val meanSimilarity: Float = 0f,
    val organizationContinuity: Float = 0f,
    val openWorldCoupling: Float = 0f
)

/**
 * Exploratory, data-driven internal organization.
 * It stores measured observation states and links recurring similar states.
 * No target geometry, semantic labels, or desired pattern is imposed.
 */
class InternalWorldEngine(private val maxTraces: Int = 180) {
    private val traces = mutableListOf<InternalWorldTrace>()
    private val links = mutableListOf<InternalWorldLink>()
    private var nextId = 1L
    private var observations = 0L
    private var similaritySum = 0f
    private var similarityCount = 0L
    private var lastCoupling = 0f

    @Synchronized
    fun observe(value: WorldObservation): InternalWorldSnapshot {
        observations++
        // Gradual decay allows old information to lose influence without a fixed
        // lifetime or a forced deletion order.
        for (i in traces.indices) {
            val t = traces[i]
            traces[i] = t.copy(strength = (t.strength * .997f).coerceAtLeast(0f), age = t.age + 1)
        }
        for (i in links.indices) {
            val l = links[i]
            links[i] = l.copy(similarity = (l.similarity * .999f).coerceAtLeast(0f))
        }

        val candidates = traces.map { it.id to similarity(it.observation, value) }
            .sortedByDescending { it.second }
        val best = candidates.firstOrNull()
        if (best != null) {
            similaritySum += best.second
            similarityCount++
            lastCoupling = coupling(value, traces.first { it.id == best.first }.observation)
        } else {
            lastCoupling = 0f
        }

        val fresh = InternalWorldTrace(nextId++, value, 1f, 0)
        traces += fresh
        // Repeatedly co-occurring states become connected; connection weights
        // come from measured similarity rather than a predefined shape.
        candidates.take(8).filter { it.second >= .72f }.forEach { (id, score) ->
            val existing = links.indexOfFirst { (it.fromId == id && it.toId == fresh.id) || (it.fromId == fresh.id && it.toId == id) }
            if (existing < 0) links += InternalWorldLink(id, fresh.id, score)
            else links[existing] = links[existing].copy(similarity = (links[existing].similarity + score).coerceAtMost(1f))
        }

        while (traces.size > maxTraces) {
            val removed = traces.minByOrNull { it.strength } ?: break
            traces.remove(removed)
            links.removeAll { it.fromId == removed.id || it.toId == removed.id }
        }
        val mean = if (similarityCount == 0L) 0f else similaritySum / similarityCount
        val continuity = if (traces.size < 2) 0f else links.size.toFloat() / (traces.size * 2f).coerceAtLeast(1f)
        return InternalWorldSnapshot(traces.toList(), links.toList(), observations, mean, continuity, lastCoupling)
    }

    @Synchronized fun snapshot(): InternalWorldSnapshot {
        val mean = if (similarityCount == 0L) 0f else similaritySum / similarityCount
        val continuity = if (traces.size < 2) 0f else links.size.toFloat() / (traces.size * 2f).coerceAtLeast(1f)
        return InternalWorldSnapshot(traces.toList(), links.toList(), observations, mean, continuity, lastCoupling)
    }

    private fun similarity(a: WorldObservation, b: WorldObservation): Float {
        val x = floatArrayOf(a.brightness, a.visualChange, a.soundLevel,
            a.openParticleCount / 300f, a.openWidth / 2f, a.openHeight / 2f,
            (a.openCenterX + 1f) / 2f, (a.openCenterY + 1f) / 2f, a.openRefreshPercent / 100f)
        val y = floatArrayOf(b.brightness, b.visualChange, b.soundLevel,
            b.openParticleCount / 300f, b.openWidth / 2f, b.openHeight / 2f,
            (b.openCenterX + 1f) / 2f, (b.openCenterY + 1f) / 2f, b.openRefreshPercent / 100f)
        var squared = 0f
        for (i in x.indices) squared += (x[i] - y[i]) * (x[i] - y[i])
        return (1f - sqrt(squared / x.size) * 2.2f).coerceIn(0f, 1f)
    }

    private fun coupling(a: WorldObservation, b: WorldObservation): Float {
        val externalChange = abs(a.brightness - b.brightness) + abs(a.visualChange - b.visualChange) + abs(a.soundLevel - b.soundLevel)
        val internalChange = abs(a.openWidth - b.openWidth) + abs(a.openHeight - b.openHeight) +
            abs(a.openCenterX - b.openCenterX) + abs(a.openCenterY - b.openCenterY)
        return (1f - abs(externalChange - internalChange).coerceAtMost(1f)).coerceIn(0f, 1f)
    }
}
