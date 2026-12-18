package com.refreshsystem.simulator

import kotlin.math.sqrt
import kotlin.random.Random

/**
 * Abstract computational experiment, not a physical atom/molecule simulator.
 * Pattern membership is inferred from current spatial relationships on every
 * refresh step. No pattern is forced to persist or to disappear.
 */
data class BrainPoint(val x: Float, val y: Float, val z: Float) {
    operator fun plus(other: BrainPoint) = BrainPoint(x + other.x, y + other.y, z + other.z)
    operator fun minus(other: BrainPoint) = BrainPoint(x - other.x, y - other.y, z - other.z)
    operator fun times(scale: Float) = BrainPoint(x * scale, y * scale, z * scale)
    fun magnitude(): Float = sqrt(x * x + y * y + z * z)
}

enum class BrainSystemPhase { FORMING, SETTLING, REFRESHING }

data class BrainUnit(
    val id: Long,
    val position: BrainPoint,
    val pattern: String,
    val isInside: Boolean = true
)

data class BrainConnection(val fromId: Long, val toId: Long)

data class BrainPatternMeasurement(
    val patternId: String = "P1",
    val memberCount: Int = 0,
    val membershipChangePercent: Float = 0f,
    val centroid: BrainPoint = BrainPoint(0f, 0f, 0f),
    val direction: BrainPoint = BrainPoint(0f, 0f, 0f),
    val displacement: Float = 0f,
    val enteredSystem: Int = 0,
    val exitedSystem: Int = 0,
    val transferredIntoPattern: Int = 0,
    val transferredOutOfPattern: Int = 0,
    val vibrationDistance: Float = 0f,
    val refreshCycle: Long = 0L,
    val systemUpdatedTogether: Boolean = false
)

data class BrainOpenSystemSnapshot(
    val phase: BrainSystemPhase,
    val formationProgress: Float,
    val settleSecondsRemaining: Float,
    val elapsedRefreshSeconds: Float,
    val refreshCycle: Long,
    val units: List<BrainUnit>,
    val connections: List<BrainConnection>,
    val measurement: BrainPatternMeasurement,
    val speedMultiplier: Float
)

