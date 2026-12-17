package xyz.nietongxue.cfood.domain.world

import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import xyz.nietongxue.cfood.domain.base.Duration
import xyz.nietongxue.cfood.domain.base.Version
import xyz.nietongxue.cfood.domain.base.v7
import xyz.nietongxue.cfood.domain.customer.LikingDimensions
import xyz.nietongxue.cfood.domain.customer.LikingValue
import xyz.nietongxue.cfood.domain.events.ActionLogging
import xyz.nietongxue.cfood.domain.facility.Gate
import xyz.nietongxue.cfood.domain.facility.Port as FacilityPort
import xyz.nietongxue.cfood.domain.facility.Storage
import xyz.nietongxue.cfood.domain.facility.Table
import xyz.nietongxue.cfood.domain.location.Position
import xyz.nietongxue.cfood.domain.location.Size
import xyz.nietongxue.cfood.domain.location.XY
import xyz.nietongxue.cfood.domain.map.SimpleMap
import xyz.nietongxue.cfood.domain.materials.BOM
import xyz.nietongxue.cfood.domain.materials.BOMLine
import xyz.nietongxue.cfood.domain.product.Product
import xyz.nietongxue.cfood.domain.product.ProductType
import xyz.nietongxue.cfood.domain.routing.Routing
import xyz.nietongxue.cfood.domain.routing.RoutingLine
import xyz.nietongxue.cfood.domain.routing.RoutingOperation
import xyz.nietongxue.cfood.domain.staff.Staff
import xyz.nietongxue.cfood.domain.station.Station

/**
 * 游戏地图声明
 */

@Serializable
data class GameMapDeclare(
    val width: Int,
    val height: Int
)

/**
 * 工作站声明
 */

@Serializable
data class FacilityDeclare(
    val name: String,
    val type: String,
    val location: LocationDeclare,
    val size: Size,
    val ports: List<PortDeclare>
)

/**
 * 员工声明
 */

@Serializable
data class StaffDeclare(
    val name: String,
    val type: String,
    val location: LocationDeclare
)

/**
 * 位置声明
 */
@Serializable
data class LocationDeclare(
    val x: Int,
    val y: Int
)

/**
 * 端口声明
 */
@Serializable
data class PortDeclare(
    val refX: Int = 0,
    val refY: Int = 0,
    val name: String
)


/**
 * 世界声明
 */
@Serializable
data class WorldDeclare(
    val facilities: List<FacilityDeclare>,
    val staffs: List<StaffDeclare>,
    val map: GameMapDeclare
)

/**
 * 产品/工艺/BOM 声明（products.json 根对象）
 */
@Serializable
private data class ProductsDeclare(
    val products: List<ProductDeclare>,
    val routings: List<RoutingDeclare>,
    val boms: List<BomDeclare>
)

@Serializable
private data class ProductDeclare(
    val id: String,
    val name: String,
    val code: String,
    val type: String,
    val unit: String = "",
    val likingTags: List<LikingTagDeclare> = listOf()
)

/**
 * 口味标签声明：dimension 为 [LikingDimensions.dimension]，score 超出取值范围时会被收束
 */
@Serializable
private data class LikingTagDeclare(
    val dimension: String,
    val score: Float
)

@Serializable
private data class RoutingDeclare(
    val id: String,
    val productId: String,
    val lines: List<RoutingLineDeclare>
)

@Serializable
private data class RoutingLineDeclare(
    val id: String,
    val operation: RoutingOperationDeclare,
    val quantity: Int
)

@Serializable
private data class RoutingOperationDeclare(
    val id: String,
    val code: String,
    val name: String,
    /** 单位：秒，与 products.json 中的 time 字段一致 */
    val time: Int,
    val productId: String,
    val actionDescription: String = ""
)

@Serializable
private data class BomDeclare(
    val id: String,
    val productId: String,
    val lines: List<BomLineDeclare>,
    val version: VersionDeclare = VersionDeclare()
)

@Serializable
private data class BomLineDeclare(
    val id: String,
    val componentId: String,
    val quantity: Int
)

@Serializable
private data class VersionDeclare(
    val version: Int = 0
)

/**
 * 声明 JSON 解码配置：忽略多余字段，缺失必需字段仍然报错
 */
private val declareJson = Json {
    ignoreUnknownKeys = true
}

private val facilityTypes = listOf("Stove", "Counter", "Storage", "Table", "Gate")
private val staffTypes = listOf("Carrier", "Waiter")

fun World.setupFromDeclare(worldDeclare: WorldDeclare) {
    val localMap = SimpleMap(worldDeclare.map.width, worldDeclare.map.height)
    this.localMap = localMap

    worldDeclare.facilities.forEach { station ->
        val id = v7()
        val facilityPorts = station.ports.map { p ->
            FacilityPort(
                refPosition = Position(p.refX, p.refY),
                name = p.name,
                facilityId = id
            )
        }
        when (station.type) {
            // Stove、Counter 都是 Station 上的 job，用 jobNames 声明
            "Stove", "Counter" -> {
                houseService.facilities.add(
                    Station(
                        id = id,
                        name = station.name,
                        jobNames = listOf(station.type.lowercase()),
                        location = XY(station.location.x, station.location.y),
                        size = station.size,
                        ports = facilityPorts,
                        world = this
                    ).also {
                        ActionLogging.world(it.id, "存在", listOf())
                    }
                )
            }

            "Storage" -> {

                houseService.facilities.add(
                    Storage(
                        id = id,
                        name = station.name,
                        location = XY(station.location.x, station.location.y),
                        size = station.size,
                        ports = facilityPorts
                    ).also {
                        ActionLogging.world(it.id, "存在", listOf())
                    }
                )
            }

            "Table" -> {

                houseService.facilities.add(
                    Table(
                        id = id,
                        name = station.name,
                        location = XY(station.location.x, station.location.y),
                        size = station.size,
                        ports = facilityPorts
                    ).also {
                        ActionLogging.world(it.id, "存在", listOf())
                    }
                )
            }

            "Gate" -> {

                houseService.facilities.add(
                    Gate(
                        id = id,
                        name = station.name,
                        location = XY(station.location.x, station.location.y),
                        size = station.size,
                        ports = facilityPorts
                    ).also {
                        ActionLogging.world(it.id, "存在", listOf())
                    }
                )
            }
        }
    }

    worldDeclare.staffs.forEach { staff ->
        when (staff.type) {
            // Carrier、Waiter 都是 Staff 上的 job，用 jobNames 声明
            "Carrier", "Waiter" -> {
                val employee = Staff(
                    name = staff.name,
                    jobNames = listOf(staff.type.lowercase()),
                    objectService = objectService,
                    logisticService = logisticService,
                    locationService = locationService,
                    world = this
                )
                employee.location = XY(staff.location.x, staff.location.y)
                ActionLogging.world(employee.id, "存在", listOf())
                staffService.staff.add(employee)
            }

            else -> {
                throw IllegalArgumentException("Unknown staff type: ${staff.type}")
            }
        }
    }
}

