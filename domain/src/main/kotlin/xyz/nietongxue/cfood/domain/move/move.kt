package xyz.nietongxue.cfood.domain.move

import xyz.nietongxue.cfood.domain.action.Action
import xyz.nietongxue.cfood.domain.base.Id
import xyz.nietongxue.cfood.domain.facility.Facility
import xyz.nietongxue.cfood.domain.location.Location
import xyz.nietongxue.cfood.domain.location.Position
import xyz.nietongxue.cfood.domain.map.GameMap
import xyz.nietongxue.cfood.domain.world.StuffStr
import xyz.nietongxue.cfood.domain.world.World
import kotlin.math.sqrt

/**
 * 方向枚举
 */
enum class Direction {
    N, S, E, W,
    NE, NW, SE, SW, NONE;

    companion object {
        fun fromString(direction: String): Direction {
            return when (direction.uppercase()) {
                "N", "NORTH" -> N
                "S", "SOUTH" -> S
                "E", "EAST" -> E
                "W", "WEST" -> W
                "NE", "NORTHEAST" -> NE
                "NW", "NORTHWEST" -> NW
                "SE", "SOUTHEAST" -> SE
                "SW", "SOUTHWEST" -> SW
                "NONE" -> NONE
                else -> error("Invalid direction: $direction")
            }
        }

        fun fromTwoPositions(start: Position, end: Position): Direction {
            val dx = end.x - start.x
            val dy = end.y - start.y

            return when {
                dx > 0 && dy < 0 -> NE
                dx < 0 && dy < 0 -> NW
                dx > 0 && dy > 0 -> SE
                dx < 0 && dy > 0 -> SW
                dx > 0 -> E
                dx < 0 -> W
                dy < 0 -> N
                dy > 0 -> S
                else -> NONE
            }
        }
    }
}

/**
 * 方向度
 */
data class Degree(val dy: Double, val dx: Double) {
    fun getDirection(): Direction {
        return when {
            dx > 0 && dy < 0 -> Direction.NE
            dx < 0 && dy < 0 -> Direction.NW
            dx > 0 && dy > 0 -> Direction.SE
            dx < 0 && dy > 0 -> Direction.SW
            dx > 0 -> Direction.E
            dx < 0 -> Direction.W
            dy < 0 -> Direction.N
            dy > 0 -> Direction.S
            else -> Direction.NONE
        }
    }
}

/**
 * 速度
 */
data class Speed(val degree: Degree, val direction: Direction = degree.getDirection(), val distance: Double) {
    companion object {
        val zero = Speed(Degree(0.0, 0.0), distance = 0.0)

        fun fromTwoPositions(start: Position, end: Position): Speed {
            val dx = end.x - start.x
            val dy = end.y - start.y

            if (dx == 0 && dy == 0) return zero

            val distance = sqrt((dx * dx + dy * dy).toDouble())
            return Speed(Degree(dy.toDouble(), dx.toDouble()), distance = distance)
        }
    }
}

/**
 * 路径规划
 */
class PathPlan(val positions: List<Position>) {

    companion object {
        val empty = PathPlan(emptyList())
        fun create(start: Position, dest: Position, map: GameMap): PathPlan {
            val path = map.pathFinder().findPath(start, dest)
            return PathPlan(path)
        }

        fun create(start: Location, dest: Location, world: World): PathPlan {
            return create(world.locationService.position(start), world.locationService.position(dest), world.localMap!!)
        }

        fun create(start: Location, facility: Facility, world: World): PathPlan {
            val path = world.localMap!!.pathFinder()
                .findPath(
                    world.locationService.position(start),
                    world.locationService.rectangle(facility).edgePoints(1)
                )
            return PathPlan(path)
        }

    }
}

/**
 * 移动动作
 * @arg priority 是否优先执行，如果为 false，就是晃荡。
 * @arg pathPlan 可以为空，此时 moveAbilty 执行中自己规划路径
 */
data class MoveAction(val dest: Location, var plan: PathPlan, val priority: Boolean = true) : Action

data class GoToAction(val dest: Facility, var plan: PathPlan = PathPlan.empty, val priority: Boolean = true) : Action


fun moveAction(location: Location, priority: Boolean = true): MoveAction {
    return MoveAction(location, PathPlan.empty, priority)
}

fun gotoAction(stuffStr: StuffStr, world: World, priority: Boolean = true): GoToAction {
    val stuff = world.stuffService.getStuff(stuffStr) as Facility
    return gotoAction(stuff, priority)
}

fun gotoAction(to: Facility, priority: Boolean = true): GoToAction {
    return GoToAction(to, PathPlan.empty, priority)
}
fun gotoActionById(to: Id, world: World, priority: Boolean = true): GoToAction {
    val stuff = world.houseService.getFacility(to) as Facility
    return gotoAction(stuff, priority)
}

/**
 * 具有位置的接口
 */
@JsExport
interface HasLocation {
    val location: Location
}

/**
 * 可移动接口
 */
//TODO 如果没有这个 JsExport，就会出现 location 是 undefine 的问题，奇怪
@JsExport
interface Movable : HasLocation {
    override var location: Location
    var speed: Speed
    val maxSpeed: Int
}
