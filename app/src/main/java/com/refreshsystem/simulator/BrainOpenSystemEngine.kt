package com.refreshsystem.simulator

import kotlin.math.sqrt
import kotlin.random.Random

/**
 * Experimental abstract Open System model.
 *
 * Atoms/molecules are computational units, not a molecular-physics simulation.
 * Rates below are provisional simulation parameters, not claims of Refresh Theory.
 */
data class BrainPoint(
    val x: Float,
    val y: Float,
    val z: Float
) {
    operator fun plus(other: BrainPoint) = BrainPoint(x + other.x, y + other.y, z + other.z)
    operator fun minus(other: BrainPoint) = BrainPoint(x - other.x, y - other.y, z - other.z)
    operator fun times(scale: Float) = BrainPoint(x * scale, y * scale, z * scale)

    fun magnitude(): Float = sqrt(x * x + y * y + z * z)
}

enum class BrainSystemPhase {
    FORMING,
    SETTLING,
    REFRESHING
}

data class BrainUnit(
    val id: Long,
    val position: BrainPoint,
    val pattern: String,
    val isInside: Boolean = true
)

data class BrainConnection(
    val fromId: Long,
    val toId: Long
)

data class BrainPatternMeasurement(
    val patternId: String = "A",
    val memberCount: Int = 0,
    val membershipChangePercent: Float = 0f,
    val centroid: BrainPoint = BrainPoint(0f, 0f, 0f),
    val direction: BrainPoint = BrainPoint(0f, 0f, 0f),
    val displacement: Float = 0f,
    val enteredSystem: Int = 0,
    val exitedSystem: Int = 0,
    val transferredIntoPattern: Int = 0,
    val transferredOutOfPattern: Int = 0,
    val vibrationDistance: Float = 0f
)

data class BrainOpenSystemSnapshot(
    val phase: BrainSystemPhase,
    val formationProgress: Float,
    val settleSecondsRemaining: Float,
    val elapsedRefreshSeconds: Float,
    val units: List<BrainUnit>,
    val connections: List<BrainConnection>,
    val measurement: BrainPatternMeasurement,
    val speedMultiplier: Float
)

/**
 * A single tracked pattern (A) exists alongside untracked patterns (B and C).
 * Each refresh step evaluates every in-system unit. The independent event
 * probabilities are experimental controls and can be changed after testing.
 */
