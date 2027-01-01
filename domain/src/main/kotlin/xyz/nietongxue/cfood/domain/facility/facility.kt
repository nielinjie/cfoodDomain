package xyz.nietongxue.cfood.domain.facility

import xyz.nietongxue.cfood.domain.action.Actor
import kotlin.js.ExperimentalJsExport
import kotlin.js.JsExport
import xyz.nietongxue.cfood.domain.base.HasId
import xyz.nietongxue.cfood.domain.base.HasName
import xyz.nietongxue.cfood.domain.base.Id
import xyz.nietongxue.cfood.domain.location.Location
import xyz.nietongxue.cfood.domain.location.Position
import xyz.nietongxue.cfood.domain.location.Relative
import xyz.nietongxue.cfood.domain.move.HasLocation
import xyz.nietongxue.cfood.domain.station.Station
import xyz.nietongxue.cfood.domain.world.HasActors
import xyz.nietongxue.cfood.domain.world.HasSize
import xyz.nietongxue.cfood.domain.world.Names.FACILITY
import xyz.nietongxue.cfood.domain.world.StuffStr
import xyz.nietongxue.cfood.domain.world.World
import xyz.nietongxue.cfood.domain.world.facilityAndId

/**
 * 设施接口
 */
@JsExport
interface Facility : HasId, HasLocation, HasName, HasSize, HasPorts, HasHealth


@JsExport
interface HasHealth {
    val maxHealth: Int
    var health: Int
}

/**
 * 具有端口
 */
@OptIn(ExperimentalJsExport::class)
@JsExport
interface HasPorts {
    val ports: List<Port>
}


fun Facility.stuffStr(): StuffStr = "$FACILITY:id:${this.id}"

/**
 * 端口 - 设施上的分区，比如座位、输入点等
 */
data class Port(
    val refPosition: Position,
    val name: String,
    val facilityId: Id
) {

    val location: Location
        get() {
            return Relative(facilityAndId(facilityId), refPosition.x, refPosition.y)
        }

}

/**
 * 房屋服务 - 管理设施
 */

class HouseService(val world: World) : HasActors {
    fun getFacility(id: Id): Facility? {
        return facilities.find { it.id == id }
    }

    fun getFacilityByName(name: String): Facility? {
        return facilities.find { it.name == name }
    }

    fun getFacilityByType(type: String): List<Facility> {
        return when (type.lowercase()) {
            "storage" -> facilities.filterIsInstance<Storage>()
            "table" -> facilities.filterIsInstance<Table>()
            "counter" -> stationsOfJob("counter")
            "stove" -> stationsOfJob("stove")
            "gate" -> facilities.filterIsInstance<Gate>()
            else -> emptyList()
        }
    }
    init {
        world.addTimeListener(this)
    }

    /**
     * 按 job 名找工作站 - counter、stove 都是 Station 的 job
     */
    private fun stationsOfJob(jobName: String): List<Station> {
        return facilities.filterIsInstance<Station>()
            .filter { station -> station.jobNames.any { it.equals(jobName, ignoreCase = true) } }
    }

    fun findSeat(
        hasLocation: HasLocation,
        strategy: FindingStrategy = FindingStrategy.First
    ): Port? {
        // 简化实现：找到第一个空闲的端口
        return facilities.filterIsInstance<Table>().filter { it.health > 0 }.flatMap { it.ports }.firstOrNull { port ->
            !seats.containsKey(port)
        }
    }

    fun findFacility(
        hasLocation: HasLocation,
        findingStrategy: FindingStrategy = FindingStrategy.Nearest, healthCheck: Boolean = true
    ): Facility? {
        return facilities.filter {
            !healthCheck || it.health > 0
        }
            .minByOrNull { world.locationService.distance(hasLocation.location, it.location) }
    }

    fun seatAvailable(port: Port): Boolean {
        return !seats.containsKey(port)
    }

    fun takeSeat(port: Port, customerId: Id) {
        require(!seats.containsKey(port) || seats[port] == customerId)
        seats[port] = customerId
    }

    fun unTakeSeat(customerId: Id) {
        seats.remove(seats.entries.find { it.value == customerId }?.key)
    }

    val facilities: MutableList<Facility> = mutableListOf()

    /**
     * 座位上坐着谁？
     */
    val seats: MutableMap<Port, Id> = mutableMapOf()
    override fun getActors(): List<Actor> {
        return facilities.filterIsInstance<Actor>()
    }
}

/**
 * 找座位策略
 */
sealed class FindingStrategy {
    object First : FindingStrategy()
    object Nearest : FindingStrategy()
}
