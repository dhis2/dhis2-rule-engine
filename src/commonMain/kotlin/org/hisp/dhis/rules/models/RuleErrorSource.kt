package org.hisp.dhis.rules.models

import kotlin.js.JsExport

/**
 * Where a rule failed during evaluation.
 */
@JsExport
enum class RuleErrorSource {
    /** The rule condition failed to parse or evaluate; none of the rule's actions were evaluated. */
    RULE_CONDITION,

    /** One of the rule's actions failed; the other actions of the rule were still evaluated. */
    ACTION,
}
