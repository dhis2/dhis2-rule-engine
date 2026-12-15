package org.hisp.dhis.rules.engine

import org.hisp.dhis.rules.models.Rule
import org.hisp.dhis.rules.models.RuleAction
import org.hisp.dhis.rules.models.RuleEffect
import org.hisp.dhis.rules.models.RuleEvaluationError

/**
 * @property ruleEffects the effects of the rule's actions in action order, including the error
 * effects of actions that failed
 * @property error true if the rule condition failed, in which case [ruleEffects] holds its error effect followed
 * by the effects clearing the targets of the rule's ASSIGN actions
 */
internal data class RuleEvaluationResult(
    val rule: Rule,
    val ruleEffects: List<RuleEffect>,
    val evaluatedAs: Boolean,
    val error: Boolean,
) {
    companion object {
        fun evaluatedResult(
            rule: Rule,
            ruleEffects: List<RuleEffect>,
        ): RuleEvaluationResult = RuleEvaluationResult(rule, ruleEffects, true, false)

        fun notEvaluatedResult(rule: Rule): RuleEvaluationResult = RuleEvaluationResult(rule, emptyList(), false, false)

        fun errorRule(
            rule: Rule,
            error: RuleEvaluationError,
            emptyAssignEffects: List<RuleEffect>,
        ): RuleEvaluationResult = RuleEvaluationResult(rule, listOf(errorEffect(rule, error)) + emptyAssignEffects, false, true)

        /**
         * Builds the [RuleAction.ERROR] effect for the error. The message is kept as the action
         * data and the effect data, so consumers that only know about ERROR effects keep working.
         */
        fun errorEffect(
            rule: Rule,
            error: RuleEvaluationError,
        ): RuleEffect = RuleEffect(rule.uid, RuleAction(error.message, RuleAction.ERROR), error.message, error)
    }
}
