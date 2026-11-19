package xyz.nietongxue.cfood

import com.fasterxml.jackson.module.kotlin.readValue
import xyz.nietongxue.cfood.action.Actor
import xyz.nietongxue.cfood.facility.HouseService
import xyz.nietongxue.cfood.facility.Port
import xyz.nietongxue.cfood.facility.Storage
import xyz.nietongxue.cfood.logistic.LogisticService
import xyz.nietongxue.cfood.map.GameMap
import xyz.nietongxue.cfood.map.SimpleMap
import xyz.nietongxue.cfood.staff.Carrier
import xyz.nietongxue.cfood.staff.StaffService
import xyz.nietongxue.cfood.station.Counter
import xyz.nietongxue.cfood.station.Station
import xyz.nietongxue.cfood.station.Stove
import xyz.nietongxue.common.json.defaultOM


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
    var localMap: GameMap? = null,
) {

    init {
        orderService.listener = orchestrateService
    }


    fun setupFromDeclare(worldDeclare: WorldDeclare) {
        val localMap = SimpleMap(worldDeclare.map.width, worldDeclare.map.height)
        this.localMap = localMap
        worldDeclare.stations.forEach {
            when (it.type) {
                "Stove" -> {
                    houseService.facilities.add(
                        Stove(
                            name = it.name,
                            orchestrateService = orchestrateService,
                            objectService = objectService,
                            logisticService = logisticService,
                            world = this,
                            size = it.size,
                            ports = it.ports,
                            location = Location.XY(it.location.x, it.location.y)
                        ).also { s ->
                            s.init()
                        }
                    )
                }

                "Counter" -> {
                    houseService.facilities.add(
                        Counter(
                            name = it.name,
                            location = Location.XY(it.location.x, it.location.y),
                            size = it.size,
                            ports = it.ports,
                            objectService = objectService,
                            orderService = orderService,
                            productService = objectService.productService,
                            world = this
                        ).also {
                            it.init()
                        }
                    )
                }

                "Storage" -> {
                    houseService.facilities.add(
                        Storage(
                            name = it.name,
                            location = Location.XY(it.location.x, it.location.y),
                            size = it.size,
                            ports = it.ports,
                        )
                    )
                }

            }
        }
        worldDeclare.staffs.forEach {
            staffService.staff.add(
                when (it.type) {
                    "Carrier" -> {
                        Carrier(
                            name = it.name,
                            objectService = objectService,
                            logisticService = logisticService,
                            world = this
                        ).also { c ->
                            c.location = Location.XY(it.location.x, it.location.y)
                            c.init()
                        }
                    }

                    else -> error("Unknown staff type: ${it.type}")
                }
            )
        }
    }

    fun getStation(name: String): Station? {
        return houseService.facilities.filterIsInstance<Station>().firstOrNull { it.name == name }
    }

    fun tick() {
        staffService.staff.forEach {
            (it as? Actor)?.tick()
        }
        houseService.facilities.forEach {
            (it as? Actor)?.tick()
        }
    }

    fun setupMap(json: String) {
        val world = defaultOM.readValue<WorldDeclare>(json)
        this.setupFromDeclare(world)
    }

    fun setupProducts(json: String) {
        val tree = defaultOM.readTree(json)
        val products = tree["products"].map {
            defaultOM.treeToValue(it, Product::class.java)
        }
        val routings = tree["routings"].map {
            defaultOM.treeToValue(it, Routing::class.java)
        }
        val bom = tree["boms"].map {
            defaultOM.treeToValue(it, BOM::class.java)
        }
        productService.products.clear()
        productService.products.addAll(products)
        routingService.routingList.clear()
        routingService.routingList.addAll(routings)
        bomService.boms.clear()
        bomService.boms.addAll(bom)

    }


}

data class WorldDeclare(
    val stations: List<StationDeclare>,
    val staffs: List<StaffDeclare>,
    val map: GameMapDeclare
)


data class GameMapDeclare(
    val width: Int,
    val height: Int,
)

data class StationDeclare(
    val name: String,
    val type: String,
    val location: LocationDeclare,
    val size: Size,
    val ports: List<Port>,
)

data class StaffDeclare(
    val name: String,
    val type: String,
    val location: LocationDeclare,
)


data class LocationDeclare(
    val x: Int,
    val y: Int,
)