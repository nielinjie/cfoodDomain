package xyz.nietongxue.cfood.domain.staff

import kotlin.js.ExperimentalJsExport
import kotlin.js.JsExport
import xyz.nietongxue.cfood.domain.base.Id
import xyz.nietongxue.cfood.domain.base.Name
import xyz.nietongxue.cfood.domain.base.v7
import xyz.nietongxue.cfood.domain.obj.ObjectService
import xyz.nietongxue.cfood.domain.world.World
import xyz.nietongxue.cfood.domain.carry.Carriable
import xyz.nietongxue.cfood.domain.carry.CarryAbility
import xyz.nietongxue.cfood.domain.logistic.LogisticAbility
import xyz.nietongxue.cfood.domain.logistic.LogisticService
import xyz.nietongxue.cfood.domain.logistic.LogisticTask
import xyz.nietongxue.cfood.domain.logistic.TaskHandle
import xyz.nietongxue.cfood.domain.move.MoveAbility
import xyz.nietongxue.cfood.domain.move.Speed
import xyz.nietongxue.cfood.domain.task.CheckTaskAction
import xyz.nietongxue.cfood.domain.location.Location
import xyz.nietongxue.cfood.domain.location.XY
import xyz.nietongxue.cfood.domain.action.Ability
import xyz.nietongxue.cfood.domain.action.Actor

/**
 * 搬运工
 * 一般是在后台活动。
 * actionSeq -
 *  1. 检查物流任务
 *  2. (loop)
 *  3. 物流任务分解
 *      1. 找到 object
 *      2. 找到 path
 *      3. move to object
 *      4. carry
 *      5. move to dest
 *      6. drop/transform
 */
@OptIn(ExperimentalJsExport::class)
@JsExport
class Carrier(
    override val name: Name,
    val objectService: ObjectService,
    val logisticService: LogisticService,
    id: Id = v7(),
    world: World
) : Actor(id, world), Carriable, TaskHandle<LogisticTask>, Staff {

    fun init() {
        queue.add(CheckTaskAction)
    }

    override var location: Location = XY(0, 0)
    override var maxSpeed: Int = 20
    override var carrying: String? = null
    override var task: LogisticTask? = null
    override var speed: Speed = Speed.zero

    override val abilities: List<Ability> = listOf(
        MoveAbility(this, objectService),
        CarryAbility(this, objectService),
        LogisticAbility(this, logisticService, objectService, world.localMap!!)
    )
}
