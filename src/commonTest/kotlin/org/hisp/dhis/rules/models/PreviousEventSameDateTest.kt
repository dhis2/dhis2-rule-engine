/*
 * Copyright (c) 2004-2026, University of Oslo
 * All rights reserved.
 *
 * Redistribution and use in source and binary forms, with or without
 * modification, are permitted provided that the following conditions are met:
 *
 * 1. Redistributions of source code must retain the above copyright notice, this
 * list of conditions and the following disclaimer.
 *
 * 2. Redistributions in binary form must reproduce the above copyright notice,
 * this list of conditions and the following disclaimer in the documentation
 * and/or other materials provided with the distribution.
 *
 * 3. Neither the name of the copyright holder nor the names of its contributors
 * may be used to endorse or promote products derived from this software without
 * specific prior written permission.
 *
 * THIS SOFTWARE IS PROVIDED BY THE COPYRIGHT HOLDERS AND CONTRIBUTORS "AS IS" AND
 * ANY EXPRESS OR IMPLIED WARRANTIES, INCLUDING, BUT NOT LIMITED TO, THE IMPLIED
 * WARRANTIES OF MERCHANTABILITY AND FITNESS FOR A PARTICULAR PURPOSE ARE
 * DISCLAIMED. IN NO EVENT SHALL THE COPYRIGHT OWNER OR CONTRIBUTORS BE LIABLE FOR
 * ANY DIRECT, INDIRECT, INCIDENTAL, SPECIAL, EXEMPLARY, OR CONSEQUENTIAL DAMAGES
 * (INCLUDING, BUT NOT LIMITED TO, PROCUREMENT OF SUBSTITUTE GOODS OR SERVICES;
 * LOSS OF USE, DATA, OR PROFITS; OR BUSINESS INTERRUPTION) HOWEVER CAUSED AND ON
 * ANY THEORY OF LIABILITY, WHETHER IN CONTRACT, STRICT LIABILITY, OR TORT
 * (INCLUDING NEGLIGENCE OR OTHERWISE) ARISING IN ANY WAY OUT OF THE USE OF THIS
 * SOFTWARE, EVEN IF ADVISED OF THE POSSIBILITY OF SUCH DAMAGE.
 */

package org.hisp.dhis.rules.models

import org.hisp.dhis.rules.engine.RuleVariableValueMapBuilder
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * "Data element from previous event" when several events share the same event date and come from
 * clients with different clocks (DHIS2-18004).
 */
class PreviousEventSameDateTest {
    private val previousSoh =
        RuleVariablePreviousEvent("prev_soh", true, emptyList(), SOH, RuleValueType.NUMERIC)

    private val eventA = event("A", "2024-08-24", "2024-08-24T10:00:00Z", null, "27")
    private val eventB = event("B", "2024-08-25", "2024-08-25T10:00:00Z", null, "225")

    @Test
    fun shouldPickSameDateEventWhenItsDeviceClockIsAheadAndCurrentEventIsUnsaved() {
        val eventC = event("C", "2024-08-26", "2024-08-26T10:00:00Z", "2030-01-01T00:00:00Z", "220")
        val current = event("current", "2024-08-26", RuleInstant.distantFuture(), null, "420")

        assertEquals("220", previousValue(current, eventA, eventB, eventC))
    }

    @Test
    fun shouldPickSameDateEventWhenItsDeviceClockIsAheadAndCurrentEventIsSaved() {
        val eventC = event("C", "2024-08-26", "2024-08-26T10:00:00Z", "2030-01-01T00:00:00Z", "220")
        val current = event("current", "2024-08-26", "2024-08-26T12:00:00Z", null, "420")

        assertEquals("220", previousValue(current, eventA, eventB, eventC))
    }

