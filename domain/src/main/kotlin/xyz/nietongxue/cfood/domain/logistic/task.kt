package xyz.nietongxue.cfood.domain.logistic

import xyz.nietongxue.cfood.domain.base.Id
import xyz.nietongxue.cfood.domain.base.v7
import xyz.nietongxue.cfood.domain.location.Location
import xyz.nietongxue.cfood.domain.station.Station
import xyz.nietongxue.cfood.domain.task.Task
import xyz.nietongxue.cfood.domain.task.TaskState

/**
 * 物流任务接口
 */
@JsExport
interface LogisticTask : Task



/**
 * 物流转运任务
 */
@JsExport
data class LogisticTransformTask(
    override val id: Id = v7(),
    val obj: Id,
    val from: Id,
    val to: Id,
) : LogisticTask

/**
 * 物流供应任务
 */

data class LogisticSupplyTask(
    override val id: Id = v7(),
    val productId: Id,
    val quantity: Int,
    val to: Id,
) : LogisticTask


