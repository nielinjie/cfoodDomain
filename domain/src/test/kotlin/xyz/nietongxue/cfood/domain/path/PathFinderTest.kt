package xyz.nietongxue.cfood.domain.path

import xyz.nietongxue.cfood.domain.location.Position
import xyz.nietongxue.cfood.domain.map.GameMap
import xyz.nietongxue.cfood.domain.map.SimpleMap
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * PathFinder 测试类
 */
class PathFinderTest {

    /**
     * 测试1：基本路径查找 - 应该能找到路径
     */
    @Test
    fun testBasicPathFinding() {
        val map = SimpleMap(10, 10)
        val pathFinder = PathFinder(map)
        
        val start = Position(0, 0)
        val end = Position(5, 5)
        
        val path = pathFinder.findPath(start, end)
        
        println("测试1 - 基本路径查找:")
        println("  起点: ($start.x, $start.y)")
        println("  终点: ($end.x, $end.y)")
        println("  路径长度: ${path.size}")
        println("  路径: ${path.joinToString(" -> ") { "(${it.x}, ${it.y})" }}")
        
        assertTrue(path.isNotEmpty(), "路径不应该为空")
        assertEquals(start, path.first(), "路径起点应该与给定起点一致")
        assertEquals(end, path.last(), "路径终点应该与给定终点一致")
    }

    /**
     * 测试2：终点不可达 - 应该返回空列表
     */
    @Test
    fun testUnreachableDestination() {
        // 创建一个有障碍物的地图
        val mapWithObstacles = object : GameMap {
            override val width: Int = 10
            override val height: Int = 10
            
            override fun isWalkable(x: Int, y: Int): Boolean {
                // 在 x=5 处设置一道墙，阻止所有路径
                return x in 0 until width && y in 0 until height && x != 5
            }
        }
        
        val pathFinder = PathFinder(mapWithObstacles)
        
        val start = Position(0, 0)
        val end = Position(9, 0)
        
        val path = pathFinder.findPath(start, end)
        
        println("\n测试2 - 终点不可达:")
        println("  起点: ($start.x, $start.y)")
        println("  终点: ($end.x, $end.y)")
        println("  路径长度: ${path.size}")
        
        assertTrue(path.isEmpty(), "当终点不可达时应该返回空列表")
    }

    /**
     * 测试3：终点在地图外 - 应该返回空列表
     */
    @Test
    fun testDestinationOutOfBounds() {
        val map = SimpleMap(10, 10)
        val pathFinder = PathFinder(map)
        
        val start = Position(0, 0)
        val end = Position(15, 15) // 超出地图范围
        
        val path = pathFinder.findPath(start, end)
        
        println("\n测试3 - 终点在地图外:")
        println("  起点: ($start.x, $start.y)")
        println("  终点: ($end.x, $end.y)")
        println("  路径长度: ${path.size}")
        
        assertTrue(path.isEmpty(), "当终点在地图外时应该返回空列表")
    }

    /**
     * 测试4：起点和终点相同 - 应该返回只包含该点的路径
     */
    @Test
    fun testSameStartAndEnd() {
        val map = SimpleMap(10, 10)
        val pathFinder = PathFinder(map)
        
        val position = Position(5, 5)
        
        val path = pathFinder.findPath(position, position)
        
        println("\n测试4 - 起点和终点相同:")
        println("  位置: ($position.x, $position.y)")
        println("  路径长度: ${path.size}")
        println("  路径: ${path.joinToString(" -> ") { "(${it.x}, ${it.y})" }}")
        
        assertTrue(path.isNotEmpty(), "路径不应该为空")
        assertEquals(1, path.size, "路径应该只包含一个点")
        assertEquals(position, path.first(), "路径应该只包含该位置")
    }

    /**
     * 测试5：相邻位置 - 应该能找到直接路径
     */
    @Test
    fun testAdjacentPositions() {
        val map = SimpleMap(10, 10)
        val pathFinder = PathFinder(map)
        
        val start = Position(5, 5)
        val end = Position(6, 5)
        
        val path = pathFinder.findPath(start, end)
        
        println("\n测试5 - 相邻位置:")
        println("  起点: ($start.x, $start.y)")
        println("  终点: ($end.x, $end.y)")
        println("  路径长度: ${path.size}")
        println("  路径: ${path.joinToString(" -> ") { "(${it.x}, ${it.y})" }}")
        
        assertTrue(path.isNotEmpty(), "路径不应该为空")
        assertEquals(2, path.size, "相邻位置的路径应该包含2个点")
    }

