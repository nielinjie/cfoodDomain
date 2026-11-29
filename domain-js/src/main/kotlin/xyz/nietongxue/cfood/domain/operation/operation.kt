package xyz.nietongxue.cfood.domain.operation

import xyz.nietongxue.cfood.domain.base.Either
import xyz.nietongxue.cfood.domain.base.HasId
import xyz.nietongxue.cfood.domain.base.Id
import xyz.nietongxue.cfood.domain.base.v7
import xyz.nietongxue.cfood.domain.obj.Object
import xyz.nietongxue.cfood.domain.product.Product
import xyz.nietongxue.cfood.domain.routing.Duration


/**
 * 执行步骤/操作
 */
data class Operation(
    override val id: Id = v7(),
    val code: String,
    val name: String,
    val time: Duration,
    val product: Product,
    val consume: List<Consume>,
    val orderId: Id
) : HasId {
    /**
     * 检查输入
     * 如果满足，返回 objectId 列表 (Right)
     * 否则返回缺少的 productId (Left)
     */
    fun checkInput(existed: List<Object>): Either<String, List<Object>> {
        val existedPair = existed.map { it.productId to it.id }.toMutableSet()
        return checkInSet(existedPair).map { objectIds -> 
            objectIds.map { id -> existed.first { e -> e.id == id } } 
        }
    }

    private fun checkInSet(existedPair: MutableSet<Pair<Id, Id>>): Either<String, List<Id>> {
        val used: MutableSet<Pair<Id, Id>> = mutableSetOf() // productId to objectId
        this.consume.group().forEach { (productId, quantity) ->
            for (i in 0 until quantity) {
                val found = existedPair.firstOrNull { it.first == productId }
                if (found == null)
                    return Either.Left(productId)
                else {
                    used.add(found)
                    existedPair.remove(found)
                }
            }
        }
        return Either.Right(used.map { it.second })
    }
}

/**
 * 对消耗进行分组
 */
fun List<Consume>.group(): Map<Id, Int> {
    return this.groupBy { it.productId }.mapValues { it.value.sumOf { it.quantity } }
}

/**
 * 消耗项
 */
data class Consume(val productId: Id, val quantity: Int)

/**
 * 操作状态
 */
sealed class OperationState {
    object WaitingForReady : OperationState()
    object Ready : OperationState()
    object Running : OperationState()
    object Finished : OperationState()
}

/**
 * Either 扩展函数 - map
 */
inline fun <L, R, T> Either<L, R>.map(transform: (R) -> T): Either<L, T> {
    return when (this) {
        is Either.Left -> Either.Left(this.value)
        is Either.Right -> Either.Right(transform(this.value))
    }
}
