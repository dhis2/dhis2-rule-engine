package org.hisp.dhis.rules.models

/**
 * Describes why a rule produced an [RuleAction.ERROR] effect.
 *
 * @property source where the rule failed: its condition or one of its actions
 * @property kind why the rule failed
 * @property message the same human-readable message as the error effect's data
 * @property failedAction the configured action that failed; null when [source] is [RuleErrorSource.RULE_CONDITION]
 * @property expression the expression that failed: the rule condition or the action data
 * @property issues the problems found in the expression, for [RuleErrorKind.EXPRESSION] errors
 */
data class RuleEvaluationError(
    val source: RuleErrorSource,
    val kind: RuleErrorKind,
    val message: String,
    val failedAction: RuleAction? = null,
    val expression: String? = null,
    val issues: List<RuleValidationIssue> = emptyList(),
)