    /**
     * 测试6：对角线移动（如果启用）
     */
    @Test
    fun testDiagonalMovement() {
        val map = SimpleMap(10, 10)
        val config = Config().apply {
            allowDiagonal = true
        }
        val pathFinder = PathFinder(map, config)
        
        val start = Position(0, 0)
        val end = Position(3, 3)
        
        val path = pathFinder.findPath(start, end)
        
        println("\n测试6 - 对角线移动:")
        println("  起点: ($start.x, $start.y)")
        println("  终点: ($end.x, $end.y)")
        println("  允许对角线: ${config.allowDiagonal}")
        println("  路径长度: ${path.size}")
        println("  路径: ${path.joinToString(" -> ") { "(${it.x}, ${it.y})" }}")
        
        assertTrue(path.isNotEmpty(), "路径不应该为空")
        // 使用对角线移动时，从 (0,0) 到 (3,3) 应该是 4 个点
        assertTrue(path.size <= 4, "使用对角线移动时路径应该更短")
    }

    /**
     * 测试7：复杂障碍物地图
     */
    @Test
    fun testComplexObstacleMap() {
        // 创建一个有复杂障碍物的地图
        val complexMap = object : GameMap {
            override val width: Int = 10
            override val height: Int = 10
            
            override fun isWalkable(x: Int, y: Int): Boolean {
                if (x !in 0 until width || y !in 0 until height) return false
                
                // 创建一些障碍物
                val obstacles = setOf(
                    Pair(3, 3), Pair(3, 4), Pair(3, 5),
                    Pair(4, 3), Pair(5, 3),
                    Pair(6, 6), Pair(6, 7), Pair(7, 6)
                )
                
                return Pair(x, y) !in obstacles
            }
        }
        
        val pathFinder = PathFinder(complexMap)
        
        val start = Position(0, 0)
        val end = Position(9, 9)
        
        val path = pathFinder.findPath(start, end)
        
        println("\n测试7 - 复杂障碍物地图:")
        println("  起点: ($start.x, $start.y)")
        println("  终点: ($end.x, $end.y)")
        println("  路径长度: ${path.size}")
        println("  路径: ${path.joinToString(" -> ") { "(${it.x}, ${it.y})" }}")
        
        assertTrue(path.isNotEmpty(), "应该能找到绕过障碍物的路径")
        assertEquals(start, path.first(), "路径起点应该正确")
        assertEquals(end, path.last(), "路径终点应该正确")
    }

    /**
     * 测试8：使用不同的启发式算法
     */
    @Test
    fun testDifferentHeuristics() {
        val map = SimpleMap(10, 10)
        
        // 测试曼哈顿距离
        val configManhattan = Config().apply {
            heuristic = Heuristic.MANHATTAN
        }
        val pathFinderManhattan = PathFinder(map, configManhattan)
        val pathManhattan = pathFinderManhattan.findPath(Position(0, 0), Position(5, 5))
        
        println("\n测试8a - 曼哈顿距离启发式:")
        println("  路径长度: ${pathManhattan.size}")
        assertTrue(pathManhattan.isNotEmpty(), "曼哈顿距离应该能找到路径")
        
        // 测试欧几里得距离
        val configEuclidean = Config().apply {
            heuristic = Heuristic.EUCLIDEAN
        }
        val pathFinderEuclidean = PathFinder(map, configEuclidean)
        val pathEuclidean = pathFinderEuclidean.findPath(Position(0, 0), Position(5, 5))
        
        println("\n测试8b - 欧几里得距离启发式:")
        println("  路径长度: ${pathEuclidean.size}")
        assertTrue(pathEuclidean.isNotEmpty(), "欧几里得距离应该能找到路径")
    }

    /**
     * 测试9：同一 PathFinder 实例对相同起终点的重复寻路应命中缓存，不再访问地图
     */
    @Test
    fun testPathCachedOnSameInstance() {
        var walkableChecks = 0
        val countingMap = object : GameMap {
            override val width: Int = 10
            override val height: Int = 10

            override fun isWalkable(x: Int, y: Int): Boolean {
                walkableChecks++
                return x in 0 until width && y in 0 until height
            }
        }

        val start = Position(0, 0)
        val end = Position(5, 5)
        val pathFinder = PathFinder(countingMap)

        val first = pathFinder.findPath(start, end)
        val checksAfterFirst = walkableChecks
        assertTrue(checksAfterFirst > 0, "首次寻路应该访问地图")

        val second = pathFinder.findPath(start, end)
        assertEquals(checksAfterFirst, walkableChecks, "第二次寻路应命中缓存，不再访问地图")
        assertEquals(first, second, "缓存结果应与首次寻路一致")

        assertEquals(first.size, pathFinder.pathDistance(start, end))
        assertEquals(checksAfterFirst, walkableChecks, "pathDistance 应复用缓存")
    }

    /**
     * 测试10：不同 PathFinder 实例的缓存互不干扰
     */
    @Test
    fun testCacheSeparatedBetweenInstances() {
        val map = SimpleMap(10, 10)
        val start = Position(0, 0)
        val end = Position(3, 3)

        val straightPath = PathFinder(map, Config().apply { allowDiagonal = false }).findPath(start, end)
        val diagonalPath = PathFinder(map, Config().apply { allowDiagonal = true }).findPath(start, end)

        assertEquals(7, straightPath.size, "不允许斜角时应该走直角路径")
        assertTrue(diagonalPath.size <= 4, "允许斜角时路径应该更短")
    }
}
