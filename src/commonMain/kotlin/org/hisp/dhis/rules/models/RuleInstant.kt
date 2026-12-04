package org.hisp.dhis.rules.models

import kotlin.js.ExperimentalJsStatic
import kotlin.js.JsExport
import kotlin.js.JsStatic
import kotlin.jvm.JvmStatic
import kotlin.time.Clock
import kotlin.time.Instant

@JsExport
data class RuleInstant(val millis: Long) {
    internal val instant: Instant = Instant.fromEpochMilliseconds(millis)

    override fun toString() = instant.toString()

    @OptIn(ExperimentalJsStatic::class)
    companion object{
        @JvmStatic
        @JsStatic
        fun now(): RuleInstant {
            return fromInstant(Clock.System.now())
        }

        private val DISTANT_FUTURE: RuleInstant by lazy { fromInstant(Instant.DISTANT_FUTURE) }

        /**
         * An instant later than any real creation time. Used as the created date of an event that
         * has not been saved yet, so that it is always the latest event on its event date.
         */
        @JvmStatic
        @JsStatic
        fun distantFuture(): RuleInstant = DISTANT_FUTURE

        @JsStatic
        fun parse(instant: String): RuleInstant {
            return fromInstant(Instant.parse(instant))
        }

        internal fun fromInstant(instant: Instant): RuleInstant {
            return RuleInstant(instant.toEpochMilliseconds())
        }
    }
}
