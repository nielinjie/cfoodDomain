package xyz.nietongxue.cfood.domain.materials

import xyz.nietongxue.cfood.domain.base.Id
import xyz.nietongxue.cfood.domain.base.v7
import xyz.nietongxue.cfood.domain.events.ActionLogging
import xyz.nietongxue.cfood.domain.facility.Storage
import xyz.nietongxue.cfood.domain.facility.storageLocation
import xyz.nietongxue.cfood.domain.story.CardBase
import xyz.nietongxue.cfood.domain.story.Faction
import xyz.nietongxue.cfood.domain.world.Names.FACILITY
import xyz.nietongxue.cfood.domain.world.Names.STORAGE
import xyz.nietongxue.cfood.domain.world.World

data class MaterialEntry(val productCode: String, val quantity: Int)

data class MaterialCard(
    val entries: List<MaterialEntry>,
    override val id: Id = v7()
) : CardBase(id) {
    override val faction: Faction = Faction.Positive
    override val brief: String
        get() = "原料卡"
    override val description: String
        get() = "原材料进入 - " + entries.joinToString("、") { "${it.productCode} x${it.quantity}" }

    override fun apply(world: World): Any? {
        with(world) {
            val storageId = (stuffService.getStuff("$FACILITY:type:$STORAGE") as Storage).id
            entries.forEach {
                objectService.inputByCode(it.productCode, it.quantity, storageId, null)
            }
            actionLogging.shop(storageId, "原材料进入。", listOf())
        }
        return null
    }
}
