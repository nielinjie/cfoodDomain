package xyz.nietongxue.cfood.domain.routing

import kotlin.js.ExperimentalJsExport
import kotlin.js.JsExport
import xyz.nietongxue.cfood.domain.base.*

/**
 * 工艺路线
 */
@OptIn(ExperimentalJsExport::class)
@JsExport
data class Routing(
    override val id: Id = v7(),
    val productId: Id,
    val lines: List<RoutingLine>
) : HasId

/**
 * 工艺路线行
 */
@OptIn(ExperimentalJsExport::class)
@JsExport
data class RoutingLine(
    override val id: Id = v7(),
    val operation: RoutingOperation,
    val quantity: Int
) : HasId

/**
 * 工艺步骤/操作定义
 */
@OptIn(ExperimentalJsExport::class)
@JsExport
data class RoutingOperation(
    override val id: Id = v7(),
    val code: String,
    val name: String,
    val time: Duration,
    val productId: Id, // 生产什么东西？跟 bom 在此联系。
    val actionDescription: String // 动作描述
) : HasId

/**
 * 持续时间 - JS 环境中使用毫秒数
 */
@OptIn(ExperimentalJsExport::class)
@JsExport
data class Duration(val millis: Long) {
    companion object {
        fun ofMillis(millis: Long): Duration = Duration(millis)
        fun ofSeconds(seconds: Long): Duration = Duration(seconds * 1000)
        fun ofMinutes(minutes: Long): Duration = Duration(minutes * 60 * 1000)
    }
}

/**
 * 工艺路线服务
 */
@OptIn(ExperimentalJsExport::class)
@JsExport
class RoutingService {
    val routingList = mutableListOf<Routing>()
    
    fun save(routing: Routing) {
        routingList.add(routing)
    }
    
    fun getByProductId(productId: Id): Routing? {
        return routingList.firstOrNull { it.productId == productId }
    }
    
    fun clear() {
        routingList.clear()
    }
}
