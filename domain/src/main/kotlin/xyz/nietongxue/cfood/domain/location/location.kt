package xyz.nietongxue.cfood.domain.location

import kotlinx.serialization.Serializable
import xyz.nietongxue.cfood.domain.base.JsInterop
import xyz.nietongxue.cfood.domain.move.HasLocation
import xyz.nietongxue.cfood.domain.path.PathFinder
import xyz.nietongxue.cfood.domain.world.StuffStr
import xyz.nietongxue.cfood.domain.world.World

/**
 * 位置数据类
 */
@JsExport
@Serializable
data class Position(val x: Int, val y: Int) {
    companion object {
        val zero: Position = Position(0, 0)
    }
}

/**
 * 尺寸数据类
 */
@JsExport
@Serializable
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

data class XY(val x: Int, val y: Int) : Location {
    constructor(position: Position) : this(position.x, position.y)
}

data class Relative(val stuffName: StuffStr, val x: Int = 0, val y: Int = 0) : Location

/**
 * 位置接口
 */
@JsExport
interface Location {


}

class LocationService(val world: World) {
    val pathFinder by lazy { PathFinder(world.localMap!!) }
    fun getByStuff(stuff: StuffStr): Position {
        return (world.stuffService.getStuff(stuff) as? HasLocation)?.let {
            this.position(it.location)
        }
            ?: error("Stuff not found or not HasLocation")
    }

    fun position(location: Location): Position {
        if (JsInterop.isNullOrUndefined(location)) {
            error("location is null/undefined, no position")
        }
        return when (location) {
            is XY -> Position(location.x, location.y)
            is Relative -> getByStuff(location.stuffName).let { Position(it.x + location.x, it.y + location.y) }
            else -> throw IllegalArgumentException("Unknown location type - $location")
        }
    }

    fun samePosition(location1: Location, location2: Location): Boolean {
        return position(location1) == position(location2)
    }

    fun distance(location1: Location, location2: Location): Int {
        return pathFinder.pathDistance(position(location1), position(location2))
    }
}