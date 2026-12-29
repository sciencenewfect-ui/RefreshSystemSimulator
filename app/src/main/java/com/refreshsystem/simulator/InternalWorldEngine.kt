package com.refreshsystem.simulator

/**
 * Time-matched neutral sensor and Open System measurements.
 *
 * These values are observations only. They are not interpreted as an
 * Internal World, and this recorder does not create links, clusters,
 * similarity scores, decay, or organization thresholds.
 */
data class WorldObservation(
    val brightness: Float,
    val visualChange: Float,
    val soundLevel: Float,
    val openParticleCount: Float,
    val openWidth: Float,
    val openHeight: Float,
    val openCenterX: Float,
    val openCenterY: Float,
    val openRefreshPercent: Float,
    val timestampNanos: Long,
    val openLinks: Int,
    val internalRearrangement: Float,
    val topologyRenewalPercent: Float,
    val particleState: List<OpenParticle>,
    val connectionState: List<OpenLink>
)

/** A bounded, in-memory observation log for the current experiment session. */
data class InternalWorldSnapshot(
    val samples: List<WorldObservation> = emptyList(),
    val observations: Long = 0,
    val latest: WorldObservation? = null
)

/**
 * Neutral observation recorder.
 *
 * The class name is retained to avoid breaking the existing screen wiring,
 * but it does not simulate or claim to create an Internal World.
 */
class InternalWorldEngine(private val maxSamples: Int = 1200) {
    private val samples = ArrayDeque<WorldObservation>()
    private var totalObservations = 0L

    init {
        require(maxSamples > 0) { "maxSamples must be greater than zero" }
    }

    @Synchronized
    fun observe(value: WorldObservation): InternalWorldSnapshot {
        samples.addLast(value)
        totalObservations++
        while (samples.size > maxSamples) samples.removeFirst()
        return buildSnapshot()
    }

    @Synchronized
    fun snapshot(): InternalWorldSnapshot = buildSnapshot()

    @Synchronized
    fun clear(): InternalWorldSnapshot {
        samples.clear()
        totalObservations = 0L
        return buildSnapshot()
    }

    private fun buildSnapshot() = InternalWorldSnapshot(
        samples = samples.toList(),
        observations = totalObservations,
        latest = samples.lastOrNull()
    )
}
