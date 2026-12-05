package xyz.nietongxue.cfood.domain.staff

import kotlin.js.ExperimentalJsExport
import kotlin.js.JsExport
import xyz.nietongxue.cfood.domain.base.HasId
import xyz.nietongxue.cfood.domain.base.HasName
import xyz.nietongxue.cfood.domain.move.Movable

/**
 * 员工接口
 */
@JsExport
interface Staff : Movable, HasId, HasName

/**
 * 员工服务
 */

class StaffService {
    val staff = mutableListOf<Staff>()

    fun getStaff(id: String): Staff? = staff.find { it.id == id }
    fun getStaffByName(name: String): Staff? = staff.find { it.name == name }
    fun getStaffByType(value: String): List<Staff> {
        return when (value.lowercase()) {
            "waiter" -> staff.filterIsInstance<Waiter>()
            "carrier" -> staff.filterIsInstance<Carrier>()
            else -> staff.filter { it::class.js.name == value }
        }
    }


}