class BrainOpenSystemEngine(
    private val seed: Int = 42,
    private val targetUnitCount: Int =  90,
    private val formationDurationSeconds: Float = 8f,
    private val settleDurationSeconds: Float = 8f
) {
    companion object {
        private const val TRACKED_PATTERN = "A"
        private const val TRANSFER_RATE = 0.010f
        private const val EXIT_RATE = 0.020f
        private const val ENTRY_PATTERN_A_RATE = 0.34f
        private const val INTERNAL_REARRANGEMENT_RATE = 0.012f
    }

    private val random = Random(seed)
    private var nextId = 1L
    private var elapsedFormation = 0f
    private var elapsedSettle = 0f
    private var elapsedRefresh = 0f
    private var speedMultiplier = 1f
    private var phase = BrainSystemPhase.FORMING
    private val units = mutableListOf<BrainUnit>()
    private val connections = mutableListOf<BrainConnection>()
    private var previousCentroid = BrainPoint(0f, 0f, 0f)
    private var previousPatternMembers = emptySet<Long>()
    private var lastMeasurement = BrainPatternMeasurement()

    init {
        require(targetUnitCount >= 12) { "Brain model needs at least 12 units." }
        require(formationDurationSeconds > 0f)
        require(settleDurationSeconds >= 0f)
    }

    fun setSpeedMultiplier(value: Float) {
        speedMultiplier = value.coerceIn(1f, 4f)
    }

    fun increaseSpeed() {
        setSpeedMultiplier(speedMultiplier + 0.5f)
    }

    fun reset() {
        nextId = 1L
        elapsedFormation = 0f
        elapsedSettle = 0f
        elapsedRefresh = 0f
        speedMultiplier = 1f
        phase = BrainSystemPhase.FORMING
        units.clear()
        connections.clear()
        previousCentroid = BrainPoint(0f, 0f, 0f)
        previousPatternMembers = emptySet()
        lastMeasurement = BrainPatternMeasurement()
    }

    fun snapshot(): BrainOpenSystemSnapshot = BrainOpenSystemSnapshot(
        phase = phase,
        formationProgress = (elapsedFormation / formationDurationSeconds).coerceIn(0f, 1f),
        settleSecondsRemaining = (settleDurationSeconds - elapsedSettle).coerceAtLeast(0f),
        elapsedRefreshSeconds = elapsedRefresh,
        units = units.toList(),
        connections = connections.toList(),
        measurement = lastMeasurement,
        speedMultiplier = speedMultiplier
    )

    fun step(realDeltaSeconds: Float): BrainOpenSystemSnapshot {
        val dt = realDeltaSeconds.coerceIn(0f, 0.25f) * speedMultiplier
        when (phase) {
            BrainSystemPhase.FORMING -> advanceFormation(dt)
            BrainSystemPhase.SETTLING -> {
                elapsedSettle += dt
                if (elapsedSettle >= settleDurationSeconds) {
                    phase = BrainSystemPhase.REFRESHING
                    capturePatternBaseline()
                }
            }
            BrainSystemPhase.REFRESHING -> refresh(dt)
        }
        return snapshot()
    }

    private fun advanceFormation(dt: Float) {
        elapsedFormation = (elapsedFormation + dt).coerceAtMost(formationDurationSeconds)
        val progress = elapsedFormation / formationDurationSeconds
        val desiredCount = (targetUnitCount * progress).toInt().coerceIn(0, targetUnitCount)

        while (units.size < desiredCount) {
            val index = units.size
            val pattern = when {
                index % 4 == 0 -> "A"
                index % 4 == 1 -> "A"
                index % 4 == 2 -> "B"
                else -> "C"
            }
            val point = brainShapePoint(index, targetUnitCount, pattern)
            units += BrainUnit(nextId++, point, pattern)
            if (index > 0) {
                // Connect each new bindu to its nearest existing neighbours,
                // producing a filled network rather than a single circular chain.
                val neighbours = units.dropLast(1)
                    .sortedBy { distanceSquared(it.position, point) }
                    .take(3)
                neighbours.forEach { neighbour ->
                    connections += BrainConnection(neighbour.id, units[index].id)
                }
            }
        }

        if (elapsedFormation >= formationDurationSeconds && units.size == targetUnitCount) {
            phase = if (settleDurationSeconds == 0f) BrainSystemPhase.REFRESHING
            else BrainSystemPhase.SETTLING
            if (phase == BrainSystemPhase.REFRESHING) capturePatternBaseline()
        }
    }

    private fun refresh(dt: Float) {
        elapsedRefresh += dt
        var entered = 0
        var exited = 0
        var transferredIn = 0
        var transferredOut = 0
        var vibrationTotal = 0f

        // Every unit is examined in each refresh step; independent events may occur together.
        val updated = units.map { unit ->
            if (!unit.isInside) return@map unit

            var position = unit.position
            var pattern = unit.pattern

            // Every unit has a small continuous vibration on every refresh tick.
            val shift = randomVector(0.0018f)
            val candidate = position + shift
            position = keepInsideBrain(candidate, pattern)
            vibrationTotal += (position - unit.position).magnitude()

            if (random.nextFloat() < TRANSFER_RATE * dt * 60f) {
                val nextPattern = listOf("A", "B", "C").filter { it != pattern }.random(random)
                if (pattern == TRACKED_PATTERN) transferredOut++
                if (nextPattern == TRACKED_PATTERN) transferredIn++
                pattern = nextPattern
                // A transfer changes the unit's pattern region, not its identity.
                position = randomBrainPoint(nextPattern)
            }

            if (random.nextFloat() < EXIT_RATE * dt * 60f) {
                exited++
                return@map unit.copy(position = position, pattern = pattern, isInside = false)
            }
            unit.copy(position = position, pattern = pattern)
        }.toMutableList()

        // Internal rearrangement: exchange positions of two units in the same
        // pattern. Membership and pattern identity remain intact.
        val patternGroups = updated.filter { it.isInside }.groupBy { it.pattern }
        patternGroups.values.forEach { group ->
            if (group.size > 1 && random.nextFloat() < INTERNAL_REARRANGEMENT_RATE * dt * 60f) {
                val firstIndex = updated.indexOfFirst { it.id == group[0].id }
                val secondIndex = updated.indexOfFirst { it.id == group[1].id }
                if (firstIndex >= 0 && secondIndex >= 0) {
                    val first = updated[firstIndex]
                    val second = updated[secondIndex]
                    updated[firstIndex] = first.copy(position = second.position)
                    updated[secondIndex] = second.copy(position = first.position)
                }
            }
        }

        // Each system exit is paired with a new entrant in the same refresh step.
        repeat(exited) {
            val newPattern = if (random.nextFloat() < ENTRY_PATTERN_A_RATE) "A"
            else if (random.nextBoolean()) "B" else "C"
            updated += BrainUnit(nextId++, randomBrainPoint(newPattern), newPattern)
            entered++
        }

        val activeIds = updated.filter { it.isInside }.map { it.id }.toSet()
        connections.removeAll { it.fromId !in activeIds || it.toId !in activeIds }

        units.clear()
        units += updated.filter { it.isInside }

        // Rebuild a connected backbone after every exchange. Then add local
        // nearest-neighbour links to retain a dense network without orphan clusters.
        rebuildConnections()

        val currentMembers = units.filter { it.pattern == TRACKED_PATTERN }
        val currentIds = currentMembers.map { it.id }.toSet()
        val centroid = centroidOf(currentMembers.map { it.position })
        val direction = centroid - previousCentroid
        val displacement = direction.magnitude()
        val unionSize = (currentIds + previousPatternMembers).size
        val changed = (currentIds - previousPatternMembers).size +
            (previousPatternMembers - currentIds).size
        val changePercent = if (unionSize == 0) 0f else changed * 100f / unionSize

        lastMeasurement = BrainPatternMeasurement(
            patternId = TRACKED_PATTERN,
            memberCount = currentMembers.size,
            membershipChangePercent = changePercent,
            centroid = centroid,
            direction = direction,
            displacement = displacement,
            enteredSystem = entered,
            exitedSystem = exited,
            transferredIntoPattern = transferredIn,
            transferredOutOfPattern = transferredOut,
            vibrationDistance = vibrationTotal
        )
        previousCentroid = centroid
        previousPatternMembers = currentIds
    }

    private fun rebuildConnections() {
        connections.clear()
        val ordered = units.sortedBy { it.id }
        for (index in 1 until ordered.size) {
            connections += BrainConnection(ordered[index - 1].id, ordered[index].id)
        }
        ordered.forEach { unit ->
            ordered.asSequence()
                .filter { it.id != unit.id && it.pattern == unit.pattern }
                .sortedBy { distanceSquared(it.position, unit.position) }
                .take(3)
                .forEach { neighbour ->
                    val low = minOf(unit.id, neighbour.id)
                    val high = maxOf(unit.id, neighbour.id)
                    if (connections.none { it.fromId == low && it.toId == high || it.fromId == high && it.toId == low }) {
                        connections += BrainConnection(low, high)
                    }
                }
        }
    }

    private fun capturePatternBaseline() {
        val members = units.filter { it.pattern == TRACKED_PATTERN }
        previousCentroid = centroidOf(members.map { it.position })
        previousPatternMembers = members.map { it.id }.toSet()
    }

    private fun centroidOf(points: List<BrainPoint>): BrainPoint {
        if (points.isEmpty()) return BrainPoint(0f, 0f, 0f)
        val sum = points.fold(BrainPoint(0f, 0f, 0f)) { acc, point -> acc + point }
        return sum * (1f / points.size)
    }

    private fun randomVector(maxMagnitude: Float) = BrainPoint(
        (random.nextFloat() * 2f - 1f) * maxMagnitude,
        (random.nextFloat() * 2f - 1f) * maxMagnitude,
        (random.nextFloat() * 2f - 1f) * maxMagnitude
    )

    private fun randomBrainPoint(pattern: String): BrainPoint {
        val index = random.nextInt(targetUnitCount)
        return brainShapePoint(index, targetUnitCount, pattern) + randomVector(0.008f)
    }

    private fun keepInsideBrain(point: BrainPoint, pattern: String): BrainPoint {
        val side = if (pattern == "A") -1f else 1f
        val xMin = if (pattern == "A") -0.62f else 0.045f
        val xMax = if (pattern == "A") -0.045f else 0.62f
        return BrainPoint(
            point.x.coerceIn(xMin, xMax),
            point.y.coerceIn(-0.56f, 0.60f),
            point.z.coerceIn(-0.08f, 0.08f)
        )
    }

    private fun distanceSquared(a: BrainPoint, b: BrainPoint): Float {
        val dx = a.x - b.x
        val dy = a.y - b.y
        val dz = a.z - b.z
        return dx * dx + dy * dy + dz * dz
    }

    private fun brainShapePoint(index: Int, count: Int, pattern: String): BrainPoint {
        // Two recognizable hemispheres with a central cleft and rounded frontal/occipital lobes.
        // Pattern A occupies the left hemisphere for clear single-pattern observation;
        // B and C share the right hemisphere as untracked patterns.
        val side = if (pattern == "A") -1f else 1f
        val y = (random.nextFloat() * 2f - 1f) * 0.58f
        val vertical = ((y + 0.58f) / 1.16f).coerceIn(0f, 1f)
        val lobeWidth = kotlin.math.sqrt(kotlin.math.sin(vertical * Math.PI).coerceAtLeast(0.0)).toFloat()
        val widest = 0.62f * lobeWidth
        val localX = 0.055f + random.nextFloat() * (widest - 0.055f).coerceAtLeast(0f)
        val x = side * localX
        val z = (random.nextFloat() - 0.5f) * 0.06f
        return BrainPoint(x, y + 0.02f, z)
    }
}
