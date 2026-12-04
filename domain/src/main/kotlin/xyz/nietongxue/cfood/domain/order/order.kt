package xyz.nietongxue.cfood.domain.order

import xyz.nietongxue.cfood.domain.base.HasId
import xyz.nietongxue.cfood.domain.base.Id
import xyz.nietongxue.cfood.domain.base.LocalDateTime
import xyz.nietongxue.cfood.domain.base.v7
import xyz.nietongxue.cfood.domain.materials.BOMService
import xyz.nietongxue.cfood.domain.obj.Object
import xyz.nietongxue.cfood.domain.product.ProductService
import xyz.nietongxue.cfood.domain.routing.RoutingService


/**
 * 订单状态
 */
interface OrderState {
    fun accept(objects: List<Object>, productService: ProductService): Pair<OrderState, List<Object>>
    fun satisfy(): Boolean
    data class Waiting(val order: Order) : OrderState {
        val objects: Map<String, List<Object>> = emptyMap()

        /**
         * @return 新状态和剩余对象
         */
        override fun accept(obj: List<Object>, productService: ProductService): Pair<OrderState, List<Object>> {
            val remain = mutableListOf<Object>()
            val newObjects = mutableMapOf<String, List<Object>>().also { it.putAll(objects) }
            var used: Int = 0
            obj.forEach { obj ->
                val findLine = order.findLineByProduct(obj.productId, productService)
                if (findLine == null) {
                    remain.add(obj)
                } else {
                    if (findLine.satisfied(productService, objects[findLine.id] ?: listOf())) {
                        remain.add(obj)
                    } else {
                        newObjects[findLine.id] = objects[findLine.id]!!.toMutableList().apply { add(obj) }
                        used += 1
                    }
                }
            }
            return when {
                used == 0 -> Pair(this, remain)
                satisfy() -> Pair(OrderState.Finished, remain)
                else -> Pair(OrderState.Processing(newObjects, order), remain)
            }
        }

        override fun satisfy(): Boolean {
            return order.lines.all { line ->
                objects[line.id]?.count() == line.quantity
            }
        }

    }

    data class Processing(val objects: Map<String, List<Object>>, val order: Order) : OrderState {
        /**
         * @return 新状态和剩余对象
         */
        override fun accept(obj: List<Object>, productService: ProductService): Pair<OrderState, List<Object>> {
            val remain = mutableListOf<Object>()
            val newObjects = mutableMapOf<String, List<Object>>().also { it.putAll(objects) }
            var used: Int = 0
            obj.forEach { obj ->
                val findLine = order.findLineByProduct(obj.productId, productService)
                if (findLine == null) {
                    remain.add(obj)
                } else {
                    if (findLine.satisfied(productService, objects[findLine.id] ?: listOf())) {
                        remain.add(obj)
                    } else {
                        newObjects[findLine.id] = objects[findLine.id]!!.toMutableList().apply { add(obj) }
                        used += 1
                    }
                }
            }
            return when {
                used == 0 -> Pair(this, remain)
                satisfy() -> Pair(OrderState.Finished, remain)
                else -> Pair(OrderState.Processing(newObjects, order), remain)
            }
        }

        override fun satisfy(): Boolean {
            return order.lines.all { line ->
                objects[line.id]?.count() == line.quantity
            }
        }
    }

    object Finished : OrderState {
        override fun accept(objects: List<Object>, productService: ProductService): Pair<OrderState, List<Object>> {
            return Pair(this, objects)
        }

        override fun satisfy(): Boolean {
            return true
        }
    }
}

/**
 * 订单行
 */
@JsExport
class OrderLine(
    override val id: Id = v7(),
    val productCode: String,
    val quantity: Int
) : HasId {
    fun satisfied(productService: ProductService, objects: List<Object>): Boolean {
        val productId = productService.getByCode(productCode)?.id ?: return false
        return objects.count { it.productId == productId } == quantity
    }
}


/**
 * 订单
 */
@JsExport
class Order(
    override val id: Id = v7(),
    val code: String,
    val lines: List<OrderLine>,
    val requiredTime: LocalDateTime,
    var state: OrderState? = null
) : HasId {
    fun findLineByProduct(productId: String, productService: ProductService): OrderLine? {
        val productCode = productService.getByCode(productId)?.code ?: return null
        return lines.find { it.productCode == productCode }
    }
}

/**
 * 创建订单的工厂函数（供 JS 调用）
 */
@JsExport
fun createOrder(code: String, lines: List<OrderLine>, requiredTime: LocalDateTime): Order {
    return Order(
        code = code,
        lines = lines,
        requiredTime = requiredTime,
    ).also {
        it.state = OrderState.Waiting(it)
    }
}

/**
 * 订单项事件
 */
data class OrderEvent(val order: Order)

/**
 * 订单监听器接口
 */
interface OrderListener {
    fun orderChangeEvent(order: Order)
}

/**
 * 订单服务
 */
@JsExport
class OrderService(
    val productService: ProductService,
    val routingService: RoutingService,
    val bomService: BOMService,
) {
    val orders = mutableListOf<Order>()
    var listener: OrderListener? = null

    fun getById(id: Id): Order? {
        return orders.firstOrNull { it.id == id }
    }

    fun getWaiting(): List<Order> {
        return orders.filter { it.state is OrderState.Waiting }
    }

    fun add(order: Order) {
        orders.add(order)
        orderEvent(order)
    }

    fun orderEvent(order: Order) {
        listener?.orderChangeEvent(order)
    }

    fun finish(order: Order) {
        order.state = OrderState.Finished
    }

    fun accept(objects: List<Object>) {
        val orders = this.orders.filter {
            it.state != OrderState.Finished
        }
        orders.forEach { order ->
            val (newState, remain) = order.state!!.accept(objects, productService)
            order.state = newState
            orderEvent(order)
            if (remain.isNotEmpty()) {
                accept(remain)
            }
        }
    }
}


