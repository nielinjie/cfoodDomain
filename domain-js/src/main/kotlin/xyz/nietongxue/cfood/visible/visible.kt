package xyz.nietongxue.cfood.visible

import xyz.nietongxue.cfood.domain.base.HasId
import xyz.nietongxue.cfood.domain.facility.Facility
import xyz.nietongxue.cfood.domain.obj.Object
import xyz.nietongxue.cfood.domain.product.Product
import xyz.nietongxue.cfood.domain.staff.Staff
import xyz.nietongxue.cfood.domain.world.World

@JsExport
data class Visible(val id: String, val text: String)

class VisibleService(val world: World) {

    fun getStuffById(id: String): Any? {
        return (
                world.productService.getById(id) ?: world.objectService.get(id)
                ?: world.houseService.getFacility(id)
                ?: world.staffService.getStaff(id))
    }

    fun visible(id: String): Visible? {
        return this.getStuffById(id)?.let {
            (it as? HasId)?.let {
                Visible(
                    it.id, when (it) {
                        is Object -> world.productService.getById(it.productId)?.name ?: "(unknow object)"
                        is Staff -> it.name
                        is Facility -> it.name
                        is Product -> it.name
                        else -> "unknow stuff"
                    }
                )
            }
        }
    }
}