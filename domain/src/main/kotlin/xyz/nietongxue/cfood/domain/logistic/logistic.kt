package xyz.nietongxue.cfood.domain.logistic

import xyz.nietongxue.cfood.domain.base.Id
import xyz.nietongxue.cfood.domain.location.Location
import xyz.nietongxue.cfood.domain.logging.getLogger
import xyz.nietongxue.cfood.domain.station.Station
import xyz.nietongxue.cfood.domain.task.BaseTaskManager

/**
 * 物流服务 - 管理物流任务
 */

class LogisticService : BaseTaskManager<LogisticTask>() {
    override val logger = getLogger<LogisticService>()

    fun logisticRequest(productId: String, quantity: Int, dest: Location) {
        val task = LogisticUnloadTask(productId = productId, quantity = quantity, dest = dest)
        request(task)
        logger.info("logistic task created - $task")
    }

    fun logisticTransformRequest(productId: String, quantity: Int, dest: Station): String {
        val task =
            LogisticTransformTask(productId = productId, quantity = quantity, dest = dest.location, accepter = dest.id)
        request(task)
        logger.info("logistic transform task created - $task")
        return task.id
    }
}

