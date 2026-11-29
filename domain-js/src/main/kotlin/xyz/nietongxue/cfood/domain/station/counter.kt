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
import xyz.nietongxue.cfood.domain.order.OrderService
import xyz.nietongxue.cfood.domain.product.ProductService
import xyz.nietongxue.cfood.domain.world.World

/**
 * 柜台 - 完成交易的中心，收取订单，输出订单
 */
@OptIn(ExperimentalJsExport::class)
@JsExport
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
        object : Ability() {
            override fun act(action: Action, map: GameMap): DoAction {
                // CheckInputAction - 检查输入的动作
                if (action.toString().contains("CheckInput")) {
                    val objects = objectService.getByOwner(id)
                    
                    // 按 orderId 分组
                    val grouped = mutableMapOf<String?, MutableList<dynamic>>()
                    for (obj in objects) {
                        val orderId = obj.getLabel("orderId") as? String
                        if (!grouped.containsKey(orderId)) {
                            grouped[orderId] = mutableListOf()
                        }
                        grouped[orderId]?.add(obj)
                    }
                    
                    // 检查每个订单是否完成
                    for ((orderId, objectsList) in grouped) {
                        if (orderId != null) {
                            // 简化处理，直接完成订单
                            logging.trace("订单检查 - $orderId")
                            // TODO: 实现完整的订单满足检查逻辑
                        }
                    }
                    
                    return action.nextTurn()
                }
                
                return notMe()
            }
        }
    )
    
    fun init() {
        // queue.add(CheckInputAction())
    }
}
