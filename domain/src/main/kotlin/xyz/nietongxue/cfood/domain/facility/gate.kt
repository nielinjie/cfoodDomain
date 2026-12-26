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
import xyz.nietongxue.cfood.domain.move.lazyFindingMoveAction
import xyz.nietongxue.cfood.domain.path.PathFinder
import xyz.nietongxue.cfood.domain.story.Balance
import xyz.nietongxue.cfood.domain.world.Names.FACILITY
import xyz.nietongxue.cfood.domain.world.Names.GATE
import xyz.nietongxue.cfood.domain.world.World

/**
 * 存储设施
 */
class Gate(
    override val id: Id = v7(),
    override val location: Location,
    override val name: Name,
    override val size: Size,
    override val ports: List<Port>,
    override val maxHealth: Int = Balance.Facility.MaxHealth,
    override var health: Int = maxHealth
) : Facility

const val gateStuffStr = "$FACILITY:type:$GATE"
val gateLocation = Relative(gateStuffStr)

fun moveToGateAction(): Action {
    return lazyFindingMoveAction(gateLocation)
}
