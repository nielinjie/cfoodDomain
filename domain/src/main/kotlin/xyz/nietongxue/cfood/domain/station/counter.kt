package xyz.nietongxue.cfood.domain.station

import xyz.nietongxue.cfood.domain.action.Ability
import xyz.nietongxue.cfood.domain.action.Action
import xyz.nietongxue.cfood.domain.action.Actor
import xyz.nietongxue.cfood.domain.action.DoAction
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
    override val name: Name,
    id: Id = v7(),
    override val location: Location,
    override val size: Size,
    override val ports: List<Port>,
    val objectService: ObjectService,
    val orderService: OrderService,
    val productService: ProductService,
    world: World
) : Actor(id, world), Station {

    override val abilities: List<Ability> = listOf(
        CheckOrderAbility(this, objectService, orderService, world.deliverService)
    )

    fun init() {
        queue.add(CheckOrderAction)
    }
}
