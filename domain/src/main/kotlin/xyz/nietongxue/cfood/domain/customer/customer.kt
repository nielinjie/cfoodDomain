package xyz.nietongxue.cfood.domain.customer

import xyz.nietongxue.cfood.domain.action.Action
import xyz.nietongxue.cfood.domain.base.HasId
import xyz.nietongxue.cfood.domain.base.Id
import xyz.nietongxue.cfood.domain.facility.Port
import xyz.nietongxue.cfood.domain.move.Movable
import xyz.nietongxue.cfood.domain.order.Order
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
interface Customer : HasId, Movable, Fighting, Satisfy {
    val name: String
    fun wish(): Wish
    val state: CustomerState
    var order: Order?
}


interface HistoryItem {
    val time: Long

    class Eating(val obj: Id, val percent: Int, override val time: Long) : HistoryItem
    class Waiting(override val time: Long) : HistoryItem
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
}

data class CustomerState(
    val history: CustomerHistory,
    var inShop: Boolean = false
) {
    fun hasAteAll(customer: Customer, world: World): Boolean {
        if (customer.order == null) return false
        val ate: List<String> =
            history.items.filterIsInstance<HistoryItem.Eating>().filter { it.percent == 0 }.map { it.obj }.map {
                console.info("lookup productId", it)
                world.objectService.get(it)?.productId ?: error("no such object ${it}")
            }
        console.info("ate", ate)
        val wish: Map<String, Int> = customer.order!!.lines.associate { it.productCode to it.quantity }.mapKeys {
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
    }

    fun eat(world: World, customer: Customer, obj: Id, deltaPercent: Int = 10): Int {
        val newPercent = world.objectService.partlyConsume(obj, customer.id) {
            it - deltaPercent
        }.percent
        history.items.add(HistoryItem.Eating(obj, newPercent, world.time.tick))
        return newPercent
    }
}

interface Fighting

interface Satisfy

class FindSeatAction : Action
class TryTakeSeatAction(val port: Port) : Action


class OrderRequestAction() : Action
class WaitAndEatAction : Action //吃饭中，包括下单后的等待。

class LeaveAction : Action
class ReleaseSeat : Action


