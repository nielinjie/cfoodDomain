package xyz.nietongxue.cfood.domain.action

import xyz.nietongxue.cfood.domain.staff.Carrier
import xyz.nietongxue.cfood.domain.world.World

/**
 * 一个 actor，可能有多个 job
 * 比如： waiter、counter、carrier
 */


interface Behaver {
    val initActions: List<Action>
    val abilities: List<Ability>
}

interface Job : Behaver {
    val name: String

}

interface HasJobs {
    val jobs: List<Job>
}

