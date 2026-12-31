package xyz.nietongxue.cfood.domain.deliver

import xyz.nietongxue.cfood.domain.base.Id
import xyz.nietongxue.cfood.domain.base.v7
import xyz.nietongxue.cfood.domain.location.Location
import xyz.nietongxue.cfood.domain.logging.getLogger
import xyz.nietongxue.cfood.domain.task.BaseTaskManager
import xyz.nietongxue.cfood.domain.task.Task
import xyz.nietongxue.cfood.domain.world.World


class DeliverTask(
    val objId: Id,
    val orderId: Id,
    val customerId: Id,
    val accepter: Id,
    override val id: Id = v7()
) : Task {}

class DeliveringForOrder(val location: Location, val customerId: Id,val tableId:Id)
class DeliverService(val world: World) : BaseTaskManager<DeliverTask>() {
    override val logger = getLogger<DeliverService>()

    val delivering = mutableMapOf<Id, DeliveringForOrder>()

}
