package xyz.nietongxue.cfood

import xyz.nietongxue.cfood.domain.base.ReadableStream
import xyz.nietongxue.cfood.domain.customer.*
import xyz.nietongxue.cfood.domain.events.ActionLogging
import xyz.nietongxue.cfood.domain.events.LogRecord
import xyz.nietongxue.cfood.domain.facility.gateLocation
import xyz.nietongxue.cfood.domain.facility.storageLocation
import xyz.nietongxue.cfood.domain.location.XY
import xyz.nietongxue.cfood.domain.recipe.recipeExample
import xyz.nietongxue.cfood.domain.staff.Staff
import xyz.nietongxue.cfood.domain.station.counterLocation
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
    private var visibleService: VisibleService? = null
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
            employee.location = counterLocation
            staffService.staff.add(employee)
            ActionLogging.world(employee.id, "存在", listOf())
        }
    }

    fun inputMaterial() {
        with(world!!) {
            objectService.inputByCode("TOMATO", 10, storageLocation)
            objectService.inputByCode("EGG", 10, storageLocation)
        }
    }


    fun inputCustomer() {
        with(world!!) {
            val customer = Mouth(

                name = "TE", world = this,
                wish = ProductWish("TOMATO_EGG"),
            )
            customer.location = gateLocation
            customer.state.inShop = true
            this.customerService.add(customer)
        }
    }

    fun inputLikingCustomer() {
        with(world!!) {
            val customer = Mouth(
                name = "SWEET", world = this,
                wish = LikingWish(Liking(LikingValue.of(LikingDimensions.SWEET, 0.9f))),
            )
            customer.state.inShop = true
            this.customerService.add(customer)
        }
    }


    fun inputRecipe() {
        world!!.recipeService.inputRecipe(recipeExample)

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