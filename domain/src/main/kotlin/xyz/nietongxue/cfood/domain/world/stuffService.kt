package xyz.nietongxue.cfood.domain.world

class StuffService(val world: World) {
    fun getStuffById(id: String): Any? {
        return (
                world.productService.getById(id) ?: world.objectService.getIncludingDestroyed(id)
                ?: world.houseService.getFacility(id)
                ?: world.staffService.getStaff(id)) ?: world.orderService.getById(id)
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
        if (parts.size != 3){
            return this.getStuffById(uri) ?: this.getStuffByName(uri)
        }
        require(parts.size == 3) { "Invalid uri: $uri, expected 'type:key:value'" }
        val (type, key, value) = parts
        return when (type) {
            "staff" -> when (key) {
                "id" -> world.staffService.getStaff(value)
                "name" -> world.staffService.getStaffByName(value)
                else -> unsupported(uri, key)
            }

            "facility" -> when (key) {
                "id" -> world.houseService.getFacility(value)
                "name" -> world.houseService.getFacilityByName(value)
                else -> unsupported(uri, key)
            }

            "product" -> when (key) {
                "id" -> world.productService.getById(value)
                "name" -> world.productService.getByName(value)
                "code" -> world.productService.getByCode(value)
                else -> unsupported(uri, key)
            }

            // 物品没有名字，只能用 id 查找（含已销毁的）
            "object", "obj" -> when (key) {
                "id" -> world.objectService.getIncludingDestroyed(value)
                else -> unsupported(uri, key)
            }

            "order" -> when (key) {
                "id" -> world.orderService.getById(value)
                else -> unsupported(uri, key)
            }

            else -> unsupported(uri, key)
        }
    }

    private fun unsupported(uri: String, key: String): Nothing {
        throw IllegalArgumentException(
            "Unsupported uri: $uri (key: $key), supported types are [staff, facility, product, object, order]"
        )
    }
}
