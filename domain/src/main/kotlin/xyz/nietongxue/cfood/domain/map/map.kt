package xyz.nietongxue.cfood.domain.map

import xyz.nietongxue.cfood.domain.facility.Facility
import xyz.nietongxue.cfood.domain.facility.HouseService
import xyz.nietongxue.cfood.domain.location.Position
import xyz.nietongxue.cfood.domain.path.PathFinder
import xyz.nietongxue.cfood.domain.world.World
import kotlin.js.ExperimentalJsExport
import kotlin.js.JsExport

/**
 * 游戏地图接口
 */
interface GameMap {
    /** 地图宽度 */
    val width: Int

    /** 地图高度 */
    val height: Int

    /**
     * 是否可通行
     */
    fun isWalkable(x: Int, y: Int): Boolean

    /**
     * 移动消耗（默认 1，可扩展为地形代价）
     */
    fun getCost(x: Int, y: Int): Int {
        return 1
    }

    fun pathFinder(): PathFinder
}

/**
 * 简单地图实现
 */
class SimpleMap(override val width: Int, override val height: Int, val world: World) : GameMap {
    val pf: PathFinder by lazy { PathFinder(this) }
    override fun pathFinder(): PathFinder {
        return pf
    }

    // 不可通行点缓存：设施位置在 setup 后不再变化，延迟计算一次，避免每次查询重建设施点集
    private val blockedPoints: Set<Position> by lazy {
        world.locationService.facilitiesPoints().toSet()
    }
    // 坐标 -> 是否可通行的结果缓存，避免 A* 反复查询同一坐标
    private val walkableCache = mutableMapOf<Position, Boolean>()

    override fun isWalkable(x: Int, y: Int): Boolean {
        val position = Position(x, y)
        return walkableCache.getOrPut(position) {
            (x in 0 until width && y in 0 until height) && position !in blockedPoints
        }
    }
}
