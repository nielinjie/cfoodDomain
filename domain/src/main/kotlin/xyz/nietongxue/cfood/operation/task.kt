package xyz.nietongxue.cfood.operation

import xyz.nietongxue.cfood.Task
import xyz.nietongxue.cfood.TaskState
import xyz.nietongxue.cfood.action.Action
import xyz.nietongxue.common.base.Id


/**
 * 执行
 * 一个制作环节
 */

class OperationTask(override val id: Id, val operation: Operation) : Task
data class ProcessingOperation(val stationId: Id) : TaskState
class OperationAction(val operation: Operation, var progress: Int, val startedTime: Long) : Action
class CheckInputAction() : Action
class RequestInputAction() : Action


interface OperationTaskHandle {
    var task: OperationTask?
}