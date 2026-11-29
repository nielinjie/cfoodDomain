package xyz.nietongxue.cfood.domain.location

import kotlin.js.ExperimentalJsExport
import kotlin.js.JsExport

/**
 * 位置数据类
 */
@OptIn(ExperimentalJsExport::class)
@JsExport
data class Position(val x: Int, val y: Int) {
    companion object {
        val zero: Position = Position(0, 0)
    }
}

/**
 * 尺寸数据类
 */
@OptIn(ExperimentalJsExport::class)
@JsExport
data class Size(
    val width: Int,
    val height: Int
) {
    companion object {
        val zero: Size = Size(0, 0)
    }
}

/**
 * 位置实现 - XY 坐标
 */
@OptIn(ExperimentalJsExport::class)
@JsExport
data class XY(val x: Int, val y: Int) : Location {
    override fun position(): Position {
        return Position(x, y)
    }
    
    @kotlin.js.JsName("fromPosition")
    constructor(position: Position) : this(position.x, position.y)
}

/**
 * 位置接口
 */
interface Location {

    fun position(): Position

    fun samePosition(location: Location): Boolean {
        return this.position() == location.position()
    }
}
