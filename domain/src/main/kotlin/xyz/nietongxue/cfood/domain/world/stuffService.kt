package xyz.nietongxue.cfood.domain.world

import xyz.nietongxue.cfood.domain.world.Names.CUSTOMER
import xyz.nietongxue.cfood.domain.world.Names.ORDER
import xyz.nietongxue.cfood.domain.world.Names.PRODUCT


object Names {
    const val STAFF = "staff"
    const val FACILITY = "facility"
    const val PRODUCT = "product"
    const val OBJECT = "object"
    const val ORDER = "order"
    const val COUNTER = "counter"
    const val GATE = "gate"
    const val STORAGE = "storage"
    const val TABLE = "table"
    const val STOVE = "stove"
    const val WAITER = "waiter"
    const val CARRIER = "carrier"
    const val CUSTOMER = "customer"

}
/**
 * Stuff 软定位 string。
 * 依次进行 寻找 ：uri - id -name
 * 如果以上三种方式都找不到，则返回 null
 * uri： 类似 staff:id:123 或者 staff:name:张三
 * @see [StuffService.getStuff]
 */

typealias StuffStr = String

fun facilityAndId(id: String): StuffStr {
    return "facility:id:$id"
}

fun facilityAndName(name: String): StuffStr {
    return "facility:name:$name"
}


class StuffService(val world: World) {


    fun getStuff(value: StuffStr): Any? {
        return getStuffByUri(value)
    }

    fun getStuffById(id: String): Any? {
        return world.productService.getById(id) ?: world.objectService.getIncludingDestroyed(id)
        ?: world.houseService.getFacility(id)
        ?: world.staffService.getStaff(id) ?: world.orderService.getById(id)
        ?: world.customerService.getCustomer(id)
    }

    fun getStuffByName(name: String): Any? {
        return world.houseService.getFacilityByName(name) ?: world.staffService.getStaffByName(name)
    }

    /**
     * 根据 URI 获取stuff
     * URI 格式为 type:key:value，value 中允许包含冒号
     * 比如：staff:id:xxxx
     * 比如：staff:name:xxxx
     * 比如：facility:id:xxxx
     */
    fun getStuffByUri(uri: String): Any? {
        val parts = uri.split(":", limit = 3)
        if (parts.size != 3) {
            return this.getStuffById(uri) ?: this.getStuffByName(uri)
        }
        require(parts.size == 3) { "Invalid uri: $uri, expected 'type:key:value'" }
        val (type, key, value) = parts
        return when (type) {
            Names.STAFF -> when (key) {
                "id" -> world.staffService.getStaff(value)
                "name" -> world.staffService.getStaffByName(value)
                "type" -> world.staffService.getStaffByType(value).singleOrNull()
                else -> unsupported(uri, key)
            }

            Names.FACILITY -> when (key) {
                "id" -> world.houseService.getFacility(value)
                "name" -> world.houseService.getFacilityByName(value)
                "type" -> world.houseService.getFacilityByType(value).singleOrNull()
                else -> unsupported(uri, key)
            }

            PRODUCT -> when (key) {
                "id" -> world.productService.getById(value)
                "name" -> world.productService.getByName(value)
                "code" -> world.productService.getByCode(value)
                else -> unsupported(uri, key)
            }

            // 物品没有名字，只能用 id 查找（含已销毁的）
            Names.OBJECT -> when (key) {
                "id" -> world.objectService.getIncludingDestroyed(value)
                else -> unsupported(uri, key)
            }

            ORDER -> when (key) {
                "id" -> world.orderService.getById(value)
                else -> unsupported(uri, key)
            }

            CUSTOMER -> when (key) {
                "id" -> world.customerService.getCustomer(value)
                else -> unsupported(uri, key)
            }


            else -> unsupported(uri, key)
        }
    }

    private fun unsupported(uri: String, key: String): Nothing {
        throw IllegalArgumentException(
            "Unsupported uri: $uri (key: $key), supported types are [staff, facility, product, object, order, customer]"
        )
    }
}
