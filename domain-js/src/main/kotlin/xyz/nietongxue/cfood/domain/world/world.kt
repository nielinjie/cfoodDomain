package xyz.nietongxue.cfood.domain.world

import xyz.nietongxue.cfood.domain.action.Actor
import xyz.nietongxue.cfood.domain.events.ActionLogging
import xyz.nietongxue.cfood.domain.facility.HouseService
import xyz.nietongxue.cfood.domain.facility.Storage
import xyz.nietongxue.cfood.domain.json.JsonUtils
import xyz.nietongxue.cfood.domain.location.Position
import xyz.nietongxue.cfood.domain.location.Size
import xyz.nietongxue.cfood.domain.location.XY
import xyz.nietongxue.cfood.domain.logistic.LogisticService
import xyz.nietongxue.cfood.domain.map.GameMap
import xyz.nietongxue.cfood.domain.map.SimpleMap
import xyz.nietongxue.cfood.domain.materials.BOMService
import xyz.nietongxue.cfood.domain.obj.ObjectService
import xyz.nietongxue.cfood.domain.orchestrate.OrchestrateService
import xyz.nietongxue.cfood.domain.order.OrderService
import xyz.nietongxue.cfood.domain.product.ProductService
import xyz.nietongxue.cfood.domain.routing.RoutingService
import xyz.nietongxue.cfood.domain.staff.Carrier
import xyz.nietongxue.cfood.domain.staff.StaffService
import xyz.nietongxue.cfood.domain.station.Counter
import xyz.nietongxue.cfood.domain.station.Station
import xyz.nietongxue.cfood.domain.station.Stove
import xyz.nietongxue.cfood.domain.facility.Port as FacilityPort


val world = World()

/**
 * World - 世界主类，整合所有服务
 */
