package com.refreshsystem.simulator

import kotlin.math.sqrt

/** Sensor measurements and the Open System state sampled at the same moment. */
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
    val externalRepeatSimilarity: Float = 0f,
    val openSystemRepeatSimilarity: Float = 0f,
    val jointRepeatSimilarity: Float = 0f
)

/**
 * Exploratory internal organization. Similar past observations are linked,
 * while external-sensor and Open-System feature similarity are measured
 * separately. These are descriptive similarities, not causal coupling.
 */
class InternalWorldEngine(private val maxTraces: Int = 180) {
    private val traces = mutableListOf<InternalWorldTrace>()
    private val links = mutableListOf<InternalWorldLink>()
    private var nextId = 1L
    private var observations = 0L
    private var jointSum = 0f
    private var externalSum = 0f
    private var openSum = 0f
    private var comparisonCount = 0L

    @Synchronized
    fun observe(value: WorldObservation): InternalWorldSnapshot {
        observations++
        for (i in traces.indices) {
            val t = traces[i]
            traces[i] = t.copy(strength = (t.strength * .997f).coerceAtLeast(0f), age = t.age + 1)
        }
        for (i in links.indices) {
            val l = links[i]
            links[i] = l.copy(similarity = (l.similarity * .999f).coerceAtLeast(0f))
        }

        val candidates = traces.map { trace ->
            Triple(trace.id, externalSimilarity(trace.observation, value),
                openSimilarity(trace.observation, value))
        }.map { (id, ext, open) -> Triple(id, ext, open) to (ext * .5f + open * .5f) }
            .sortedByDescending { it.second }

        val best = candidates.firstOrNull()
        if (best != null) {
            externalSum += best.first.second
            openSum += best.first.third
            jointSum += best.second
            comparisonCount++
        }

        val fresh = InternalWorldTrace(nextId++, value, 1f, 0)
        traces += fresh
        candidates.take(8).filter { it.second >= .72f }.forEach { (candidate, score) ->
            val id = candidate.first
            val existing = links.indexOfFirst {
                (it.fromId == id && it.toId == fresh.id) ||
                    (it.fromId == fresh.id && it.toId == id)
            }
            if (existing < 0) links += InternalWorldLink(id, fresh.id, score)
            else links[existing] = links[existing].copy(
                similarity = (links[existing].similarity + score).coerceAtMost(1f)
            )
        }

        while (traces.size > maxTraces) {
            val removed = traces.minByOrNull { it.strength } ?: break
            traces.remove(removed)
            links.removeAll { it.fromId == removed.id || it.toId == removed.id }
        }
        return buildSnapshot()
    }

    @Synchronized
    fun snapshot(): InternalWorldSnapshot = buildSnapshot()

    private fun buildSnapshot(): InternalWorldSnapshot {
        val continuity = if (traces.size < 2) 0f
            else links.size.toFloat() / (traces.size * 2f).coerceAtLeast(1f)
        val divisor = comparisonCount.coerceAtLeast(1L).toFloat()
        return InternalWorldSnapshot(
            traces.toList(), links.toList(), observations,
            jointSum / divisor, continuity,
            externalSum / divisor, openSum / divisor, jointSum / divisor
        )
    }

    private fun externalSimilarity(a: WorldObservation, b: WorldObservation): Float {
        val x = floatArrayOf(a.brightness, a.visualChange, a.soundLevel)
        val y = floatArrayOf(b.brightness, b.visualChange, b.soundLevel)
        return distanceSimilarity(x, y, 1.0f)
    }

    private fun openSimilarity(a: WorldObservation, b: WorldObservation): Float {
        val x = floatArrayOf(
            a.openParticleCount / 300f, a.openWidth / 2f, a.openHeight / 2f,
            (a.openCenterX + 1f) / 2f, (a.openCenterY + 1f) / 2f,
            a.openRefreshPercent / 100f
        )
        val y = floatArrayOf(
            b.openParticleCount / 300f, b.openWidth / 2f, b.openHeight / 2f,
            (b.openCenterX + 1f) / 2f, (b.openCenterY + 1f) / 2f,
            b.openRefreshPercent / 100f
        )
        return distanceSimilarity(x, y, 2.2f)
    }

    private fun distanceSimilarity(a: FloatArray, b: FloatArray, scale: Float): Float {
        var squared = 0f
        for (i in a.indices) squared += (a[i] - b[i]) * (a[i] - b[i])
        return (1f - sqrt(squared / a.size) * scale).coerceIn(0f, 1f)
    }
}
