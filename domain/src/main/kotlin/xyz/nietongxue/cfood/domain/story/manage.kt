package xyz.nietongxue.cfood.domain.story

import xyz.nietongxue.cfood.domain.base.Id
import xyz.nietongxue.cfood.domain.base.v7
import xyz.nietongxue.cfood.domain.world.World

class SlotRestoreCard(
    override val brief: String = "卡槽复原",
    override val description: String = "将卡槽中的容量复原",
    override val id: Id = v7(),
    override val faction: Faction = Faction.Neutral,
    override val level: String = "1"
) : Card {
    override fun apply(world: World): Any? {
        world.cardsService.slot.restore()
        return null
    }
}