package org.hisp.dhis.rules.api

import org.hisp.dhis.rules.models.Rule
import org.hisp.dhis.rules.models.RuleVariable
import org.hisp.dhis.rules.models.TriggerEnvironment
import kotlin.jvm.JvmOverloads

/**
 * @property includeErrorEffects whether the single-target [RuleEngine.evaluate] methods return the
 * [org.hisp.dhis.rules.models.RuleAction.ERROR] effects of rules whose condition or action failed, as
 * [RuleEngine.evaluateAll] always does. Off by default so that clients not expecting ERROR effects keep
 * working.
 */
data class RuleEngineContext @JvmOverloads constructor(
    val rules: List<Rule>,
    val ruleVariables: List<RuleVariable> = emptyList(),
    val ruleSupplementaryData: RuleSupplementaryData = RuleSupplementaryData(),
    val constantsValues: Map<String, String> = emptyMap(),
    val environment: TriggerEnvironment,
    val includeErrorEffects: Boolean = false,
)
