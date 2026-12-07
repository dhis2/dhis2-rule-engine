package org.hisp.dhis.rules.utils

import org.hisp.dhis.rules.models.AttributeType
import org.hisp.dhis.rules.models.Rule
import org.hisp.dhis.rules.models.RuleAction
import org.hisp.dhis.rules.models.RuleDataValueHistory
import org.hisp.dhis.rules.models.RuleEvent
import org.hisp.dhis.rules.models.compareEventOrder


/*
* Copyright (c) 2004-2026, University of Oslo
* All rights reserved.
*
* Redistribution and use in source and binary forms, with or without
* modification, are permitted provided that the following conditions are met:
* Redistributions of source code must retain the above copyright notice, this
* list of conditions and the following disclaimer.
*
* Redistributions in binary form must reproduce the above copyright notice,
* this list of conditions and the following disclaimer in the documentation
* and/or other materials provided with the distribution.
* Neither the name of the HISP project nor the names of its contributors may
* be used to endorse or promote products derived from this software without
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

internal fun orderEvents(events: Collection<RuleEvent>): List<RuleEvent> {
    return events.sorted()
}

internal fun getPreviousDataValue(dataValues: List<RuleDataValueHistory>, ruleEvent: RuleEvent): RuleDataValueHistory? {
    for (ruleDataValue in dataValues) {
        if (isAfter(ruleEvent, ruleDataValue)) {
            return ruleDataValue
        }
    }
    return null
}

/**
 * Whether [ruleEvent] comes after the event [ruleDataValue] belongs to, in the same order used to
 * sort events. See [compareEventOrder].
 *
 * A [RuleDataValueHistory] built without its event uid cannot be told apart from [ruleEvent] itself,
 * so it is only compared by event date and created date, and a tie does not count as previous.
 */
private fun isAfter(ruleEvent: RuleEvent, ruleDataValue: RuleDataValueHistory): Boolean {
    if (ruleDataValue.event == null) {
        return ruleEvent.eventDate > ruleDataValue.eventDate ||
            (ruleEvent.eventDate == ruleDataValue.eventDate && ruleEvent.resolvedCreatedDate > ruleDataValue.createdDate)
    }
    return compareEventOrder(
        ruleEvent.eventDate, ruleEvent.resolvedCreatedDate, ruleEvent.createdAtClientDate?.instant, ruleEvent.event,
        ruleDataValue.eventDate, ruleDataValue.createdDate, ruleDataValue.createdAtClientDate, ruleDataValue.event,
    ) > 0
}

internal fun filterRules(rules: List<Rule>): List<Rule> =
    rules.filter { it.programStage.isNullOrEmpty() }

internal fun filterRules(
    rules: List<Rule>,
    ruleEvent: RuleEvent,
): List<Rule> =
    rules.filter { it.programStage.isNullOrEmpty() || it.programStage == ruleEvent.programStage }
