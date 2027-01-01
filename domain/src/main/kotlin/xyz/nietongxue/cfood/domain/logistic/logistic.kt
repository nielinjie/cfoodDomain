package xyz.nietongxue.cfood.domain.logistic

import xyz.nietongxue.cfood.domain.base.Id
import xyz.nietongxue.cfood.domain.facility.Facility
import xyz.nietongxue.cfood.domain.station.Station
import xyz.nietongxue.cfood.domain.task.BaseTaskManager

/**
 * 物流服务 - 管理物流任务
 */

class LogisticService : BaseTaskManager<LogisticTask>() {


    fun logisticTransformRequest(obj: Id, from: Facility, dest: Station): String {
        val task =
            LogisticTransformTask(obj = obj, from = from.id, to = dest.id)
        request(task)
        return task.id
    }

    fun logisticSupplyRequest(productId: String, quantity: Int, dest: Station): String {
        val task =
            LogisticSupplyTask(productId = productId, quantity = quantity, to = dest.id)
        request(task)
        return task.id
    }
}

