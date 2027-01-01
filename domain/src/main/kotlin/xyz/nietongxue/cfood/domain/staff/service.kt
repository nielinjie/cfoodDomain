package xyz.nietongxue.cfood.domain.staff

import xyz.nietongxue.cfood.domain.action.Actor
import kotlin.js.ExperimentalJsExport
import kotlin.js.JsExport
import xyz.nietongxue.cfood.domain.base.HasId
import xyz.nietongxue.cfood.domain.base.HasName
import xyz.nietongxue.cfood.domain.move.Movable
import xyz.nietongxue.cfood.domain.world.HasActors
import xyz.nietongxue.cfood.domain.world.World


/**
 * 员工服务
 */

class StaffService(val world: World) : HasActors {
    val staff = mutableListOf<Staff>()

    fun getStaff(id: String): Staff? = staff.find { it.id == id }
    fun getStaffByName(name: String): Staff? = staff.find { it.name == name }

    fun getStaffByType(type: String): List<Staff> {
        return when (type.lowercase()) {
            "carrier" -> staffOfJob("carrier")
            "waiter" -> staffOfJob("waiter")
            else -> emptyList()
        }
    }

    init {
        world.addTimeListener(this)
    }

    /**
     * 按 job 名找员工 - carrier、waiter 都是 Staff 的 job
     */
    private fun staffOfJob(jobName: String): List<Staff> {
        return staff.filter { employee -> employee.jobNames.any { it.equals(jobName, ignoreCase = true) } }
    }

    override fun getActors(): List<Actor> {
        return staff
    }


}

