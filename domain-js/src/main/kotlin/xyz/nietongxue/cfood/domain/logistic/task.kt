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
@OptIn(ExperimentalJsExport::class)
@JsExport
interface LogisticTask : Task

/**
 * 物流卸载任务
 */
@OptIn(ExperimentalJsExport::class)
@JsExport
data class LogisticUnloadTask(
    override val id: Id = v7(),
    val productId: Id,
    val quantity: Int,
    val dest: Location
) : LogisticTask

/**
 * 物流转运任务
 */
@OptIn(ExperimentalJsExport::class)
@JsExport
data class LogisticTransformTask(
    override val id: Id = v7(),
    val productId: Id,
    val quantity: Int,
    val destStation: Station
) : LogisticTask

/**
 * 处理中的物流状态
 */
@OptIn(ExperimentalJsExport::class)
@JsExport
data class ProcessingLogistic(val carryId: Id, val objectIds: List<Id>) :
    TaskState
