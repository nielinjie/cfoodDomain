package xyz.nietongxue.cfood.domain.recipe

import kotlinx.serialization.Serializable
import xyz.nietongxue.cfood.domain.base.Duration
import xyz.nietongxue.cfood.domain.base.Id
import xyz.nietongxue.cfood.domain.materials.BOM
import xyz.nietongxue.cfood.domain.materials.BOMLine
import xyz.nietongxue.cfood.domain.product.Product
import xyz.nietongxue.cfood.domain.product.ProductType
import xyz.nietongxue.cfood.domain.routing.Routing
import xyz.nietongxue.cfood.domain.routing.RoutingLine
import xyz.nietongxue.cfood.domain.routing.RoutingOperation
import xyz.nietongxue.cfood.domain.world.World


typealias ProductRef = String

@Serializable
data class Consume(
    /**
     * 在一个 recipeItem中，product可以是相对的，可能是：
     * 1. 一般 productCode
     * 2. 中间产物：
     *     1. “_“ 匿名中间产物，上一个工序的匿名产物。
     *     2. “_1/_2...” 指名中间产物。
     */
    val product: ProductRef,
    val quality: Int
)

@Serializable
data class Recipe(val dishes: List<Dish>)

@Serializable
data class Dish(
    /**
     * 必须是全局productCode。
     */
    val product: String,
    val steps: List<Step>

)

@Serializable
data class Step(
    /**
     * 在一个 recipeItem中，product可以是相对的，可能是：
     * 1. 一般 productCode
     * 2. 中间产物：
     *     1. “_“ 匿名中间产物
     *     2. “_1/_2...” 临时命名中间产物。
     */
    val product: ProductRef,
    val consume: List<Consume>,
    val description: String,
)

val recipeExample = Recipe(
    dishes = listOf(
        Dish(
            product = "TOMATO_EGG",
            steps = listOf(
                Step(
                    product = "_",
                    consume = listOf(
                        Consume("TOMATO",1),
                        Consume("EGG",1),
                    )
                    ,
                    description = """炒"""
                )
            )
        )
    )
)

/**
 * Recipe 未声明工序耗时，转换时先统一取默认值。
 */
private const val DEFAULT_STEP_SECONDS = 10L

class RecipeService(val world: World) {
    /**
     * 把 recipe 展开成系统中的 product / routing / bom：
     * 1. 每个 dish 对应一个成品 product，每个 step 对应一个中间产物 product（code = dish.product + step.product）；
     * 2. 每个中间产物生成一个 BOM，记录该步骤直接消耗的组件；
     * 3. 成品生成一个 BOM，记录所有步骤消耗的原料（中间产物不算，重复原料数量累加）；
     * 4. 成品生成一条 routing，每个 step 一行，operation.productId 指向该步骤产出的中间产物。
     */
    fun inputRecipe(recipe: Recipe) {
        recipe.dishes.forEach { inputDish(it) }
    }

    private fun inputDish(dish: Dish) {
        val productService = world.productService

        // 成品：code 是全局 productCode，已存在（如 products.json 中声明过）则复用，避免重复产品与断链
        val finished = productService.getByCode(dish.product)
            ?: Product(
                name = dish.product,
                code = dish.product,
                type = ProductType.FINISHED
            ).also { productService.save(it) }

        // 步骤产物：recipe 内的 product 是相对引用，拼上菜品 code 后作为全局 code
        val stepProducts = dish.steps.map { step ->
            val code = dish.product + step.product
            productService.getByCode(code)
                ?: Product(
                    name = step.description.ifBlank { code },
                    code = code,
                    type = ProductType.INTERMEDIATE
                ).also { productService.save(it) }
        }

        // 菜品内的相对引用表："_"、"_1" …… 指向本菜品的步骤产物
        val localRefs: Map<ProductRef, Product> = dish.steps.indices.associate { index ->
            dish.steps[index].product to stepProducts[index]
        }

        // 相对引用优先在菜品内解析，否则按全局 productCode 查找
        fun resolve(ref: ProductRef): Product {
            localRefs[ref]?.let { return it }
            return productService.getByCode(ref)
                ?: throw IllegalArgumentException(
                    "Dish ${dish.product}: cannot resolve product '$ref'"
                )
        }

        // 每个步骤产物的 BOM：本步骤消耗的组件
        dish.steps.forEachIndexed { index, step ->
            replaceBom(
                productId = stepProducts[index].id,
                lines = step.consume.map { consume ->
                    BOMLine(componentId = resolve(consume.product).id, quantity = consume.quality)
                }
            )
        }

        // 成品 BOM：各步骤消耗的原料汇总（中间产物在此被其自身 BOM 展开，不顺延到成品）
        val leafConsumes = dish.steps
            .flatMap { it.consume }
            .filter { localRefs[it.product] == null }
        val finishedLines = leafConsumes
            .groupBy { resolve(it.product).id }
            .map { (componentId, consumes) ->
                BOMLine(componentId = componentId, quantity = consumes.sumOf { it.quality })
            }
        replaceBom(productId = finished.id, lines = finishedLines)

        // 工艺路线：一行一个步骤，行内的操作产出该步骤的中间产物
        val routing = Routing(
            productId = finished.id,
            lines = dish.steps.mapIndexed { index, step ->
                val produced = stepProducts[index]
                RoutingLine(
                    operation = RoutingOperation(
                        code = produced.code,
                        name = step.description.ifBlank { produced.name },
                        time = Duration.ofSeconds(DEFAULT_STEP_SECONDS),
                        productId = produced.id,
                        actionDescription = step.description
                    ),
                    quantity = 1
                )
            }
        )
        world.routingService.routingList.removeAll { it.productId == finished.id }
        world.routingService.save(routing)
    }

    /**
     * 同一 product 的 BOM 只保留一份，重复导入 recipe 时覆盖旧数据。
     */
    private fun replaceBom(productId: Id, lines: List<BOMLine>) {
        world.bomService.boms.removeAll { it.productId == productId }
        world.bomService.save(BOM(productId = productId, lines = lines))
    }
}