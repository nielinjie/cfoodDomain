package xyz.nietongxue.cfood.visible

import com.fasterxml.jackson.annotation.JsonIgnore
import org.springframework.stereotype.Service
import xyz.nietongxue.cfood.Position
import xyz.nietongxue.cfood.Size
import xyz.nietongxue.cfood.UniverseConfig
import xyz.nietongxue.cfood.World
import xyz.nietongxue.cfood.facility.Storage
import xyz.nietongxue.cfood.facility.Table
import xyz.nietongxue.cfood.move.Speed
import xyz.nietongxue.cfood.station.Counter
import xyz.nietongxue.cfood.station.Stove
import xyz.nietongxue.cfood.visible.Pose.Walking.Companion.fromMovable
import xyz.nietongxue.common.collections.Change
import xyz.nietongxue.common.collections.changes


data class Rectangle(
    val position: Position, val size: Size
) {
    fun include(position: Position): Boolean {
        return position.x in position.x..position.x + size.width && position.y in position.y..position.y + size.height
    }
}


class VisualConfig(
    val window: Rectangle,
)

data class SnapShot(
    val visibles: List<Visible>,
    val window: Rectangle,
    val version: Long,
    val timeStep: Int,
    val broadcastStep: Int
) {

    @JsonIgnore
    fun getByIds(ids: List<String>): List<Visible> {
        return visibles.filter { it.id in ids }
    }

    fun diff(new: SnapShot): List<Change<Visible>> {
        return changes(this.visibles, new.visibles, { it.id }, { a, b -> a == b })
    }

}


@Service
class SnapshotService(
    val world: World,
    val universeConfig: UniverseConfig
) {

    var currentSnapShot: MutableMap<Long, SnapShot> = mutableMapOf()

    fun snapshot(window: Rectangle): SnapShot {
        with(world){
        return SnapShot(
            (staffService.staff.map {
                GameVisible("v_s_${it.id}", it.location.position(), it.speed, Model.Person, fromMovable(it))
            } + houseService.facilities.map {
                GameVisible(
                    "v_f_${it.id}", it.location.position(), Speed.zero,
                    when (it) {
                        is Table -> Model.Table
                        is Stove -> Model.Stove
                        is Counter -> Model.Counter
                        is Storage -> Model.Storage
                        else -> throw RuntimeException("Unknown facility type")
                    },
                    Pose.Idle,
                )
            }).filter {
                window.include(it.position)
            },
            window, System.currentTimeMillis(), universeConfig.timeStep, universeConfig.broadcastStep
        )}
    }

    fun changes(window: Rectangle, oldVersion: Long): List<Change<Visible>> {
        val thisVersion = System.currentTimeMillis()
        return snapshot(window).let {
            val re = currentSnapShot[oldVersion]!!.diff(it)
            currentSnapShot[thisVersion] = it
            re
        }
    }


}

