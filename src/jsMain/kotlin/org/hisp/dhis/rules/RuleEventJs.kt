package org.hisp.dhis.rules

import org.hisp.dhis.rules.models.RuleDataValue
import org.hisp.dhis.rules.models.RuleEventStatus
import org.hisp.dhis.rules.models.RuleInstant
import org.hisp.dhis.rules.models.RuleLocalDate


@JsExport
data class RuleEventJs(
    val event: String,
    val programStage: String,
    val programStageName: String,
    val status: RuleEventStatus,
    val eventDate: RuleLocalDate?,
    /** The server creation time. Leave it null for an event that has not been saved yet. */
    val createdDate: RuleInstant?,
    val createdAtClientDate: RuleInstant?,
    val dueDate: RuleLocalDate?,
    val completedDate: RuleLocalDate?,
    val organisationUnit: String?,
    val organisationUnitCode: String?,
    val dataValues: Array<RuleDataValue>
)
