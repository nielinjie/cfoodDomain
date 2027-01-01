package xyz.nietongxue.cfood.domain.world

import xyz.nietongxue.cfood.domain.action.Actor
import xyz.nietongxue.cfood.domain.base.Time
import xyz.nietongxue.cfood.domain.customer.CustomerService
import xyz.nietongxue.cfood.domain.deliver.DeliverService
import xyz.nietongxue.cfood.domain.events.ActionLogging
import xyz.nietongxue.cfood.domain.facility.HouseService
import xyz.nietongxue.cfood.domain.location.LocationService
import xyz.nietongxue.cfood.domain.logistic.LogisticService
import xyz.nietongxue.cfood.domain.map.GameMap
import xyz.nietongxue.cfood.domain.materials.BOMService
import xyz.nietongxue.cfood.domain.obj.ObjectService
import xyz.nietongxue.cfood.domain.orchestrate.OrchestrateService
import xyz.nietongxue.cfood.domain.order.OrderService
import xyz.nietongxue.cfood.domain.order.OrderingService
import xyz.nietongxue.cfood.domain.product.ProductService
import xyz.nietongxue.cfood.domain.recipe.RecipeService
import xyz.nietongxue.cfood.domain.routing.RoutingService
import xyz.nietongxue.cfood.domain.staff.StaffService
import xyz.nietongxue.cfood.domain.story.CardsService
import xyz.nietongxue.cfood.domain.story.Sheet


var world: World? = null

/**
 * World - 世界主类，整合所有服务
 */


class World {

    private val timeListeners = mutableListOf<TimeListener>()

    val sheet: Sheet = Sheet(this)
    val productService: ProductService = ProductService()
    val bomService: BOMService = BOMService(productService)
    val routingService: RoutingService = RoutingService()
    val orderService: OrderService = OrderService(productService, routingService, bomService)
    val orchestrateService: OrchestrateService = OrchestrateService(
        productService,
        routingService,
        bomService,
        orderService
    )
    val objectService: ObjectService = ObjectService(productService)
    val logisticService: LogisticService = LogisticService()
    val staffService: StaffService = StaffService(this)
    val houseService: HouseService = HouseService(this)
    var localMap: GameMap? = null  // @JsExport 会自动保持属性名
    val actionLogging: ActionLogging = ActionLogging  // 暴露 ActionLogging
    val stuffService = StuffService(this)
    val locationService = LocationService(this)
    val deliverService = DeliverService(this)
    val customerService = CustomerService(this)
    val orderingService = OrderingService(this)
    val recipeService = RecipeService(this)
    val cardsService = CardsService(this)
    var time: Time = Time(0)


    fun addTimeListener(listener: TimeListener) {
        if (!timeListeners.contains(listener)) {
            timeListeners.add(listener)
        }
    }

    init {
        world = this
    }


    /**
     * 获取设施列表（返回 JavaScript 数组）
     */
    @Suppress("UNUSED")
    fun getFacilities(): Array<dynamic> {
        return houseService.facilities.toTypedArray().unsafeCast<Array<dynamic>>()
    }

    /**
     * 获取员工列表（返回 JavaScript 数组）
     */
    @Suppress("UNUSED")
    fun getStaffList(): Array<dynamic> {
        return staffService.staff.toTypedArray().unsafeCast<Array<dynamic>>()
    }

    fun tick() {


        timeListeners.forEach { it.onTick(time) }
        if (time.isYearBegin()) {
            timeListeners.forEach { it.onYearBegin(time) }
        }
        if (time.isSeasonBegin()) {
            timeListeners.forEach { it.onSeasonBegin(time) }
        }
        if (time.isDayBegin()) {
            timeListeners.forEach { it.onDayBegin(time) }
        }
        if (time.isHourBegin()) {
            timeListeners.forEach { it.onHourBegin(time) }
        }
        time = time.next()
    }

    fun getStuff(value: StuffStr): Any? {
        return stuffService.getStuff(value)
    }
}


interface TimeListener {
    fun onTick(time: Time) {}
    fun onHourBegin(time: Time) {}
    fun onDayBegin(time: Time) {}
    fun onSeasonBegin(time: Time) {}
    fun onYearBegin(time: Time) {}
}

interface HasActors : TimeListener {
    fun getActors(): List<Actor>
    override fun onTick(time: Time) {
        getActors().forEach { it.tick() }
    }
}