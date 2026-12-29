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
data class SignalCorrelation(
    val sampleCount: Int = 0,
    val visualVsRearrangement: Float? = null,
    val soundVsRearrangement: Float? = null,
    val visualVsTopologyRenewal: Float? = null,
    val soundVsTopologyRenewal: Float? = null
)

data class InternalWorldSnapshot(
    val samples: List<WorldObservation> = emptyList(),
    val observations: Long = 0,
    val latest: WorldObservation? = null,
    val correlation: SignalCorrelation = SignalCorrelation()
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

    private fun buildSnapshot(): InternalWorldSnapshot {
        val recorded = samples.toList()
        fun correlation(x: List<Float>, y: List<Float>): Float? {
            if (x.size != y.size || x.size < 3) return null
            val mx = x.average()
            val my = y.average()
            var numerator = 0.0
            var xx = 0.0
            var yy = 0.0
            for (i in x.indices) {
                val dx = x[i] - mx
                val dy = y[i] - my
                numerator += dx * dy
                xx += dx * dx
                yy += dy * dy
            }
            val denominator = kotlin.math.sqrt(xx * yy)
            return if (denominator <= 1e-12) null else (numerator / denominator).toFloat().coerceIn(-1f, 1f)
        }
        // Measure connection turnover directly between consecutive recorded
        // snapshots. A per-frame link-event percentage can remain zero when
        // exchanges preserve the same edges, even though particle identities
        // and their relationships may have changed between sensor samples.
        // This snapshot-to-snapshot metric is an observational proxy only.
        fun connectionTurnover(previous: WorldObservation, current: WorldObservation): Float {
            fun edgeKey(link: OpenLink): Pair<Long, Long> =
                if (link.a <= link.b) link.a to link.b else link.b to link.a
            val before = previous.connectionState.map(::edgeKey).toSet()
            val after = current.connectionState.map(::edgeKey).toSet()
            val union = before union after
            if (union.isEmpty()) return 0f
            val changed = (before - after).size + (after - before).size
            return changed.toFloat() * 100f / union.size.toFloat()
        }
        val topologyChanges = recorded.mapIndexed { index, sample ->
            if (index == 0) 0f else connectionTurnover(recorded[index - 1], sample)
        }
        val relation = SignalCorrelation(
            sampleCount = recorded.size,
            visualVsRearrangement = correlation(recorded.map { it.visualChange }, recorded.map { it.internalRearrangement }),
            soundVsRearrangement = correlation(recorded.map { it.soundLevel }, recorded.map { it.internalRearrangement }),
            visualVsTopologyRenewal = correlation(recorded.map { it.visualChange }, topologyChanges),
            soundVsTopologyRenewal = correlation(recorded.map { it.soundLevel }, topologyChanges)
        )
        return InternalWorldSnapshot(
            samples = recorded,
            observations = totalObservations,
            latest = recorded.lastOrNull(),
            correlation = relation
        )
    }
}
