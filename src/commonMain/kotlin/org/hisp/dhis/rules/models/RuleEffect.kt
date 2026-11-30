package org.hisp.dhis.rules.models

import kotlin.jvm.JvmOverloads

/**
 * @property error set only on [RuleAction.ERROR] effects, describing where and why the rule failed
 */
data class RuleEffect @JvmOverloads constructor(
    val ruleId: String,
    val ruleAction: RuleAction,
    val data: String? = "",
    val error: RuleEvaluationError? = null,
)
