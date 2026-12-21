package xyz.nietongxue.cfood.domain.story

import xyz.nietongxue.cfood.domain.base.ReadableStream
import xyz.nietongxue.cfood.domain.customer.*
import xyz.nietongxue.cfood.domain.events.ActionLogging
import xyz.nietongxue.cfood.domain.events.LogRecord
import xyz.nietongxue.cfood.domain.materials.MaterialCard
import xyz.nietongxue.cfood.domain.materials.MaterialEntry
import xyz.nietongxue.cfood.domain.recipe.RecipeCard
import xyz.nietongxue.cfood.domain.recipe.recipeExample
import xyz.nietongxue.cfood.domain.staff.StaffCard
import xyz.nietongxue.cfood.domain.world.World
import xyz.nietongxue.cfood.domain.world.setupMap
import xyz.nietongxue.cfood.domain.world.setupProducts
import xyz.nietongxue.cfood.domain.world.world
import xyz.nietongxue.cfood.visible.Visible
import xyz.nietongxue.cfood.visible.VisibleInLine
import xyz.nietongxue.cfood.visible.VisibleService

private const val CARD_RELATIVE_TIME = 20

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
        val card = StaffCard(getStaffName().single())
        world!!.cardsService.push(card, CARD_RELATIVE_TIME)
    }

    fun inputMaterial() {
        val card = MaterialCard(
            listOf(
                MaterialEntry("TOMATO", 10),
                MaterialEntry("EGG", 10),
            )
        )
        world!!.cardsService.push(card, CARD_RELATIVE_TIME)
    }


    fun inputCustomer() {
        val card = CustomerCard(getNames().single(), ProductWish("TOMATO_EGG"))
        world!!.cardsService.push(card, CARD_RELATIVE_TIME)
    }

    fun inputLikingCustomer() {
        val card = CustomerCard(
            "SWEET",
            LikingWish(Liking(LikingValue.of(LikingDimensions.SWEET, 0.9f)))
        )
        world!!.cardsService.push(card, CARD_RELATIVE_TIME)
    }


    fun inputRecipe() {
        val card = RecipeCard(recipeExample)
        world!!.cardsService.push(card, CARD_RELATIVE_TIME)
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