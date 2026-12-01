package xyz.nietongxue.cfood.domain.order

import xyz.nietongxue.cfood.domain.base.HasId
import xyz.nietongxue.cfood.domain.base.Id
import xyz.nietongxue.cfood.domain.base.JsInterop
import xyz.nietongxue.cfood.domain.base.v7
import xyz.nietongxue.cfood.domain.materials.BOMService
import xyz.nietongxue.cfood.domain.obj.Object
import xyz.nietongxue.cfood.domain.obj.ObjectService
import xyz.nietongxue.cfood.domain.product.ProductService
import xyz.nietongxue.cfood.domain.routing.RoutingService

/**
 * 本地日期时间 - JS 环境简化实现
 */
data class LocalDateTime(
    val year: Int,
    val month: Int,
    val day: Int,
    val hour: Int = 0,
    val minute: Int = 0,
    val second: Int = 0
) {
    companion object {
        fun now(): LocalDateTime {
            val d = JsInterop.createDate()
            return LocalDateTime(
                year = d.getFullYear(),
                month = d.getMonth() + 1,
                day = d.getDate(),
                hour = d.getHours(),
                minute = d.getMinutes(),
                second = d.getSeconds()
            )
        }
    }
    
    fun plusHours(hours: Int): LocalDateTime {
        // 使用 JavaScript Date 对象进行时间计算
        val d = JsInterop.createDate()
        d.setFullYear(year, month - 1, day)
        d.setHours(hour + hours, minute, second)
        
        return LocalDateTime(
            year = d.getFullYear(),
            month = d.getMonth() + 1,
            day = d.getDate(),
            hour = d.getHours(),
            minute = d.getMinutes(),
            second = d.getSeconds()
        )
    }
}

/**
 * 订单状态
 */
@OptIn(ExperimentalJsExport::class)
@JsExport
sealed class OrderState {
    object Waiting : OrderState()
    object Processing : OrderState()
    object Finished : OrderState()
}

/**
 * 订单行
 */
@OptIn(ExperimentalJsExport::class)
@JsExport
class OrderLine(
    override val id: Id = v7(),
    val productCode: String,
    val quantity: Int
) : HasId {
    fun satisfy(objectService: ObjectService, productService: ProductService, objects: List<Object>): Boolean {
        val productId = productService.getByCode(productCode)?.id ?: return false
        return objects.count { it.productId == productId } == quantity
    }
}

/**
 * 创建订单行的工厂函数（供 JS 调用）
 */
@JsExport
fun createOrderLine(productCode: String, quantity: Int): OrderLine {
    return OrderLine(productCode = productCode, quantity = quantity)
}

/**
 * 订单
 */
@OptIn(ExperimentalJsExport::class)
@JsExport
class Order(
    override val id: Id = v7(),
    val code: String,
    val lines: List<OrderLine>,
    val requiredTime: LocalDateTime,
    var state: OrderState
) : HasId {
    fun satisfy(objectService: ObjectService, productService: ProductService, objects: List<Object>): Boolean {
        return lines.all { it.satisfy(objectService, productService = productService, objects) }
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
        state = OrderState.Waiting
    )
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
@OptIn(ExperimentalJsExport::class)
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
        return orders.filter { it.state == OrderState.Waiting }
    }

    fun accept(order: Order) {
        orders.add(order)
        orderEvent(order)
    }

    fun orderEvent(order: Order) {
        listener?.orderChangeEvent(order)
    }

    fun finish(order: Order) {
        order.state = OrderState.Finished
    }
}


