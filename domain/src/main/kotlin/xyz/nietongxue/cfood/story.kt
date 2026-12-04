package xyz.nietongxue.cfood

import xyz.nietongxue.cfood.domain.base.LocalDateTime
import xyz.nietongxue.cfood.domain.events.ActionLogging
import xyz.nietongxue.cfood.domain.events.LogRecord
import xyz.nietongxue.cfood.domain.location.XY
import xyz.nietongxue.cfood.domain.order.Order
import xyz.nietongxue.cfood.domain.order.OrderLine
import xyz.nietongxue.cfood.domain.order.OrderState
import xyz.nietongxue.cfood.domain.world.World
import xyz.nietongxue.cfood.visible.Visible
import xyz.nietongxue.cfood.visible.VisibleService

@JsExport
val story = Story()

@JsExport
class Story {
    var world: World? = null
    var visibleService: VisibleService? = null
    fun start(mapJson: String, productsJson: String) {

        world = World()
        world!!.setupMap(mapJson)
        world!!.setupProducts(productsJson)
        visibleService = VisibleService(world!!)
    }

    fun run() {
        world!!.tick()
    }

    fun inputMaterial() {
        with(world!!) {
            objectService.inputByCode("TOMATO", 10, XY(100, 10))
            objectService.inputByCode("EGG", 10, XY(100, 10))
        }
    }

    fun inputOrder() {
        with(world!!) {
            val order = Order(
                code = "TOMATO_EGG_ORDER", lines = listOf(
                    OrderLine(productCode = "TOMATO_EGG", quantity = 3)
                ), requiredTime = LocalDateTime.now().plusHours(12),
            ).also { it.state = OrderState.Waiting(it) }
            orderService.add(order)
        }
    }

    fun actionLogging(): Array<LogRecord> {
        return ActionLogging.getRecords()
    }

    fun visible(id: String): Visible? {
        return visibleService!!.visible(id)
    }
}