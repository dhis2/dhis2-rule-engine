package org.hisp.dhis.rules.models

import kotlin.jvm.JvmOverloads
import kotlin.time.Instant

data class RuleDataValueHistory @JvmOverloads constructor(
    val value: String,
    val eventDate: RuleLocalDate,
    val createdDate: Instant,
    val programStage: String,
    /**
     * The raw client creation time of the event, used to break ties between events whose
     * [createdDate] is the same. See [compareEventOrder].
     */
    val createdAtClientDate: Instant? = null,
    /** The uid of the event, used to break remaining ties. See [compareEventOrder]. */
    val event: String? = null,
)
