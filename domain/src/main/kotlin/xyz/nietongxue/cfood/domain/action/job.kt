package xyz.nietongxue.cfood.domain.action





interface Behaver {
    val initActions: List<Action>
    val abilities: List<Ability>
}



/**
 * 一个 actor，可能有多个 job
 * 比如： waiter、counter、carrier
 */
interface Job : Behaver {
    val name: String

}

interface HasJobs {
    val jobs: List<Job>
}