class BrainOpenSystemEngine(
    private val seed: Int = 42,
    private val targetUnitCount: Int = 90,
    private val formationDurationSeconds: Float = 8f,
    private val settleDurationSeconds: Float = 8f
) {
    companion object {
        // Provisional numerical settings for an abstract experiment only.
        private const val NEIGHBOUR_DISTANCE_SQUARED = 0.0324f
        private const val EXIT_PROBABILITY_PER_SECOND = 0.12f
        private const val RELOCATION_PROBABILITY_PER_SECOND = 0.35f
    }

    private val random = Random(seed)
    private var nextId = 1L
    private var elapsedFormation = 0f
    private var elapsedSettle = 0f
    private var elapsedRefresh = 0f
    private var refreshCycle = 0L
    private var speedMultiplier = 1f
    private var phase = BrainSystemPhase.FORMING
    private val units = mutableListOf<BrainUnit>()
    private val connections = mutableListOf<BrainConnection>()
    private var previousCentroid = BrainPoint(0f, 0f, 0f)
    private var previousPatternMembers = emptySet<Long>()
    private var trackedPatternId = "P1"
    private var lastMeasurement = BrainPatternMeasurement()

    init {
        require(targetUnitCount >= 12)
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
        refreshCycle = 0L
        speedMultiplier = 1f
        phase = BrainSystemPhase.FORMING
        units.clear()
        connections.clear()
        previousCentroid = BrainPoint(0f, 0f, 0f)
        previousPatternMembers = emptySet()
        trackedPatternId = "P1"
        lastMeasurement = BrainPatternMeasurement()
    }

    fun snapshot() = BrainOpenSystemSnapshot(
        phase = phase,
        formationProgress = (elapsedFormation / formationDurationSeconds).coerceIn(0f, 1f),
        settleSecondsRemaining = (settleDurationSeconds - elapsedSettle).coerceAtLeast(0f),
        elapsedRefreshSeconds = elapsedRefresh,
        refreshCycle = refreshCycle,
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
                    detectNaturalPatterns()
                    capturePatternBaseline()
                }
            }
            BrainSystemPhase.REFRESHING -> refresh(dt)
        }
        return snapshot()
    }

    private fun advanceFormation(dt: Float) {
        elapsedFormation = (elapsedFormation + dt).coerceAtMost(formationDurationSeconds)
        val count = (targetUnitCount * elapsedFormation / formationDurationSeconds)
            .toInt().coerceIn(0, targetUnitCount)
        while (units.size < count) {
            val point = brainShapePoint(units.size)
            units += BrainUnit(nextId++, point, "Unclassified")
            detectNaturalPatterns()
        }
        if (elapsedFormation >= formationDurationSeconds && units.size == targetUnitCount) {
            phase = if (settleDurationSeconds == 0f) BrainSystemPhase.REFRESHING else BrainSystemPhase.SETTLING
            if (phase == BrainSystemPhase.REFRESHING) {
                detectNaturalPatterns()
                capturePatternBaseline()
            }
        }
    }

    private fun refresh(dt: Float) {
        elapsedRefresh += dt
        refreshCycle++
        var entered = 0
        var exited = 0
        var vibrationTotal = 0f
        val exitChance = (EXIT_PROBABILITY_PER_SECOND * dt).coerceIn(0f, 1f)
        val relocationChance = (RELOCATION_PROBABILITY_PER_SECOND * dt).coerceIn(0f, 1f)

        // Synchronous refresh: calculate the next state for EVERY current unit from the same previous snapshot.
        val previousFrame = units.toList()
        val survivors = mutableListOf<BrainUnit>()
        previousFrame.forEach { unit ->
            var position = keepInsideBrain(unit.position + randomVector(0.0022f))
            vibrationTotal += (position - unit.position).magnitude()

            if (random.nextFloat() < relocationChance) {
                position = randomBrainPoint()
            }

            if (random.nextFloat() < exitChance) {
                exited++
            } else {
                survivors += unit.copy(position = position, pattern = "Unclassified")
            }
        }

        // One replacement enters during the same simulation step for each exit.
        repeat(exited) {
            survivors += BrainUnit(nextId++, randomBrainPoint(), "Unclassified")
            entered++
        }

        units.clear()
        units += survivors
        detectNaturalPatterns()

        val currentMembers = units.filter { it.pattern == trackedPatternId }
        val currentIds = currentMembers.map { it.id }.toSet()
        val enteredPattern = (currentIds - previousPatternMembers).size
        val leftPattern = (previousPatternMembers - currentIds).size
        val centroid = centroidOf(currentMembers.map { it.position })
        val direction = centroid - previousCentroid
        val unionSize = (currentIds + previousPatternMembers).size
        val changed = enteredPattern + leftPattern
        val changePercent = if (unionSize == 0) 0f else changed * 100f / unionSize

        lastMeasurement = BrainPatternMeasurement(
            patternId = trackedPatternId,
            memberCount = currentMembers.size,
            membershipChangePercent = changePercent,
            centroid = centroid,
            direction = direction,
            displacement = direction.magnitude(),
            enteredSystem = entered,
            exitedSystem = exited,
            transferredIntoPattern = enteredPattern,
            transferredOutOfPattern = leftPattern,
            vibrationDistance = vibrationTotal,
            refreshCycle = refreshCycle,
            systemUpdatedTogether = true
        )
        previousCentroid = centroid
        previousPatternMembers = currentIds
    }

    /**
     * A pattern is a connected component in the current proximity graph.
     * This is an observable definition for this experiment, not a theory axiom.
     * No artificial backbone or pattern-preservation constraint is added.
     */
    private fun detectNaturalPatterns() {
        connections.clear()
        val n = units.size
        val adjacency = Array(n) { mutableListOf<Int>() }
        for (i in 0 until n) {
            for (j in i + 1 until n) {
                if (distanceSquared(units[i].position, units[j].position) <= NEIGHBOUR_DISTANCE_SQUARED) {
                    adjacency[i].add(j)
                    adjacency[j].add(i)
                    connections += BrainConnection(units[i].id, units[j].id)
                }
            }
        }

        val visited = BooleanArray(n)
        val components = mutableListOf<List<Int>>()
        for (start in 0 until n) {
            if (visited[start]) continue
            val queue = ArrayDeque<Int>()
            val component = mutableListOf<Int>()
            queue.add(start)
            visited[start] = true
            while (queue.isNotEmpty()) {
                val current = queue.removeFirst()
                component += current
                adjacency[current].forEach { next ->
                    if (!visited[next]) {
                        visited[next] = true
                        queue.add(next)
                    }
                }
            }
            components += component
        }

        val previousIds = previousPatternMembers
        val selected = components.maxByOrNull { component ->
            component.count { units[it].id in previousIds } * 10000 + component.size
        }
        components.forEachIndexed { index, component ->
            val label = "P${index + 1}"
            component.forEach { unitIndex ->
                units[unitIndex] = units[unitIndex].copy(pattern = label)
            }
        }
        if (selected != null) {
            trackedPatternId = "P${components.indexOf(selected) + 1}"
        } else if (components.isEmpty()) {
            trackedPatternId = "P1"
        }
    }

    private fun capturePatternBaseline() {
        detectNaturalPatterns()
        val largest = units.groupBy { it.pattern }.maxByOrNull { it.value.size }
        if (largest != null) trackedPatternId = largest.key
        val members = units.filter { it.pattern == trackedPatternId }
        previousCentroid = centroidOf(members.map { it.position })
        previousPatternMembers = members.map { it.id }.toSet()
    }

    private fun centroidOf(points: List<BrainPoint>): BrainPoint {
        if (points.isEmpty()) return BrainPoint(0f, 0f, 0f)
        val sum = points.fold(BrainPoint(0f, 0f, 0f)) { acc, point -> acc + point }
        return sum * (1f / points.size)
    }

    private fun randomVector(max: Float) = BrainPoint(
        (random.nextFloat() * 2f - 1f) * max,
        (random.nextFloat() * 2f - 1f) * max,
        (random.nextFloat() * 2f - 1f) * max
    )

    private fun randomBrainPoint(): BrainPoint = brainShapePoint(random.nextInt(targetUnitCount))

    private fun keepInsideBrain(point: BrainPoint) = BrainPoint(
        point.x.coerceIn(-0.62f, 0.62f),
        point.y.coerceIn(-0.56f, 0.60f),
        point.z.coerceIn(-0.08f, 0.08f)
    )

    private fun distanceSquared(a: BrainPoint, b: BrainPoint): Float {
        val dx = a.x - b.x
        val dy = a.y - b.y
        val dz = a.z - b.z
        return dx * dx + dy * dy + dz * dz
    }

    private fun brainShapePoint(index: Int): BrainPoint {
        // Initial brain-shaped display envelope only; it does not impose a pattern.
        val side = if (index % 2 == 0) -1f else 1f
        val y = (random.nextFloat() * 2f - 1f) * 0.58f
        val vertical = ((y + 0.58f) / 1.16f).coerceIn(0f, 1f)
        val width = sqrt(kotlin.math.sin(vertical * Math.PI).coerceAtLeast(0.0)).toFloat() * 0.62f
        val x = side * random.nextFloat() * width
        val z = (random.nextFloat() - 0.5f) * 0.06f
        return BrainPoint(x, y + 0.02f, z)
    }
}
