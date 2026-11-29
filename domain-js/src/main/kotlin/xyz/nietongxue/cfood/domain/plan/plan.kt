package xyz.nietongxue.cfood.domain.plan

import xyz.nietongxue.cfood.domain.base.Id
import xyz.nietongxue.cfood.domain.logging.getLogger
import xyz.nietongxue.cfood.domain.operation.Operation
import xyz.nietongxue.cfood.domain.station.Station

/**
 * 计划
 */
data class Plan(val operations: List<Operation>)

/**
 * 操作执行状态
 */
sealed class OperationExecutionState {
    object Waiting : OperationExecutionState()
    object Assigned : OperationExecutionState()
    object Finished : OperationExecutionState()
}

/**
 * 计划执行
 */
class PlanExecution(val plan: Plan) {
    private val logger = getLogger<PlanExecution>()
    
    val operations = mutableListOf<Operation>().also {
        it.addAll(plan.operations)
    }
    
    val states = mutableMapOf<Id, OperationExecutionState>().also {
        it.putAll(plan.operations.map { op -> op.id to OperationExecutionState.Waiting })
    }

    fun dispatch(station: Station): Operation? {
        val operation = operations.firstOrNull {
            states[it.id] == OperationExecutionState.Waiting
        }
        return operation?.let {
            states[it.id] = OperationExecutionState.Assigned
            it
        }
    }

    fun finish(operation: Operation) {
        states[operation.id] = OperationExecutionState.Finished
    }
}

/**
 * 操作与状态对
 */
typealias OperationAndState = Pair<Operation, OperationExecutionState>
