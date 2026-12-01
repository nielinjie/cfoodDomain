package xyz.nietongxue.cfood.domain.carry

import xyz.nietongxue.cfood.domain.base.Id
import xyz.nietongxue.cfood.domain.location.Location
import xyz.nietongxue.cfood.domain.action.Action
import xyz.nietongxue.cfood.domain.station.Station

/**
 * 载入动作
 */
data class LoadAction(val location: Location, val obj: Id) : Action

/**
 * 卸载动作
 */
data class UnloadAction(val location: Location) : Action

/**
 * 转交动作
 */
data class TransformAction(val location: Location, val obj: Id, val accepter: Station) : Action

/**
 * 可携带接口
 */
interface Carriable {
    var carrying: String?
}
