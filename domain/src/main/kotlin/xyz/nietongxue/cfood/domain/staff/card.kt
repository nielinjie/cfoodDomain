package xyz.nietongxue.cfood.domain.staff

import xyz.nietongxue.cfood.domain.base.Id
import xyz.nietongxue.cfood.domain.base.v7
import xyz.nietongxue.cfood.domain.events.ActionLogging
import xyz.nietongxue.cfood.domain.station.counterLocation
import xyz.nietongxue.cfood.domain.story.CardBase
import xyz.nietongxue.cfood.domain.story.Faction
import xyz.nietongxue.cfood.domain.world.World

data class StaffCard(
    val name: String,
    val jobNames: List<String> = listOf("carrier", "waiter"),
    override val id: Id = v7()
) : CardBase(id) {
    override val faction: Faction = Faction.Positive
    override val brief: String
        get() = "员工卡"
    override val description: String
        get() = "一个员工来了 - $name"

    override fun apply(world: World): Any? {
        with(world) {
            val employee = Staff(
                name = name,
                jobNames = jobNames,
                objectService = objectService,
                logisticService = logisticService,
                locationService = locationService,
                world = this
            )
            employee.location = counterLocation.plus(10,10)
            staffService.staff.add(employee)
            ActionLogging.shop(employee.id, "存在", listOf())
        }
        return null
    }
}
