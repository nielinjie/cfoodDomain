package xyz.nietongxue.cfood.domain.facility

import xyz.nietongxue.cfood.domain.base.Id
import xyz.nietongxue.cfood.domain.base.Name
import xyz.nietongxue.cfood.domain.base.v7
import xyz.nietongxue.cfood.domain.location.Location
import xyz.nietongxue.cfood.domain.location.Size

/**
 * 存储设施
 */
class Storage(
    override val id: Id = v7(),
    override val location: Location,
    override val name: Name,
    override val size: Size,
    override val ports: List<Port>
) : Facility
