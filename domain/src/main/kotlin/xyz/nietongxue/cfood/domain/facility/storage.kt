package xyz.nietongxue.cfood.domain.facility

import xyz.nietongxue.cfood.domain.action.Action
import xyz.nietongxue.cfood.domain.base.Id
import xyz.nietongxue.cfood.domain.base.Name
import xyz.nietongxue.cfood.domain.base.v7
import xyz.nietongxue.cfood.domain.location.Location
import xyz.nietongxue.cfood.domain.location.Relative
import xyz.nietongxue.cfood.domain.location.Size
import xyz.nietongxue.cfood.domain.move.MoveAction
import xyz.nietongxue.cfood.domain.move.PathPlan
import xyz.nietongxue.cfood.domain.path.PathFinder
import xyz.nietongxue.cfood.domain.station.counterLocation
import xyz.nietongxue.cfood.domain.story.Balance
import xyz.nietongxue.cfood.domain.world.Names.FACILITY
import xyz.nietongxue.cfood.domain.world.Names.STORAGE
import xyz.nietongxue.cfood.domain.world.World

/**
 * 存储设施
 */
class Storage(
    override val id: Id = v7(),
    override val location: Location,
    override val name: Name,
    override val size: Size,
    override val ports: List<Port>,
    override val maxHealth: Int = Balance.Facility.MaxHealth,
    override var health: Int = maxHealth
) : Facility

const val storageStuffStr = "$FACILITY:type:$STORAGE"
val storageLocation = Relative(storageStuffStr)

fun rangerToStorageAction(from: Location, world: World): Action {
    val path = PathFinder(world.localMap!!).findPath(
        world.locationService.position(from), world.locationService.position(
            counterLocation
        )
    )
    return MoveAction(counterLocation, PathPlan(path), false)
}
