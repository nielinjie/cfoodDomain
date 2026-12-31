package xyz.nietongxue.cfood.domain.customer

import xyz.nietongxue.cfood.domain.action.Action
import xyz.nietongxue.cfood.domain.base.HasId
import xyz.nietongxue.cfood.domain.base.Id
import xyz.nietongxue.cfood.domain.base.percent
import xyz.nietongxue.cfood.domain.facility.Port
import xyz.nietongxue.cfood.domain.move.Movable
import xyz.nietongxue.cfood.domain.order.Order
import xyz.nietongxue.cfood.domain.story.Balance
import xyz.nietongxue.cfood.domain.world.World

interface Wish

/**
 * 指明。最简单的一种。
 */
class ProductWish(val productCode: String) : Wish

class LikingWish(val liking: Liking) : Wish

/**
 * 食客
 * action Seq:
 *  1. 找seat
 *  2. move to seat
 *  3. take seat
 *  4. order。
 *  5. wait for food
 *  6. eat
 */
interface Customer : HasId, Movable, Fighting {
    val name: String
    fun wish(): Wish
    val state: CustomerState
    var order: CustomerOrdering
    var satisfy: Satisfy
    val maxWaiting: Int
    fun hasPatience(): Boolean {
        return this.satisfy.percent > 1 // 1%, TODO 后续可能跟性格有关。
    }

}

interface CustomerOrdering {
    data class Ordered(val order: Order) : CustomerOrdering
    object NoSuchRecipe : CustomerOrdering
    object Waiting : CustomerOrdering
}


interface HistoryItem {
    val time: Long

    class Eating(val obj: Id, val percent: Int, override val time: Long) : HistoryItem
    class Waiting(override val time: Long) : HistoryItem
    class Attacking(override val time: Long) : HistoryItem
}

/**
 * 食客历史，仅限本次。
 * 等待。享用。
 * 满意。
 *
 */
class CustomerHistory(
    val items: MutableList<HistoryItem>

) {
    constructor(items: List<HistoryItem>) : this(items.toMutableList())

    fun waitingTime(): Int {
        return this.items.count { it is HistoryItem.Waiting }
    }

    fun ateTime(): Int {
        return this.items.count { it is HistoryItem.Eating }
    }

    fun attackingTime(): Int {
        return this.items.count { it is HistoryItem.Attacking }
    }

}

data class CustomerState(
    val history: CustomerHistory,
    var inShop: Boolean = false
) {
    fun hasAteAll(customer: Customer, world: World): Boolean {
        if (customer.order !is CustomerOrdering.Ordered) return false
        val order = (customer.order as CustomerOrdering.Ordered).order
        val ate: List<String> =
            history.items.filterIsInstance<HistoryItem.Eating>().filter { it.percent == 0 }.map { it.obj }.map {
                console.info("lookup productId", it)
                world.objectService.get(it)?.productId ?: error("no such object ${it}")
            }
        console.info("ate", ate)
        val wish: Map<String, Int> = order.lines.associate { it.productCode to it.quantity }.mapKeys {
            world.productService.getByCode(it.key)?.id ?: error("no such product ${it.key}")
        }

        val satisfied: Map<String, Boolean> = wish.mapValues {
            val productId = it.key
            val quantity = ate.count { it == productId }
            quantity >= it.value
        }
        return satisfied.all {
            it.value
        }
    }

    fun setWaiting(world: World, customer: Customer) {
        history.items.add(HistoryItem.Waiting(world.time.tick))
        setSatisfy(customer)
    }

    fun setAttacking(world: World, customer: Customer) {
        history.items.add(HistoryItem.Attacking(world.time.tick))
        setSatisfy(customer)
    }

    fun eat(world: World, customer: Customer, obj: Id, deltaPercent: Int = Balance.Custom.Simple.EatSpeed): Int {
        val newPercent = world.objectService.partlyConsume(obj, customer.id) {
            it - deltaPercent
        }.percent
        history.items.add(HistoryItem.Eating(obj, newPercent, world.time.tick))
        setSatisfy(customer)
        return newPercent //FIXME 这里的 percent 是一个 obj 的百分比，而不是整个订单的百分比。
    }

    private fun setSatisfy(customer: Customer) {
        val waitingScore = 100 - percent(history.waitingTime(), customer.maxWaiting, true) //等待得分，越等得久越小
        val attackingScore = history.attackingTime() * 10
        val ateScore = history.ateTime() //吃饭得分，吃了，并且符合 wish，得分。越吃好越多。 TODO 吃饭得分主要由 wish 适配的程度来决定。
        customer.satisfy = Satisfy(waitingScore + attackingScore + ateScore)
    }
}

interface Fighting

data class Satisfy(
    var percent: Int
)

class FindSeatAction : Action
class TryTakeSeatAction(val port: Port) : Action


class OrderRequestAction(val tableId:Id) : Action
class WaitAndEatAction : Action //吃饭中，包括下单后的等待。

class LeaveAction : Action
class ReleaseSeat : Action


