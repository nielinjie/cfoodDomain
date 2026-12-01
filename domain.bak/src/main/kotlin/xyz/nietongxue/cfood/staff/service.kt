package xyz.nietongxue.cfood.staff

import xyz.nietongxue.cfood.move.Movable
import xyz.nietongxue.common.base.HasId
import xyz.nietongxue.common.base.HasName


interface Staff : Movable, HasId, HasName


class StaffService {
    val staff = mutableListOf<Staff>()
    fun getStaff(id: String): Staff? = staff.find { it.id == id }
}