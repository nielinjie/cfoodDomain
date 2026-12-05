package xyz.nietongxue.cfood.domain.staff

import kotlin.js.ExperimentalJsExport
import kotlin.js.JsExport
import xyz.nietongxue.cfood.domain.base.HasId
import xyz.nietongxue.cfood.domain.base.HasName
import xyz.nietongxue.cfood.domain.move.Movable

/**
 * 员工接口
 */
@OptIn(ExperimentalJsExport::class)
@JsExport
interface Staff : Movable, HasId, HasName

/**
 * 员工服务
 */
@OptIn(ExperimentalJsExport::class)
@JsExport
class StaffService {
    val staff = mutableListOf<Staff>()

    fun getStaff(id: String): Staff? = staff.find { it.id == id }
    fun getStaffByName(name: String): Staff? = staff.find { it.name == name }
}