    @Test
    fun shouldPickSameDateEventCreatedOfflineBeforeCurrentEventWhenSyncedAfterIt() {
        val eventC = event("C", "2024-08-26", "2024-09-01T10:00:00Z", "2024-08-26T10:00:00Z", "220")
        val current = event("current", "2024-08-26", "2024-08-26T12:00:00Z", null, "420")

        assertEquals("220", previousValue(current, eventA, eventB, eventC))
    }

    @Test
    fun shouldSkipSameDateEventCreatedOfflineAfterCurrentEvent() {
        val eventC = event("C", "2024-08-26", "2024-09-01T10:00:00Z", "2024-08-26T14:00:00Z", "220")
        val current = event("current", "2024-08-26", "2024-08-26T12:00:00Z", null, "420")

        assertEquals("225", previousValue(current, eventA, eventB, eventC))
    }

    @Test
    fun shouldPickSameDateEventWhenCurrentEventIsUnsavedAndSameDateEventWasCreatedInTheFuture() {
        val eventC = event("C", "2024-08-26", "2030-01-01T00:00:00Z", null, "220")
        val current = event("current", "2024-08-26", RuleInstant.distantFuture(), null, "420")

        assertEquals("220", previousValue(current, eventA, eventB, eventC))
    }

    @Test
    fun shouldPickEarlierCapturedEventWhenEventsFromAheadClockDeviceShareServerCreatedDate() {
        val first = event("first", "2024-08-26", "2024-08-26T10:00:00Z", "2030-01-01T08:00:00Z", "220")
        val second = event("second", "2024-08-26", "2024-08-26T10:00:00Z", "2030-01-01T09:00:00Z", "420")

        assertEquals("220", previousValue(second, eventA, eventB, first, second))
    }

    @Test
    fun shouldSkipLaterCapturedEventWhenEventsFromAheadClockDeviceShareServerCreatedDate() {
        val first = event("first", "2024-08-26", "2024-08-26T10:00:00Z", "2030-01-01T08:00:00Z", "220")
        val second = event("second", "2024-08-26", "2024-08-26T10:00:00Z", "2030-01-01T09:00:00Z", "420")

        assertEquals("225", previousValue(first, eventA, eventB, first, second))
    }

    @Test
    fun shouldPickEventWithLowerUidWhenSameDateEventsShareCreatedDateAndHaveNoClientDate() {
        val first = event("X1", "2024-08-26", "2024-08-26T10:00:00Z", null, "220")
        val second = event("X2", "2024-08-26", "2024-08-26T10:00:00Z", null, "420")

        assertEquals("220", previousValue(second, eventA, eventB, first, second))
        assertEquals("225", previousValue(first, eventA, eventB, first, second))
    }

    private fun previousValue(
        current: RuleEvent,
        vararg events: RuleEvent,
    ): String? =
        RuleVariableValueMapBuilder()
            .build(emptyMap(), listOf(previousSoh), events.toSet(), null, current, environment = TriggerEnvironment.SERVER)
            .getValue("prev_soh")
            .value

    private fun event(
        uid: String,
        eventDate: String,
        createdDate: String,
        createdAtClientDate: String?,
        soh: String,
    ): RuleEvent = event(uid, eventDate, RuleInstant.parse(createdDate), createdAtClientDate, soh)

    private fun event(
        uid: String,
        eventDate: String,
        createdDate: RuleInstant,
        createdAtClientDate: String?,
        soh: String,
    ): RuleEvent =
        RuleEvent(
            event = uid,
            programStage = "stock_count",
            programStageName = "",
            status = RuleEventStatus.ACTIVE,
            eventDate = RuleLocalDate.parse(eventDate),
            createdDate = createdDate,
            createdAtClientDate = createdAtClientDate?.let { RuleInstant.parse(it) },
            dueDate = null,
            completedDate = null,
            organisationUnit = "",
            organisationUnitCode = null,
            dataValues = listOf(RuleDataValue(SOH, soh)),
        )

    companion object {
        private const val SOH = "soh"
    }
}
