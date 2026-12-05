package xyz.nietongxue.cfood.domain.world

import xyz.nietongxue.cfood.domain.action.Actor
import xyz.nietongxue.cfood.domain.deliver.DeliverService
import xyz.nietongxue.cfood.domain.events.ActionLogging
import xyz.nietongxue.cfood.domain.facility.HouseService
import xyz.nietongxue.cfood.domain.location.LocationService
import xyz.nietongxue.cfood.domain.location.Size
import xyz.nietongxue.cfood.domain.logistic.LogisticService
import xyz.nietongxue.cfood.domain.map.GameMap
import xyz.nietongxue.cfood.domain.materials.BOMService
import xyz.nietongxue.cfood.domain.obj.ObjectService
import xyz.nietongxue.cfood.domain.orchestrate.OrchestrateService
import xyz.nietongxue.cfood.domain.order.OrderService
import xyz.nietongxue.cfood.domain.product.ProductService
import xyz.nietongxue.cfood.domain.routing.RoutingService
import xyz.nietongxue.cfood.domain.staff.StaffService
import xyz.nietongxue.cfood.domain.station.Station


val world = World()

/**
 * World - 世界主类，整合所有服务
 */

class World(
    val productService: ProductService = ProductService(),
    val bomService: BOMService = BOMService(productService),
    val routingService: RoutingService = RoutingService(),
    val orderService: OrderService = OrderService(productService, routingService, bomService),
    val orchestrateService: OrchestrateService = OrchestrateService(
        productService,
        routingService,
        bomService,
        orderService
    ),
    val objectService: ObjectService = ObjectService(productService),
    val logisticService: LogisticService = LogisticService(),
    val staffService: StaffService = StaffService(),
    val houseService: HouseService = HouseService(),
    var localMap: GameMap? = null,  // @JsExport 会自动保持属性名
    val actionLogging: ActionLogging = ActionLogging  // 暴露 ActionLogging
) {
    val stuffService = StuffService(this)
    val locationService = LocationService(this)
    val deliverService = DeliverService(this)
    init {
        orderService.listener = orchestrateService
    }

    fun getStation(name: String): Station? {
        return houseService.facilities.filterIsInstance<Station>().firstOrNull { it.name == name }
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
        try {
            staffService.staff.forEach {
                (it as? Actor)?.tick()
            }
            houseService.facilities.forEach {
                (it as? Actor)?.tick()
            }
        }catch (e: Exception){
            console.error("catching at tick top",e.message)
        }
    }
}

/**
 * 游戏地图声明
 */
@OptIn(ExperimentalJsExport::class)
@JsExport
data class GameMapDeclare(
    val width: Int,
    val height: Int
)

/**
 * 工作站声明
 */
@OptIn(ExperimentalJsExport::class)
@JsExport
data class StationDeclare(
    val name: String,
    val type: String,
    val location: LocationDeclare,
    val size: Size,
    val ports: List<PortDeclare>
)

/**
 * 员工声明
 */
@OptIn(ExperimentalJsExport::class)
@JsExport
data class StaffDeclare(
    val name: String,
    val type: String,
    val location: LocationDeclare
)

/**
 * 位置声明
 */
@OptIn(ExperimentalJsExport::class)
@JsExport
data class LocationDeclare(
    val x: Int,
    val y: Int
)

/**
 * 端口声明
 */
@OptIn(ExperimentalJsExport::class)
@JsExport
data class PortDeclare(
    val refX: Int,
    val refY: Int,
    val name: String
)
