package xyz.nietongxue.cfood.facility

import xyz.nietongxue.cfood.Position
import xyz.nietongxue.cfood.Size
import xyz.nietongxue.cfood.move.HasLocation
import xyz.nietongxue.common.base.HasId
import xyz.nietongxue.common.base.HasName
import xyz.nietongxue.common.base.Id

interface Facility : HasId, HasLocation, HasName, HasSize,
    HasPorts //端口，设施上的分区，比如座位，输入点等。


interface HasSize {
    val size: Size
}

interface HasPorts {
    val ports: List<Port>
}

data class Port(val refPosition: Position, val name: String, val facility: Facility) {
    fun position(): Position {
        return Position(facility.location.position().x + refPosition.x, facility.location.position().y + refPosition.y)
    }

    fun idString(): String {
        return "${facility.id}-${name}"
    }
}


class HouseService(

) {

    fun getFacility(id: Id): Facility? {
        return facilities.find { it.id == id }
    }

    fun findSeat(
        hasLocation: HasLocation,
        strategy: SeatFindingStrategy = SeatFindingStrategy.RandomSeatFindingStrategy
    ): Port? {
        return facilities.filterIsInstance<Table>().flatMap { it.ports }.firstOrNull { port ->
            seats[port] == null
        }
    }

    fun seatAvailable(port: Port): Boolean {
        return seats[port] == null
    }

    fun takeSeat(port: Port, id: Id) {
        require(seats[port] == null || seats[port] == id)
        seats[port] = id
    }

    fun unTakeSeat(port: Port) {
        seats.remove(port)
    }

    val facilities: MutableList<Facility> = mutableListOf()

    /**
     * 座位上坐着谁？
     */
    val seats: MutableMap<Port, Id> = mutableMapOf()
}

interface SeatFindingStrategy {
    data object RandomSeatFindingStrategy : SeatFindingStrategy
    data object NearestSeatFindingStrategy : SeatFindingStrategy
}
