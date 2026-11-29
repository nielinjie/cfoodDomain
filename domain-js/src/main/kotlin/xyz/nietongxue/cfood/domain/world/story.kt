package xyz.nietongxue.cfood.domain.world

import xyz.nietongxue.cfood.domain.events.ActionLogging
import xyz.nietongxue.cfood.domain.events.LogRecord
import xyz.nietongxue.cfood.domain.location.XY
import xyz.nietongxue.cfood.domain.order.LocalDateTime
import xyz.nietongxue.cfood.domain.order.Order
import xyz.nietongxue.cfood.domain.order.OrderLine
import xyz.nietongxue.cfood.domain.order.OrderState

@JsExport
val story = Story()

@JsExport
class Story {
    var world: World? = null
    fun start(mapJson: String, productsJson: String) {
        world = World()
        world!!.setupMap(mapJson)
        world!!.setupProducts(productsJson)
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
    fun inputOrder(){
        with(world!!) {
            val order = Order(
                code = "TOMATO_EGG_ORDER", lines = listOf(
                    OrderLine(productCode = "TOMATO_EGG", quantity = 3)
                ), requiredTime = LocalDateTime.now().plusHours(12), state = OrderState.Waiting
            )
            orderService.accept(order)
        }
    }

    fun actionLogging() :Array<LogRecord> {
        return ActionLogging.getRecords()
    }
}