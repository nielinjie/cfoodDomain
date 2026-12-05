package xyz.nietongxue.cfood.domain.order

import xyz.nietongxue.cfood.domain.base.HasId
import xyz.nietongxue.cfood.domain.base.Id
import xyz.nietongxue.cfood.domain.base.LocalDateTime
import xyz.nietongxue.cfood.domain.base.v7
import xyz.nietongxue.cfood.domain.facility.Table
import xyz.nietongxue.cfood.domain.materials.BOMService
import xyz.nietongxue.cfood.domain.obj.Object
import xyz.nietongxue.cfood.domain.product.ProductService
import xyz.nietongxue.cfood.domain.routing.RoutingService
import xyz.nietongxue.cfood.domain.world.world


/**
 * 订单状态
 */
interface OrderState {

    /**
     * 接收一批对象
     *
     * @return (新状态, 本次产生的分配记录, 未使用的对象)
     */
    fun accept(
        objs: List<Object>,
        productService: ProductService
    ): Triple<OrderState, List<ObjectAssigned>, List<Object>> {
        val remain = mutableListOf<Object>()
        val newObjects = mutableMapOf<String, List<Object>>().also { it.putAll(objectsByLines) }
        val newSatisfied = mutableListOf<ObjectAssigned>()
        objs.forEach { obj ->
            val findLine = order.findLineByProduct(obj.productId, productService)
            if (findLine == null) {
                remain.add(obj)
            } else {
                // 基于本次已累积的结果判断，保证同一批中的多个对象都能被分配
                val lineObjects = newObjects[findLine.id] ?: listOf()
                if (findLine.satisfied(productService, lineObjects)) {
                    remain.add(obj)
                } else {
                    newObjects[findLine.id] = lineObjects + obj
                    newSatisfied.add(ObjectAssigned(obj.id, order.id, findLine.id))
                }
            }
        }
        return Triple(
            when {
                satisfy(newObjects) -> OrderState.Finished(newObjects, order)
                else -> OrderState.Processing(newObjects, order)
            }, newSatisfied, remain
        )

    }

    fun satisfy(): Boolean = satisfy(objectsByLines)

    fun satisfy(objects: Map<String, List<Object>>): Boolean {
        return order.lines.all { line ->
            (objects[line.id]?.size ?: 0) == line.quantity
        }
    }

    val objectsByLines: Map<String, List<Object>> // 订单行对应的对象列表
    val order: Order

    fun objectsToLine(): Map<String, String> {
        return objectsByLines.flatMap { entry ->
            entry.value.map { obj ->
                obj.id to entry.key
            }
        }.toMap()
    } // object id -> orderLine id


    data class Processing(
        override val objectsByLines: Map<String, List<Object>>, // 订单行对应的对象列表
        override val order: Order
    ) : OrderState

    data class Finished(
        override val objectsByLines: Map<String, List<Object>>,
        override val order: Order
    ) : OrderState {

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
        val product = productService.getById(productId) ?: return null
        return lines.find { it.productCode == product.code }
    }
}


/**
 * 创建订单的工厂函数（供 JS 调用）
 */
@JsExport
fun createOrder(code: String, lines: List<OrderLine>, requiredTime: LocalDateTime, table: Table? = null): Order {
    return Order(
        code = code,
        lines = lines,
        requiredTime = requiredTime,
    ).also {
        // 预先为每个订单行初始化空的对象列表
        it.state = OrderState.Processing(it.lines.associate { line -> line.id to emptyList() }, it)
        if (table != null) world!!.deliverService.locationOfOrder[it.id] = table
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

data class ObjectAssigned(val objectId: Id, val orderId: Id, val orderLineId: Id)

/**
 * 订单服务
 */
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
        return orders.filter { it.state !is OrderState.Finished }
    }

    fun add(order: Order) {
        orders.add(order)
        orderEvent(order)
    }

    fun orderEvent(order: Order) {
        listener?.orderChangeEvent(order)
    }


    fun accept(objects: List<Object>): List<ObjectAssigned> {
        require(objects.all {
            it.id !in objectsUsed().keys
        })
        val orders = this.orders.filter {
            it.state !is OrderState.Finished
        }
        var newAssigned = listOf<ObjectAssigned>()
        var remain = objects // 上一个订单未使用的对象，交给下一个订单继续匹配
        for (order in orders) {
            if (remain.isEmpty()) break
            val (newState, assigned, newRemain) = order.state!!.accept(remain, productService)
            order.state = newState
            orderEvent(order)
            newAssigned = newAssigned + assigned
            remain = newRemain
        }
        return newAssigned
    }

    fun objectsUsed(): Map<String, String> {//object id -> order id{
        return orders.flatMap { order ->
            order.state!!.objectsToLine().toList()
        }.toMap()
    }
}


