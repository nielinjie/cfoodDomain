package xyz.nietongxue.cfood

import xyz.nietongxue.cfood.domain.base.ReadableStream
import xyz.nietongxue.cfood.domain.base.v7
import xyz.nietongxue.cfood.domain.customer.Mouth
import xyz.nietongxue.cfood.domain.customer.WishOrder
import xyz.nietongxue.cfood.domain.events.ActionLogging
import xyz.nietongxue.cfood.domain.events.LogRecord
import xyz.nietongxue.cfood.domain.location.XY
import xyz.nietongxue.cfood.domain.order.OrderLine
import xyz.nietongxue.cfood.domain.staff.Staff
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

    fun inputStaff() {
        with(world!!) {
            val employee = Staff(
                name = "Alice",
                jobNames = listOf("carrier", "waiter"),
                objectService = objectService,
                logisticService = logisticService,
                locationService = locationService,
                world = this
            )
            employee.location = XY(1, 1)
            staffService.staff.add(employee)
            ActionLogging.world(employee.id, "存在", listOf())
        }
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

    /**
     * Action 日志流，订阅时先补发历史记录，之后实时推送新产生的记录
     */
    fun actionLoggingStream(): ReadableStream<LogRecord> {
        return ActionLogging.getRecordsStream()
    }

    fun visible(id: String): Visible? {
        return visibleService!!.visible(id)
    }
}