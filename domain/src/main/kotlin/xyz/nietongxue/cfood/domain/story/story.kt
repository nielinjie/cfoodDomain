package xyz.nietongxue.cfood.domain.story

import xyz.nietongxue.cfood.domain.base.ReadableStream
import xyz.nietongxue.cfood.domain.customer.*
import xyz.nietongxue.cfood.domain.events.ActionLogging
import xyz.nietongxue.cfood.domain.events.LogRecord
import xyz.nietongxue.cfood.domain.facility.Gate
import xyz.nietongxue.cfood.domain.facility.Storage
import xyz.nietongxue.cfood.domain.facility.gateLocation
import xyz.nietongxue.cfood.domain.facility.storageLocation
import xyz.nietongxue.cfood.domain.recipe.recipeExample
import xyz.nietongxue.cfood.domain.staff.Staff
import xyz.nietongxue.cfood.domain.station.counterLocation
import xyz.nietongxue.cfood.domain.world.Names.FACILITY
import xyz.nietongxue.cfood.domain.world.Names.GATE
import xyz.nietongxue.cfood.domain.world.Names.STORAGE
import xyz.nietongxue.cfood.domain.world.World
import xyz.nietongxue.cfood.domain.world.setupMap
import xyz.nietongxue.cfood.domain.world.setupProducts
import xyz.nietongxue.cfood.domain.world.world
import xyz.nietongxue.cfood.visible.Visible
import xyz.nietongxue.cfood.visible.VisibleInLine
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
                name = getStaffName().single(),
                jobNames = listOf("carrier", "waiter"),
                objectService = objectService,
                logisticService = logisticService,
                locationService = locationService,
                world = this
            )
            employee.location = counterLocation
            staffService.staff.add(employee)
            ActionLogging.shop(employee.id, "存在", listOf())
        }
    }

    fun inputMaterial() {
        with(world!!) {
            val storageId = (stuffService.getStuff("$FACILITY:type:$STORAGE") as Storage).id
            objectService.inputByCode("TOMATO", 10, storageLocation)
            objectService.inputByCode("EGG", 10, storageLocation)
            actionLogging.shop(storageId, "原材料进入。", listOf())
        }
    }


    fun inputCustomer() {
//        with(world!!) {
//            val gateId = (stuffService.getStuff("$FACILITY:type:$GATE") as Gate).id
//            val customer = Mouth(
//
//                name = getNames().single(), world = this,
//                wish = ProductWish("TOMATO_EGG"),
//            )
//            customer.location = gateLocation
//            customer.state.inShop = true
//            this.customerService.add(customer)
//            ActionLogging.story(gateId, "顾客进入。", listOf(customer.id))
//        }
        val card = CustomerCard( getNames().single(), ProductWish("TOMATO_EGG"))
        world!!.cardsService.push(card,20)
    }

    fun inputLikingCustomer() {
        with(world!!) {
            val gateId = (stuffService.getStuff("$FACILITY:type:$GATE") as Gate).id

            val customer = Mouth(
                name = "SWEET", world = this,
                wish = LikingWish(Liking(LikingValue.of(LikingDimensions.SWEET, 0.9f))),
            )
            customer.state.inShop = true
            this.customerService.add(customer)
            ActionLogging.shop(gateId, "顾客进入。", listOf(customer.id))

        }
    }


    fun inputRecipe() {
        with(world!!) {
            val gateId = (stuffService.getStuff("$FACILITY:type:$GATE") as Gate).id
            recipeService.inputRecipe(recipeExample)
            ActionLogging.shop(gateId, "菜谱进入。", listOf())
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
    fun cardsLine(): List<VisibleInLine> {
        return visibleService!!.cardsLine()
    }
}