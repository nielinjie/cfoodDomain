package xyz.nietongxue.cfood.domain.station

import xyz.nietongxue.cfood.domain.action.Ability
import xyz.nietongxue.cfood.domain.action.Action
import xyz.nietongxue.cfood.domain.action.Actor
import xyz.nietongxue.cfood.domain.action.DoAction
import xyz.nietongxue.cfood.domain.action.Job
import xyz.nietongxue.cfood.domain.base.Id
import xyz.nietongxue.cfood.domain.base.Name
import xyz.nietongxue.cfood.domain.base.v7
import xyz.nietongxue.cfood.domain.facility.Port
import xyz.nietongxue.cfood.domain.location.Location
import xyz.nietongxue.cfood.domain.location.Size
import xyz.nietongxue.cfood.domain.map.GameMap
import xyz.nietongxue.cfood.domain.obj.ObjectService
import xyz.nietongxue.cfood.domain.order.CheckOrderAbility
import xyz.nietongxue.cfood.domain.order.CheckOrderAction
import xyz.nietongxue.cfood.domain.order.OrderService
import xyz.nietongxue.cfood.domain.product.ProductService
import xyz.nietongxue.cfood.domain.world.World

/**
 * 柜台 - 完成交易的中心，收取订单，输出订单
 */
class Counter(
    val objectService: ObjectService,
    val orderService: OrderService,
    val productService: ProductService,
    val world: World,
    val actor: Actor,
) : Job {

    override val name: String = "counter"

    override val abilities = listOf(
        CheckOrderAbility(actor, this, objectService, orderService, world.deliverService)
    )

    override val initActions: List<Action> =
        listOf(CheckOrderAction)

}
