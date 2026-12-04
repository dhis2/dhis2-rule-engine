package org.hisp.dhis.rules.models

data class RuleEvent(
    val event: String,
    val programStage: String,
    val programStageName: String,
    val status: RuleEventStatus,
    val eventDate: RuleLocalDate,
    val createdDate: RuleInstant,
    val createdAtClientDate: RuleInstant?,
    val dueDate: RuleLocalDate?,
    val completedDate: RuleLocalDate?,
    val organisationUnit: String,
    val organisationUnitCode: String?,
    val dataValues: List<RuleDataValue>,
): Comparable<RuleEvent> {
    /**
     * The creation time used to order events that share the same event date.
     *
     * The client creation time is preferred, because an event captured offline is only created on
     * the server when it is synced. It is capped at the server creation time though: an event cannot
     * have been created on the client after the server received it, so a later client time means the
     * device clock was ahead and is not comparable with server or other device times.
     */
    internal val resolvedCreatedDate get() =
        createdAtClientDate?.instant?.let { minOf(it, createdDate.instant) } ?: createdDate.instant

    override fun compareTo(other: RuleEvent): Int {
        val dateComparison = this.eventDate.compareTo(other.eventDate)
        if (dateComparison != 0) return dateComparison
        return this.resolvedCreatedDate.compareTo(other.resolvedCreatedDate)
    }
}