@OptIn(ExperimentalJsExport::class)
@JsExport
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

    init {
        orderService.listener = orchestrateService
    }

    fun setupFromDeclare(worldDeclare: WorldDeclare) {
        val localMap = SimpleMap(worldDeclare.map.width, worldDeclare.map.height)
        this.localMap = localMap
        
        worldDeclare.stations.forEach { station ->
            when (station.type) {
                "Stove" -> {
                    val facilityPorts = station.ports.map { p ->
                        FacilityPort(
                            refPosition = Position(p.refX, p.refY),
                            name = p.name,
                            facility = null!! // 需要后续设置
                        )
                    }
                    houseService.facilities.add(
                        Stove(
                            name = station.name,
                            location = XY(station.location.x, station.location.y),
                            size = station.size,
                            ports = facilityPorts,
                            objectService = objectService,
                            orchestrateService = orchestrateService,
                            logisticService = logisticService,
                            world = this
                        ).also { it.init() }
                    )
                }
                "Counter" -> {
                    val facilityPorts = station.ports.map { p ->
                        FacilityPort(
                            refPosition = Position(p.refX, p.refY),
                            name = p.name,
                            facility = null!! // 需要后续设置
                        )
                    }
                    houseService.facilities.add(
                        Counter(
                            name = station.name,
                            location = XY(station.location.x, station.location.y),
                            size = station.size,
                            ports = facilityPorts,
                            objectService = objectService,
                            orderService = orderService,
                            productService = objectService.productService,
                            world = this
                        ).also { it.init() }
                    )
                }
                "Storage" -> {
                    val facilityPorts = station.ports.map { p ->
                        FacilityPort(
                            refPosition = Position(p.refX, p.refY),
                            name = p.name,
                            facility = null!! // 需要后续设置
                        )
                    }
                    houseService.facilities.add(
                        Storage(
                            name = station.name,
                            location = XY(station.location.x, station.location.y),
                            size = station.size,
                            ports = facilityPorts
                        )
                    )
                }
            }
        }
        
        worldDeclare.staffs.forEach { staff ->
            when (staff.type) {
                "Carrier" -> {
                    val carrier = Carrier(
                        name = staff.name,
                        objectService = objectService,
                        logisticService = logisticService,
                        world = this
                    )
                    carrier.location = XY(staff.location.x, staff.location.y)
                    carrier.init()
                    staffService.staff.add(carrier)
                }
                "Waiter" -> {
                    // Waiter 类暂未实现，暂时当作 Carrier 处理
                    val carrier = Carrier(
                        name = staff.name,
                        objectService = objectService,
                        logisticService = logisticService,
                        world = this
                    )
                    carrier.location = XY(staff.location.x, staff.location.y)
                    carrier.init()
                    staffService.staff.add(carrier)
                }
                else -> {
                    throw IllegalArgumentException("Unknown staff type: ${staff.type}")
                }
            }
        }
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

    fun setupMap(json: String) {
        try {
            val tree = JsonUtils.parseJson(json)
            
            // 验证 JSON 根对象
            if (tree == null || tree == js("undefined")) {
                throw IllegalArgumentException("Invalid JSON: root object is null or undefined")
            }
            
            // 解析 map
            val mapData = tree["map"]
            if (mapData == null || mapData == js("undefined")) {
                throw IllegalArgumentException("Invalid map.json: missing 'map' field")
            }
            
            val width = mapData["width"] as? Int
            val height = mapData["height"] as? Int
            
            if (width == null) {
                throw IllegalArgumentException("Invalid map.json: 'map.width' must be an integer")
            }
            if (height == null) {
                throw IllegalArgumentException("Invalid map.json: 'map.height' must be an integer")
            }
            if (width <= 0 || height <= 0) {
                throw IllegalArgumentException("Invalid map.json: map dimensions must be positive, got ${width}x${height}")
            }
            
            val mapDeclare = GameMapDeclare(width, height)
            
            // 解析 stations
            val stationsRaw = tree["stations"]
            if (stationsRaw == null || stationsRaw == js("undefined")) {
                throw IllegalArgumentException("Invalid map.json: missing 'stations' field")
            }
            
            @Suppress("UNCHECKED_CAST")
            val stationsArray = stationsRaw as? Array<dynamic>
                ?: throw IllegalArgumentException("Invalid map.json: 'stations' must be an array")
            
            val stations = stationsArray.mapIndexed { index, station ->
                try {
                    // 验证必需字段
                    val name = station["name"] as? String
                        ?: throw IllegalArgumentException("Station[$index]: missing 'name' field")
                    
                    val type = station["type"] as? String
                        ?: throw IllegalArgumentException("Station[$index] ($name): missing 'type' field")
                    
                    // 验证 type 值
                    if (type !in listOf("Stove", "Counter", "Storage")) {
                        throw IllegalArgumentException("Station[$index] ($name): invalid type '$type', must be one of [Stove, Counter, Storage]")
                    }
                    
                    // 验证 location
                    val locationData = station["location"]
                    if (locationData == null || locationData == js("undefined")) {
                        throw IllegalArgumentException("Station[$index] ($name): missing 'location' field")
                    }
                    
                    val locX = locationData["x"] as? Int
                        ?: throw IllegalArgumentException("Station[$index] ($name): 'location.x' must be an integer")
                    val locY = locationData["y"] as? Int
                        ?: throw IllegalArgumentException("Station[$index] ($name): 'location.y' must be an integer")
                    
                    // 验证 size
                    val sizeData = station["size"]
                    if (sizeData == null || sizeData == js("undefined")) {
                        throw IllegalArgumentException("Station[$index] ($name): missing 'size' field")
                    }
                    
                    val sizeWidth = sizeData["width"] as? Int
                        ?: throw IllegalArgumentException("Station[$index] ($name): 'size.width' must be an integer")
                    val sizeHeight = sizeData["height"] as? Int
                        ?: throw IllegalArgumentException("Station[$index] ($name): 'size.height' must be an integer")
                    
                    if (sizeWidth <= 0 || sizeHeight <= 0) {
                        throw IllegalArgumentException("Station[$index] ($name): size must be positive, got ${sizeWidth}x${sizeHeight}")
                    }
                    
                    // 验证 ports
                    val portsRaw = station["ports"]
                    if (portsRaw == null || portsRaw == js("undefined")) {
                        throw IllegalArgumentException("Station[$index] ($name): missing 'ports' field")
                    }
                    
                    @Suppress("UNCHECKED_CAST")
                    val portsArray = portsRaw as? Array<dynamic>
                        ?: throw IllegalArgumentException("Station[$index] ($name): 'ports' must be an array")
                    
                    val ports = portsArray.mapIndexed { portIndex, port ->
                        val portName = port["name"] as? String
                            ?: throw IllegalArgumentException("Station[$index] ($name), Port[$portIndex]: missing 'name' field")
                        
                        val refX = port["refX"] as? Int ?: 0
                        val refY = port["refY"] as? Int ?: 0
                        
                        PortDeclare(refX = refX, refY = refY, name = portName)
                    }
                    
                    StationDeclare(
                        name = name,
                        type = type,
                        location = LocationDeclare(x = locX, y = locY),
                        size = Size(width = sizeWidth, height = sizeHeight),
                        ports = ports
                    )
                } catch (e: IllegalArgumentException) {
                    throw e
                } catch (e: Exception) {
                    throw IllegalArgumentException("Station[$index]: failed to parse - ${e.message}", e)
                }
            }
            
            // 验证 station 名称唯一性
            val stationNames = stations.map { it.name }
            val duplicateNames = stationNames.groupingBy { it }.eachCount().filter { it.value > 1 }
            if (duplicateNames.isNotEmpty()) {
                throw IllegalArgumentException("Duplicate station names found: ${duplicateNames.keys.joinToString(", ")}")
            }
            
            // 解析 staffs
            val staffsRaw = tree["staffs"]
            if (staffsRaw == null || staffsRaw == js("undefined")) {
                throw IllegalArgumentException("Invalid map.json: missing 'staffs' field")
            }
            
            @Suppress("UNCHECKED_CAST")
            val staffsArray = staffsRaw as? Array<dynamic>
                ?: throw IllegalArgumentException("Invalid map.json: 'staffs' must be an array")
            
            val staffs = staffsArray.mapIndexed { index, staff ->
                try {
                    val name = staff["name"] as? String
                        ?: throw IllegalArgumentException("Staff[$index]: missing 'name' field")
                    
                    val type = staff["type"] as? String
                        ?: throw IllegalArgumentException("Staff[$index] ($name): missing 'type' field")
                    
                    if (type !in listOf("Carrier", "Waiter")) {
                        throw IllegalArgumentException("Staff[$index] ($name): invalid type '$type', must be one of [Carrier, Waiter]")
                    }
                    
                    val locationData = staff["location"]
                    if (locationData == null || locationData == js("undefined")) {
                        throw IllegalArgumentException("Staff[$index] ($name): missing 'location' field")
                    }
                    
                    val locX = locationData["x"] as? Int
                        ?: throw IllegalArgumentException("Staff[$index] ($name): 'location.x' must be an integer")
                    val locY = locationData["y"] as? Int
                        ?: throw IllegalArgumentException("Staff[$index] ($name): 'location.y' must be an integer")
                    
                    StaffDeclare(
                        name = name,
                        type = type,
                        location = LocationDeclare(x = locX, y = locY)
                    )
                } catch (e: IllegalArgumentException) {
                    throw e
                } catch (e: Exception) {
                    throw IllegalArgumentException("Staff[$index]: failed to parse - ${e.message}", e)
                }
            }
            
            // 验证 staff 名称唯一性
            val staffNames = staffs.map { it.name }
            val duplicateStaffNames = staffNames.groupingBy { it }.eachCount().filter { it.value > 1 }
            if (duplicateStaffNames.isNotEmpty()) {
                throw IllegalArgumentException("Duplicate staff names found: ${duplicateStaffNames.keys.joinToString(", ")}")
            }
            
            val worldDeclare = WorldDeclare(stations, staffs, mapDeclare)
            
            this.setupFromDeclare(worldDeclare)
            
        } catch (e: IllegalArgumentException) {
            throw e
        } catch (e: Exception) {
            throw IllegalArgumentException("Failed to parse map.json: ${e.message}", e)
        }
    }

    fun setupProducts(json: String) {
        try {
            val tree = JsonUtils.parseJson(json)
            
            // 验证 JSON 根对象
            if (tree == null || tree == js("undefined")) {
                throw IllegalArgumentException("Invalid JSON: root object is null or undefined")
            }
            
            // 解析 products
            val productsRaw = tree["products"]
            if (productsRaw == null || productsRaw == js("undefined")) {
                throw IllegalArgumentException("Invalid products.json: missing 'products' field")
            }
            
            @Suppress("UNCHECKED_CAST")
            val productsArray = productsRaw as? Array<dynamic>
                ?: throw IllegalArgumentException("Invalid products.json: 'products' must be an array")
            
            val products = productsArray.mapIndexed { index, item ->
                try {
                    // 手动解析 Product 对象
                    val id = item["id"] as? String
                        ?: throw IllegalArgumentException("Product[$index]: missing 'id' field")
                    val name = item["name"] as? String
                        ?: throw IllegalArgumentException("Product[$index] ($id): missing 'name' field")
                    val code = item["code"] as? String
                        ?: throw IllegalArgumentException("Product[$index] ($name): missing 'code' field")
                    val typeStr = item["type"] as? String
                        ?: throw IllegalArgumentException("Product[$index] ($name): missing 'type' field")
                    val unit = item["unit"] as? String ?: ""
                    
                    // 转换字符串为枚举
                    val type = when (typeStr) {
                        "FINISHED" -> xyz.nietongxue.cfood.domain.product.ProductType.FINISHED
                        "INTERMEDIATE" -> xyz.nietongxue.cfood.domain.product.ProductType.INTERMEDIATE
                        "RAW" -> xyz.nietongxue.cfood.domain.product.ProductType.RAW
                        else -> throw IllegalArgumentException(
                            "Product[$index] ($name): invalid type '$typeStr', must be one of [FINISHED, INTERMEDIATE, RAW]"
                        )
                    }
                    
                    xyz.nietongxue.cfood.domain.product.Product(
                        id = id,
                        name = name,
                        code = code,
                        type = type,
                        unit = unit
                    )
                } catch (e: IllegalArgumentException) {
                    throw e
                } catch (e: Exception) {
                    throw IllegalArgumentException("Product[$index]: failed to parse - ${e.message}", e)
                }
            }
            
            // 解析 routings
            val routingsRaw = tree["routings"]
            if (routingsRaw == null || routingsRaw == js("undefined")) {
                throw IllegalArgumentException("Invalid products.json: missing 'routings' field")
            }
            
            @Suppress("UNCHECKED_CAST")
            val routingsArray = routingsRaw as? Array<dynamic>
                ?: throw IllegalArgumentException("Invalid products.json: 'routings' must be an array")
            
            val routings = routingsArray.mapIndexed { index, item ->
                try {
                    val id = item["id"] as? String
                        ?: throw IllegalArgumentException("Routing[$index]: missing 'id' field")
                    val productId = item["productId"] as? String
                        ?: throw IllegalArgumentException("Routing[$index] ($id): missing 'productId' field")
                    
                    val linesRaw = item["lines"]
                    if (linesRaw == null || linesRaw == js("undefined")) {
                        throw IllegalArgumentException("Routing[$index] ($id): missing 'lines' field")
                    }
                    
                    @Suppress("UNCHECKED_CAST")
                    val linesArray = linesRaw as? Array<dynamic>
                        ?: throw IllegalArgumentException("Routing[$index] ($id): 'lines' must be an array")
                    
                    val lines = linesArray.mapIndexed { lineIndex, lineItem ->
                        val lineId = lineItem["id"] as? String
                            ?: throw IllegalArgumentException("Routing[$index], Line[$lineIndex]: missing 'id' field")
                        
                        val quantity = lineItem["quantity"] as? Int
                            ?: throw IllegalArgumentException("Routing[$index], Line[$lineIndex]: missing 'quantity' field")
                        
                        // 解析 operation
                        val opRaw = lineItem["operation"]
                        if (opRaw == null || opRaw == js("undefined")) {
                            throw IllegalArgumentException("Routing[$index], Line[$lineIndex]: missing 'operation' field")
                        }
                        
                        val opId = opRaw["id"] as? String
                            ?: throw IllegalArgumentException("Routing[$index], Line[$lineIndex]: operation missing 'id' field")
                        val opCode = opRaw["code"] as? String
                            ?: throw IllegalArgumentException("Routing[$index], Line[$lineIndex]: operation missing 'code' field")
                        val opName = opRaw["name"] as? String
                            ?: throw IllegalArgumentException("Routing[$index], Line[$lineIndex]: operation missing 'name' field")
                        val opTime = opRaw["time"] as? Int
                            ?: throw IllegalArgumentException("Routing[$index], Line[$lineIndex]: operation missing 'time' field")
                        val opProductId = opRaw["productId"] as? String
                            ?: throw IllegalArgumentException("Routing[$index], Line[$lineIndex]: operation missing 'productId' field")
                        val opActionDesc = opRaw["actionDescription"] as? String ?: ""
                        
                        val operation = xyz.nietongxue.cfood.domain.routing.RoutingOperation(
                            id = opId,
                            code = opCode,
                            name = opName,
                            time = xyz.nietongxue.cfood.domain.routing.Duration.ofSeconds(opTime.toLong()),
                            productId = opProductId,
                            actionDescription = opActionDesc
                        )
                        
                        xyz.nietongxue.cfood.domain.routing.RoutingLine(
                            id = lineId,
                            operation = operation,
                            quantity = quantity
                        )
                    }
                    
                    xyz.nietongxue.cfood.domain.routing.Routing(
                        id = id,
                        productId = productId,
                        lines = lines
                    )
                } catch (e: IllegalArgumentException) {
                    throw e
                } catch (e: Exception) {
                    throw IllegalArgumentException("Routing[$index]: failed to parse - ${e.message}", e)
                }
            }
            
            // 解析 boms
            val bomsRaw = tree["boms"]
            if (bomsRaw == null || bomsRaw == js("undefined")) {
                throw IllegalArgumentException("Invalid products.json: missing 'boms' field")
            }
            
            @Suppress("UNCHECKED_CAST")
            val bomsArray = bomsRaw as? Array<dynamic>
                ?: throw IllegalArgumentException("Invalid products.json: 'boms' must be an array")
            
            val boms = bomsArray.mapIndexed { index, item ->
                try {
                    val id = item["id"] as? String
                        ?: throw IllegalArgumentException("BOM[$index]: missing 'id' field")
                    val productId = item["productId"] as? String
                        ?: throw IllegalArgumentException("BOM[$index] ($id): missing 'productId' field")
                    
                    val linesRaw = item["lines"]
                    if (linesRaw == null || linesRaw == js("undefined")) {
                        throw IllegalArgumentException("BOM[$index] ($id): missing 'lines' field")
                    }
                    
                    @Suppress("UNCHECKED_CAST")
                    val linesArray = linesRaw as? Array<dynamic>
                        ?: throw IllegalArgumentException("BOM[$index] ($id): 'lines' must be an array")
                    
                    val lines = linesArray.mapIndexed { lineIndex, lineItem ->
                        val lineId = lineItem["id"] as? String
                            ?: throw IllegalArgumentException("BOM[$index], Line[$lineIndex]: missing 'id' field")
                        val componentId = lineItem["componentId"] as? String
                            ?: throw IllegalArgumentException("BOM[$index], Line[$lineIndex]: missing 'componentId' field")
                        val quantity = lineItem["quantity"] as? Int
                            ?: throw IllegalArgumentException("BOM[$index], Line[$lineIndex]: missing 'quantity' field")
                        
                        xyz.nietongxue.cfood.domain.materials.BOMLine(
                            id = lineId,
                            componentId = componentId,
                            quantity = quantity
                        )
                    }
                    
                    // 解析 version
                    val versionRaw = item["version"]
                    val version = if (versionRaw != null && versionRaw != js("undefined")) {
                        val versionNum = versionRaw["version"] as? Int ?: 0
                        xyz.nietongxue.cfood.domain.base.Version(versionNum)
                    } else {
                        xyz.nietongxue.cfood.domain.base.Version(0)
                    }
                    
                    xyz.nietongxue.cfood.domain.materials.BOM(
                        id = id,
                        productId = productId,
                        lines = lines,
                        version = version
                    )
                } catch (e: IllegalArgumentException) {
                    throw e
                } catch (e: Exception) {
                    throw IllegalArgumentException("BOM[$index]: failed to parse - ${e.message}", e)
                }
            }
            
            // 清空并添加数据
            productService.products.clear()
            productService.products.addAll(products)
            
            routingService.routingList.clear()
            routingService.routingList.addAll(routings)
            
            bomService.boms.clear()
            bomService.boms.addAll(boms)
            
        } catch (e: IllegalArgumentException) {
            throw e
        } catch (e: Exception) {
            throw IllegalArgumentException("Failed to parse products.json: ${e.message}", e)
        }
    }
}

/**
 * 世界声明
 */
@OptIn(ExperimentalJsExport::class)
@JsExport
data class WorldDeclare(
    val stations: List<StationDeclare>,
    val staffs: List<StaffDeclare>,
    val map: GameMapDeclare
)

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
