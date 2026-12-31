package xyz.nietongxue.cfood.domain.path

import xyz.nietongxue.cfood.domain.location.Position
import xyz.nietongxue.cfood.domain.map.GameMap
import kotlin.math.abs
import kotlin.math.sqrt

/**
 * 点
 */
data class Point(val x: Int, val y: Int)

/**
 * 寻路配置
 */
class Config {
    var allowDiagonal: Boolean = true // 是否允许斜角
    var heuristic: Heuristic = Heuristic.MANHATTAN // 距离算法
}

/**
 * 启发式算法
 */
sealed class Heuristic {
    abstract fun calc(x1: Int, y1: Int, x2: Int, y2: Int): Int

    /**
     * 曼哈顿距离
     */
    object MANHATTAN : Heuristic() {
        override fun calc(x1: Int, y1: Int, x2: Int, y2: Int): Int {
            return abs(x1 - x2) + abs(y1 - y2)
        }
    }

    /**
     * 欧几里得距离
     */
    object EUCLIDEAN : Heuristic() {
        override fun calc(x1: Int, y1: Int, x2: Int, y2: Int): Int {
            val dx = (x1 - x2).toDouble()
            val dy = (y1 - y2).toDouble()
            return sqrt(dx * dx + dy * dy).toInt()
        }
    }
}

/**
 * 路径节点
 */
internal open class PathNode(val x: Int, val y: Int) : Comparable<PathNode> {
    var g: Int = 0
    var h: Int = 0
    var parent: PathNode? = null

    fun f(): Int = g + h

    override fun compareTo(other: PathNode): Int = this.f().compareTo(other.f())

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is PathNode) return false
        return x == other.x && y == other.y
    }

    override fun hashCode(): Int = 31 * x + y
}

/**
 * A* 路径查找器
 */
class PathFinder(val map: GameMap, val config: Config = Config()) {
    /** 路径缓存，键为起点和终点 */
    //TODO，家具变化的时候，缓存需要清空
    //TODO，很多地方 new PathFinder，需要搞成是world 单例的。
    private val pathCache = mutableMapOf<Pair<Position, Position>, List<Position>>()


    fun findPath(start: Position, end: Position): List<Position> {
        return pathCache.getOrPut(start to end) {
            findPath(start.x, start.y, end.x, end.y).map { Point(it.x, it.y) }
                .map { Position(it.x, it.y) }
        }
    }

    fun findPath(start: Position, ends: Collection<Position>): List<Position> {
        return ends.map { findPath(start, it) }.filter { it.isNotEmpty() }.minBy { it.size }
    }

    fun pathDistance(start: Position, end: Position): Int {
        return findPath(start, end).size.let {
            when (it) {
                0 -> Int.MAX_VALUE
                else -> it - 1 //path size = 1， 两点相同。
            }
        }
    }


    fun findPath(startX: Int, startY: Int, endX: Int, endY: Int): List<Point> {
        if (!map.isWalkable(endX, endY)) {
            return listOf()
        }

        val openList = mutableListOf<PathNode>()
        val closedSet = mutableSetOf<PathNode>()

        val start = PathNode(startX, startY)
        start.g = 0
        start.h = config.heuristic.calc(startX, startY, endX, endY)
        openList.add(start)

        val dirs = if (config.allowDiagonal) DIAGONAL_DIRS else STRAIGHT_DIRS

        while (openList.isNotEmpty()) {
            openList.sortBy { it.f() }
            val current = openList.removeAt(0)

            if (current.x == endX && current.y == endY) {
                return buildPath(current)
            }

            closedSet.add(current)

            for (d in dirs) {
                val nx = current.x + d[0]
                val ny = current.y + d[1]

                if (!map.isWalkable(nx, ny)) continue

                val neighbor = PathNode(nx, ny)
                if (closedSet.contains(neighbor)) continue

                val tentativeG = current.g + map.getCost(nx, ny)

                val existing = openList.find { it == neighbor }
                if (existing == null || tentativeG < existing.g) {
                    neighbor.g = tentativeG
                    neighbor.h = config.heuristic.calc(nx, ny, endX, endY)
                    neighbor.parent = current

                    if (existing == null) {
                        openList.add(neighbor)
                    }
                }
            }
        }
        return listOf()
    }

    private fun buildPath(node: PathNode?): List<Point> {
        var node = node
        val path = mutableListOf<Point>()
        while (node != null) {
            path.add(0, Point(node.x, node.y))
            node = node.parent
        }
        return path
    }

    companion object {
        private val STRAIGHT_DIRS = arrayOf(
            intArrayOf(-1, 0), intArrayOf(1, 0), intArrayOf(0, -1), intArrayOf(0, 1)
        )

        private val DIAGONAL_DIRS = arrayOf<IntArray>(
            intArrayOf(-1, 0), intArrayOf(1, 0), intArrayOf(0, -1), intArrayOf(0, 1),
            intArrayOf(-1, -1), intArrayOf(-1, 1), intArrayOf(1, -1), intArrayOf(1, 1)
        )
    }
}
