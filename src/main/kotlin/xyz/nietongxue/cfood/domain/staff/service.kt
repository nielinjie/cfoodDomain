package xyz.nietongxue.cfood.domain.staff

import org.springframework.stereotype.Service
import xyz.nietongxue.cfood.domain.move.Movable
import xyz.nietongxue.common.base.HasId
import xyz.nietongxue.common.base.HasName


interface Staff : Movable, HasId, HasName


@Service
class StaffService {
    val staff = mutableListOf<Staff>()
    fun getStaff(id: String): Staff? = staff.find { it.id == id }
}