fun World.setupMap(json: String) {
    val worldDeclare = try {
        declareJson.decodeFromString<WorldDeclare>(json)
    } catch (e: SerializationException) {
        throw IllegalArgumentException("Failed to parse map.json: ${e.message}", e)
    }

    val mapDeclare = worldDeclare.map
    if (mapDeclare.width <= 0 || mapDeclare.height <= 0) {
        throw IllegalArgumentException(
            "Invalid map.json: map dimensions must be positive, got ${mapDeclare.width}x${mapDeclare.height}"
        )
    }

    worldDeclare.facilities.forEachIndexed { index, facility ->
        if (facility.type !in facilityTypes) {
            throw IllegalArgumentException(
                "Facility[$index] (${facility.name}): invalid type '${facility.type}', must be one of $facilityTypes"
            )
        }
        if (facility.size.width <= 0 || facility.size.height <= 0) {
            throw IllegalArgumentException(
                "Facility[$index] (${facility.name}): size must be positive, " +
                        "got ${facility.size.width}x${facility.size.height}"
            )
        }
    }
    requireUniqueNames(worldDeclare.facilities.map { it.name }, "station")

    worldDeclare.staffs.forEachIndexed { index, staff ->
        if (staff.type !in staffTypes) {
            throw IllegalArgumentException(
                "Staff[$index] (${staff.name}): invalid type '${staff.type}', must be one of $staffTypes"
            )
        }
    }
    requireUniqueNames(worldDeclare.staffs.map { it.name }, "staff")

    this.setupFromDeclare(worldDeclare)
}

fun World.setupProducts(json: String) {
    val declare = try {
        declareJson.decodeFromString<ProductsDeclare>(json)
    } catch (e: SerializationException) {
        throw IllegalArgumentException("Failed to parse products.json: ${e.message}", e)
    }

    val products = declare.products.mapIndexed { index, item ->
        Product(
            id = item.id,
            name = item.name,
            code = item.code,
            type = productTypeOf(item.type, index, item.name),
            likingTags = item.likingTags.map { likingValueOf(it, index, item.name) },
        )
    }

    val routings = declare.routings.map { item ->
        Routing(
            id = item.id,
            productId = item.productId,
            lines = item.lines.map { line ->
                RoutingLine(
                    id = line.id,
                    operation = RoutingOperation(
                        id = line.operation.id,
                        code = line.operation.code,
                        name = line.operation.name,
                        time = Duration(line.operation.time.toLong()),
                        productId = line.operation.productId,
                        actionDescription = line.operation.actionDescription
                    ),
                    quantity = line.quantity
                )
            }
        )
    }

    val boms = declare.boms.map { item ->
        BOM(
            id = item.id,
            productId = item.productId,
            lines = item.lines.map { line ->
                BOMLine(
                    id = line.id,
                    componentId = line.componentId,
                    quantity = line.quantity
                )
            },
            version = Version(item.version.version)
        )
    }

    // 清空并添加数据
    productService.products.clear()
    productService.products.addAll(products)

    routingService.routingList.clear()
    routingService.routingList.addAll(routings)

    bomService.boms.clear()
    bomService.boms.addAll(boms)
}

private fun productTypeOf(type: String, index: Int, name: String): ProductType = when (type) {
    "FINISHED" -> ProductType.FINISHED
    "INTERMEDIATE" -> ProductType.INTERMEDIATE
    "RAW" -> ProductType.RAW
    else -> throw IllegalArgumentException(
        "Product[$index] ($name): invalid type '$type', must be one of [FINISHED, INTERMEDIATE, RAW]"
    )
}

/**
 * 把口味标签声明转成 [LikingValue]：维度名必须已定义，分值收束到该维度的取值范围。
 */
private fun likingValueOf(tag: LikingTagDeclare, index: Int, name: String): LikingValue {
    val dimension = LikingDimensions.byDimension(tag.dimension)
        ?: throw IllegalArgumentException(
            "Product[$index] ($name): unknown liking dimension '${tag.dimension}', " +
                    "must be one of ${LikingDimensions.entries.map { it.dimension }}"
        )
    return LikingValue.of(dimension, tag.score)
}

private fun requireUniqueNames(names: List<String>, kind: String) {
    val duplicates = names.groupingBy { it }.eachCount().filter { it.value > 1 }
    if (duplicates.isNotEmpty()) {
        throw IllegalArgumentException("Duplicate $kind names found: ${duplicates.keys.joinToString(", ")}")
    }
}
