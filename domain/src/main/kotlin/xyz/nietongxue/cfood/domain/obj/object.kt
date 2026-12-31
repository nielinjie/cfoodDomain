package xyz.nietongxue.cfood.domain.obj

import xyz.nietongxue.cfood.domain.base.*
import xyz.nietongxue.cfood.domain.location.Location
import xyz.nietongxue.cfood.domain.product.ProductService
import xyz.nietongxue.cfood.domain.world.world

/**
 * 可以占有 obj 的东西。比如设备、车辆。
 */
interface Owner {
    val id: Id
}

/**
 * 对象/物品类
 */
@JsExport
class Object(
    override val id: Id,
    val productId: Id,
    val labels: MutableMap<String, Any> = mutableMapOf()
) : HasId {
    fun setLabel(key: String, value: Any) {
        labels[key] = value
    }

    fun getLabel(key: String): Any? {
        return labels[key]
    }
}

/**
 * 对象状态
 */
@JsExport
sealed class ObjectState {
    object Free : ObjectState()
    data class Locked(val owner: Id, var percent: Int = 100) : ObjectState() //只有锁定的 object 才能被消耗。
    object Destroyed : ObjectState()
}

/**
 * 对象服务 - 管理游戏中的物理对象
 */
@JsExport
class ObjectService(
    val productService: ProductService
) {
    val objects = mutableListOf<Object>()
    val states = mutableMapOf<Id, ObjectState>()

    //    val locations = mutableMapOf<Id, Location>() //object 的 location，跟 held 基本上是两个属性，有联系，不是绝对的联系。 TODO 暂时不要了。
    val heldBy: MutableMap<Id, Id> = mutableMapOf() //object 被谁掌握。跟 state 关系不大，可能跟 locked（owner）有重复。

    fun inputByCode(productCode: String, quantity: Int = 1, held: Id,owner:Id?, labels: Stuff = stuff()) {
        val product = productService.getByCode(productCode)!!
        input(productId = product.id, quantity = quantity, held = held, owner = owner, labels = labels)
    }

    /**
     * 输入了 obj
     * 产生和输入没有太多差别，主要是语义不同。
     * @see product
     */
    fun input(productId: Id, quantity: Int = 1, held: Id, owner: Id?, labels: Stuff = stuff()): List<Id> {
        return (1..quantity).map {
            v7().also {
                val obj = Object(id = it, productId = productId, labels = labels.toMutableMap())
                objects.add(obj)
                states[obj.id] = if (owner != null) ObjectState.Locked(owner) else ObjectState.Free
                heldBy[obj.id] = held
            }
        }

    }

    /**
     * 产生了 obj。
     */
    fun product(productId: Id, quantity: Int = 1, held: Id, owner: Id?, labels: Stuff): List<Id> {
        return input(productId, quantity, held, owner, labels) // 实际上是一样的，语义不同。
    }

    fun consume(objId: Id, ownerId: Id) {
        require(states[objId] is ObjectState.Locked && (states[objId] as ObjectState.Locked).owner == ownerId)
        states[objId] = ObjectState.Destroyed
        heldBy.remove(objId)
    }

    fun get(id: Id): Object? = objects.find { it.id == id && states[it.id] != ObjectState.Destroyed }

    fun getByProductId(productId: Id): List<Object> {
        return objects.filter { it.productId == productId && states[it.id] != ObjectState.Destroyed }
    }

    fun getByOwner(owner: Id): List<Object> {
        return objects.filter { states[it.id] is ObjectState.Locked && (states[it.id] as ObjectState.Locked).owner == owner }
    }

    fun state(id: Id): ObjectState? {
        return states[id]
    }

    fun getOneFree(productId: Id): Object? {
        return objects.find { it.productId == productId && states[it.id] == ObjectState.Free }
    }

//    fun getLocation(objectId: Id): Location {
//        return locations[objectId]!!
//    }

    fun lock(objectId: Id, owner: Id): Object {
        val obj = objects.find { it.id == objectId }
        if (obj == null) {
            error("object not found")
        }
        if (states[objectId] != ObjectState.Free) {
            error("object is not waiting")
        }
        states[objectId] = ObjectState.Locked(owner)
        return obj
    }

    fun release(objectId: Id, owner: Id) {
        require(states[objectId] is ObjectState.Locked && (states[objectId] as ObjectState.Locked).owner == owner) {
            "object is not locked by this owner"
        }
        states[objectId] = ObjectState.Free
    }

    fun transfer(objectId: Id, to: Id, owner: Id?) {
        if (owner == null) {
            require(states[objectId] is ObjectState.Free) {
                "object is not free"
            }
        } else {
            require(states[objectId] is ObjectState.Locked && (states[objectId] as ObjectState.Locked).owner == owner) {
                "object is not locked by this owner"
            }
        }
        states[objectId] = ObjectState.Locked(to)
    }

    fun loadFrom(objectId: Id, to: Id, held: Id) {
//        states[objectId] = ObjectState.Locked(to)
        setHolder(objectId, to)
    }

    fun setHolder(objectId: Id, holder: Id) {
        heldBy[objectId] = holder
    }

//    fun setLocation(objectId: Id, location: Location, owner: Id) {
//        require(states[objectId] is ObjectState.Locked && (states[objectId] as ObjectState.Locked).owner == owner)
//        locations[objectId] = location
//    }

    fun partlyConsume(objectId: Id, owner: Id, newPercent: (Int) -> Int): ObjectState.Locked {
        val state = states[objectId]
        require(state is ObjectState.Locked && (state).owner == owner) {
            "object is not locked by this owner"
        }
        val percent = newPercent(state.percent)
        val state2 = ObjectState.Locked(owner, percent)
        states[objectId] = state2
        return state2
    }

    fun getIncludingDestroyed(id: Id): Object? = objects.find { it.id == id }
}
