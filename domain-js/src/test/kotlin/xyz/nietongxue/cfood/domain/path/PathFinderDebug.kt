package xyz.nietongxue.cfood.domain.path

import xyz.nietongxue.cfood.domain.location.Position
import xyz.nietongxue.cfood.domain.map.SimpleMap

fun main() {
    println("=== PathFinder 调试测试 ===\n")
    
    // 测试1：基本路径查找
    println("测试1: 基本路径查找 (0,0) -> (5,5)")
    val map1 = SimpleMap(10, 10)
    val pathFinder1 = PathFinder(map1)
    val path1 = pathFinder1.findPath(Position(0, 0), Position(5, 5))
    println("  路径长度: ${path1.size}")
    println("  路径: ${path1.joinToString(" -> ") { "(${it.x}, ${it.y})" }}")
    println("  结果: ${if (path1.isNotEmpty()) "✅ 成功" else "❌ 失败 - 返回空值"}\n")
    
    // 测试2：终点不可达
    println("测试2: 终点不可达 (超出地图)")
    val map2 = SimpleMap(10, 10)
    val pathFinder2 = PathFinder(map2)
    val path2 = pathFinder2.findPath(Position(0, 0), Position(15, 15))
    println("  路径长度: ${path2.size}")
    println("  结果: ${if (path2.isEmpty()) "✅ 正确返回空值" else "❌ 错误 - 应该返回空值"}\n")
    
    // 测试3：相同起点和终点
    println("测试3: 相同起点和终点 (5,5) -> (5,5)")
    val map3 = SimpleMap(10, 10)
    val pathFinder3 = PathFinder(map3)
    val path3 = pathFinder3.findPath(Position(5, 5), Position(5, 5))
    println("  路径长度: ${path3.size}")
    println("  路径: ${path3.joinToString(" -> ") { "(${it.x}, ${it.y})" }}")
    println("  结果: ${if (path3.size == 1) "✅ 正确" else "❌ 错误"}\n")
    
    // 测试4：有障碍物的地图
    println("测试4: 有障碍物的地图")
    val mapWithObstacles = object : xyz.nietongxue.cfood.domain.map.GameMap {
        override val width: Int = 10
        override val height: Int = 10
        
        override fun isWalkable(x: Int, y: Int): Boolean {
            // 在 x=5 处设置一道墙
            return x in 0 until width && y in 0 until height && x != 5
        }
    }
    val pathFinder4 = PathFinder(mapWithObstacles)
    val path4 = pathFinder4.findPath(Position(0, 0), Position(9, 0))
    println("  路径长度: ${path4.size}")
    println("  结果: ${if (path4.isEmpty()) "✅ 正确返回空值（被墙阻挡）" else "❌ 找到路径"}\n")
    
    // 测试5：相邻位置
    println("测试5: 相邻位置 (5,5) -> (6,5)")
    val map5 = SimpleMap(10, 10)
    val pathFinder5 = PathFinder(map5)
    val path5 = pathFinder5.findPath(Position(5, 5), Position(6, 5))
    println("  路径长度: ${path5.size}")
    println("  路径: ${path5.joinToString(" -> ") { "(${it.x}, ${it.y})" }}")
    println("  结果: ${if (path5.size == 2) "✅ 正确" else "❌ 错误"}\n")
}
