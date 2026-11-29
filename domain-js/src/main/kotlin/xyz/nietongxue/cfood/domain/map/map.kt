package xyz.nietongxue.cfood.domain.map

import kotlin.js.ExperimentalJsExport
import kotlin.js.JsExport

/**
 * 游戏地图接口
 */
@OptIn(ExperimentalJsExport::class)
@JsExport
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
}

/**
 * 简单地图实现
 */
@OptIn(ExperimentalJsExport::class)
@JsExport
class SimpleMap(override val width: Int, override val height: Int) : GameMap {
    override fun isWalkable(x: Int, y: Int): Boolean {
        return x in 0 until width && y in 0 until height
    }
}
