package xyz.nietongxue.cfood.domain.carry

import xyz.nietongxue.cfood.domain.base.Id
import xyz.nietongxue.cfood.domain.location.Location
import xyz.nietongxue.cfood.domain.action.Action
import xyz.nietongxue.cfood.domain.facility.Facility

///**
// * 载入动作
// */
//data class LoadAction(val location: Location, val obj: Id) : Action
//
///**
// * 卸载动作
// */
//data class UnloadAction(val location: Location) : Action

/**
 * 转交动作，处理所有权
 */
data class TransformToAction(val obj: Id, val to: Id) : Action

data class TransformFromAction(val obj: Id, val from: Id?) : Action

/**
 * 拿走和放下，处理地理和携带。TODO，与上面的还是没有扯清楚。
 */
data class LoadFromAction(val obj: Id, val from: Id) : Action
data class PutToAction(val obj: Id, val to: Id) : Action

/**
 * 可携带接口
 */
interface Carriable {
    var carrying: String?
}
