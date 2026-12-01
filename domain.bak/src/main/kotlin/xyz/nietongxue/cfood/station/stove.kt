package xyz.nietongxue.cfood.station

import org.slf4j.LoggerFactory
import xyz.nietongxue.cfood.*
import xyz.nietongxue.cfood.action.Ability
import xyz.nietongxue.cfood.action.Actor
import xyz.nietongxue.cfood.facility.Port
import xyz.nietongxue.cfood.logistic.LogisticService
import xyz.nietongxue.cfood.operation.OperateAbility
import xyz.nietongxue.cfood.operation.OperationTask
import xyz.nietongxue.cfood.operation.OperationTaskHandle
import xyz.nietongxue.common.base.Id
import xyz.nietongxue.common.base.v7

/**
 * 灶台
 * 一种加工工作站。负责一种加工。
 */
class Stove(
    override val name: String,
     id: Id = v7(),
    override val size: Size,
    override val ports: List<Port>,
    override var location: Location,
    val orchestrateService: OrchestrateService,
    val objectService: ObjectService,
    val logisticService: LogisticService,
    world: World
) : Actor(id,world),Station, OperationTaskHandle {
    val logger = LoggerFactory.getLogger(this::class.java)!!
    override var task: OperationTask? = null


    fun init() {
        queue.add(CheckTaskAction)
    }



    override val abilities: List<Ability> = listOf(
        OperateAbility(
            this@Stove,
            this@Stove,
            this@Stove,
            logisticService,
            objectService,
            orchestrateService = orchestrateService,
            world
        )
    )
}

