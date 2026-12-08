package xyz.nietongxue.cfood

import kotlinx.browser.window
import xyz.nietongxue.cfood.domain.base.LocalDateTime
import xyz.nietongxue.cfood.domain.base.v7
import xyz.nietongxue.cfood.domain.customer.CustomerHistory
import xyz.nietongxue.cfood.domain.customer.CustomerState
import xyz.nietongxue.cfood.domain.customer.Mouth
import xyz.nietongxue.cfood.domain.customer.WishOrder
import xyz.nietongxue.cfood.domain.events.ActionLogging
import xyz.nietongxue.cfood.domain.events.LogRecord
import xyz.nietongxue.cfood.domain.facility.Table
import xyz.nietongxue.cfood.domain.location.XY
import xyz.nietongxue.cfood.domain.order.OrderLine
import xyz.nietongxue.cfood.domain.world.World
import xyz.nietongxue.cfood.domain.world.setupMap
import xyz.nietongxue.cfood.domain.world.setupProducts
import xyz.nietongxue.cfood.domain.world.world
import xyz.nietongxue.cfood.visible.Visible
import xyz.nietongxue.cfood.visible.VisibleService

@JsExport
val story = Story()

@JsExport
class Story {
    var visibleService: VisibleService? = null
    fun start(mapJson: String, productsJson: String) {
        World()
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

//    fun inputOrder() {
//        with(world!!) {
//            val table = world!!.stuffService.getStuffByUri("facility:type:table") as Table
//            val order = orderService.createOrder(
//                lines = listOf(
//                    OrderLine(productCode = "TOMATO_EGG", quantity = 1)
//                ), requiredTime = LocalDateTime.now().plusHours(12), table.location
//            )
//            orderService.add(order)
//            orchestrateService.updatePlan()
//        }
//    }

    fun inputCustomer() {
        with(world!!) {
            val customer = Mouth(
                v7(), this,
                wishOrder = WishOrder(
                    listOf(
                        OrderLine(productCode = "TOMATO_EGG", quantity = 1)
                    )
                ),
            )
            this.customerService.add(customer)
        }
    }

    fun actionLogging(): Array<LogRecord> {
        return ActionLogging.getRecords()
    }

    fun visible(id: String): Visible? {
        return visibleService!!.visible(id)
    }
}