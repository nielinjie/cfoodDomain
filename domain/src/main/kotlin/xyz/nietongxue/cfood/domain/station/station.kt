package xyz.nietongxue.cfood.domain.station

import xyz.nietongxue.cfood.domain.action.Actor
import xyz.nietongxue.cfood.domain.action.HasJobs
import xyz.nietongxue.cfood.domain.action.Job
import xyz.nietongxue.cfood.domain.base.Id
import xyz.nietongxue.cfood.domain.base.Name
import xyz.nietongxue.cfood.domain.base.v7
import xyz.nietongxue.cfood.domain.facility.Facility
import xyz.nietongxue.cfood.domain.facility.Port
import xyz.nietongxue.cfood.domain.location.Location
import xyz.nietongxue.cfood.domain.location.Size
import xyz.nietongxue.cfood.domain.staff.Carrier
import xyz.nietongxue.cfood.domain.story.Balance
import xyz.nietongxue.cfood.domain.world.World

/**
 * 工作站 - 有事情要干的设施
 */


class Station(
    override val name: Name,
    val jobNames: List<String>,
    id: Id = v7(),
    override val location: Location,
    override val size: Size,
    override val ports: List<Port>,
    override val maxHealth: Int = Balance.Facility.MaxHealth,
    override var health: Int = maxHealth,
    world: World
) : Actor(id, world), Facility, HasJobs {
    override val jobs: List<Job> = Jobs.fromNames(jobNames, this, world)

    init {
        // 队列在 jobNames 就绪后再挂载
        initQueue()
    }
}

object Jobs {
    fun fromNames(names: List<String>, actor: Actor, world: World): List<Job> {
        return names.map {
            when (it.lowercase()) {
                "counter" -> Counter(
                    world.objectService,
                    world.orderService,
                    world.productService,
                    world = world,
                    actor = actor
                )

                "stove" -> Stove(
                    world.orchestrateService,
                    world.objectService,
                    world.logisticService,
                    world = world,
                    actor = actor
                )

                else -> error("Unknown job type $it")
            }
        }
    }
}
