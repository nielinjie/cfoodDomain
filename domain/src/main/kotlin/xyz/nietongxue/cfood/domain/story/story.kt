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
import xyz.nietongxue.cfood.visible.CardVisible
import xyz.nietongxue.cfood.visible.CardVisibleService
import xyz.nietongxue.cfood.visible.Visible
import xyz.nietongxue.cfood.visible.VisibleInLine
import xyz.nietongxue.cfood.visible.VisibleService

private const val CARD_RELATIVE_TIME = 20L

@JsExport
val story = Story()

@JsExport
class Story {
    private var visibleService: VisibleService? = null
    private var cardVisibleService: CardVisibleService? = null
    fun start(mapJson: String, productsJson: String) {
        World()
        world!!.setupMap(mapJson)
        world!!.setupProducts(productsJson)
        world!!.cardsService.schedule()
        visibleService = VisibleService(world!!)
        cardVisibleService = CardVisibleService(world!!)
    }

    fun run() {
        world!!.tick()
    }

    fun inputCustomer() {
        val card = CustomerCard(getNames().single(), ProductWish("TOMATO_EGG"))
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
        return cardVisibleService!!.cardsLine()
    }

    fun cardsPackage(): List<CardVisible> {
        return world!!.cardsService.inPackage().map {
            cardVisibleService!!.cardVisible(it)
        }
    }

    fun cardsSlot(): List<CardVisible> {
        return world!!.cardsService.inSlot().map {
            cardVisibleService!!.cardVisible(it)
        }
    }

    fun cardSlotVisible(): String {
        return cardVisibleService!!.slot()
    }

    fun useCard(id: String): Boolean {
        world!!.cardsService.useInPackage(id)
        return true //TODO 是否使用成功，slot 的机制设计还没定。
    }

    fun reorderCards(ids: List<String>) {
        world!!.cardsService.reorderInPackage(ids)
    }
}