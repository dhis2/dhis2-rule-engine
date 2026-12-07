package org.hisp.dhis.rules.models

import kotlin.time.Instant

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

    /**
     * Orders by event date, then by [resolvedCreatedDate], then by the raw client creation time, then
     * by event uid. See [compareEventOrder].
     */
    override fun compareTo(other: RuleEvent): Int =
        compareEventOrder(
            eventDate, resolvedCreatedDate, createdAtClientDate?.instant, event,
            other.eventDate, other.resolvedCreatedDate, other.createdAtClientDate?.instant, other.event,
        )
}

/**
 * The order of events, shared by event sorting and the previous-event lookup.
 *
 * Events are ordered by event date, then by resolved created date. Ties are broken by the raw client
 * creation time: events synced together from a device whose clock is ahead are all capped to (almost)
 * the same server time, but their client times still reflect the order they were captured in. An
 * event without a client time sorts first. Remaining ties are broken by event uid, so the order is
 * the same on every client and before and after the events are saved.
 */
internal fun compareEventOrder(
    eventDate: RuleLocalDate,
    createdDate: Instant,
    createdAtClientDate: Instant?,
    event: String?,
    otherEventDate: RuleLocalDate,
    otherCreatedDate: Instant,
    otherCreatedAtClientDate: Instant?,
    otherEvent: String?,
): Int {
    val dateComparison = eventDate.compareTo(otherEventDate)
    if (dateComparison != 0) return dateComparison
    val createdComparison = createdDate.compareTo(otherCreatedDate)
    if (createdComparison != 0) return createdComparison
    val clientComparison = compareValues(createdAtClientDate, otherCreatedAtClientDate)
    if (clientComparison != 0) return clientComparison
    return compareValues(event, otherEvent)
}
