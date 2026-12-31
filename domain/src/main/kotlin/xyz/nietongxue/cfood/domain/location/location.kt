package xyz.nietongxue.cfood.domain.location

import kotlinx.serialization.Serializable
import xyz.nietongxue.cfood.domain.base.JsInterop
import xyz.nietongxue.cfood.domain.facility.Facility
import xyz.nietongxue.cfood.domain.move.HasLocation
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
 * 位置实现 - XY 坐标
 */

data class XY(val x: Int, val y: Int) : Location {
    constructor(position: Position) : this(position.x, position.y)

    override fun plus(x: Int, y: Int): Location {
        return XY(this.x + x, this.y + y)
    }
}

data class Relative(val stuffName: StuffStr, val x: Int = 0, val y: Int = 0) : Location {
    override fun plus(x: Int, y: Int): Location {
        return Relative(stuffName, this.x + x, this.y + y)
    }

}

/**
 * 位置接口
 */
@JsExport
interface Location {
    fun plus(x: Int, y: Int): Location

}

class LocationService(val world: World) {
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

    fun samePosition(location1: Location, location2: Location, d: Int = 0): Boolean {
        return distance(location1, location2) <= d
    }

    fun canTouch(location: Location, facility: Facility, edgeWidth: Int = 1, canIn: Boolean = false): Boolean {
        //处于 rectangle 的 edge 里面。
        return (position(location) in rectangle(facility).edgePoints(edgeWidth)).let {
            if (canIn) it || position(location) in rectangle(facility).points()
            else it
        }
    }

    fun distance(location1: Location, location2: Location): Int {
        return world.localMap!!.pathFinder().pathDistance(position(location1), position(location2))
    }

    fun rectangle(facility: Facility): Rectangle {
        val position = position(facility.location)
        return Rectangle(position.x, position.y, facility.size.width, facility.size.height)
    }

    fun getRectangles(): List<Rectangle> {
        return world.houseService.facilities.map {
            rectangle(it)
        }
    }

    fun facilitiesPoints(): List<Position> {
        return this.getRectangles().flatMap { it.points() }
    }
}

/**
 * xy是中心坐标
 */
class Rectangle(val x: Int, val y: Int, val width: Int, val height: Int = width) {
    fun contains(position: Position): Boolean {
        return position.x in x - width / 2..x + width / 2 && position.y in y - height / 2..y + height / 2
    }

    fun extendEdge(d: Int): Rectangle {
        return Rectangle(x, y, width + d, height + d)
    }

    fun points(): Set<Position> {
        return (x - width / 2..x + width / 2).flatMap { x ->
            (y - height / 2..y + height / 2).map { y ->
                Position(x, y)
            }
        }.toSet()
    }

    fun extendEdgePoints(d: Int): Set<Position> {
        return (x - width / 2 - d..x + width / 2 + d).flatMap { x ->
            (y - height / 2 - d..y + height / 2 + d).map { y ->
                Position(x, y)
            }
        }.toSet()
    }

    fun edgePoints(d: Int): Set<Position> {
        return this.extendEdgePoints(d) - this.points()
    }


}
