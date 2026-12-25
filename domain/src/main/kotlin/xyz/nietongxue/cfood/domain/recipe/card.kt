package xyz.nietongxue.cfood.domain.recipe

import xyz.nietongxue.cfood.domain.base.Id
import xyz.nietongxue.cfood.domain.base.v7
import xyz.nietongxue.cfood.domain.events.ActionLogging
import xyz.nietongxue.cfood.domain.facility.Gate
import xyz.nietongxue.cfood.domain.story.CardBase
import xyz.nietongxue.cfood.domain.story.Faction
import xyz.nietongxue.cfood.domain.world.Names.FACILITY
import xyz.nietongxue.cfood.domain.world.Names.GATE
import xyz.nietongxue.cfood.domain.world.World

data class RecipeCard(
    val recipe: Recipe = recipeExample,
    override val id: Id = v7()
) : CardBase(id) {
    override val faction: Faction = Faction.Positive
    override val brief: String
        get() = "菜谱卡"
    override val description: String
        get() = "菜谱进入 - " + recipe.dishes.joinToString("、") { it.product }

    override fun apply(world: World): Any? {
        with(world) {
            val gateId = (stuffService.getStuff("$FACILITY:type:$GATE") as Gate).id
            recipeService.inputRecipe(recipe)
            ActionLogging.shop(gateId, "菜谱进入。", listOf())
        }
        return null
    }
}
