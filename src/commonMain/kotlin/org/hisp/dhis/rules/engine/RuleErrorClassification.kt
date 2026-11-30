package org.hisp.dhis.rules.engine

import org.hisp.dhis.lib.expression.spi.IllegalExpressionException
import org.hisp.dhis.lib.expression.spi.MissingSupplementaryDataException
import org.hisp.dhis.lib.expression.spi.ParseException
import org.hisp.dhis.rules.models.RuleErrorKind
import org.hisp.dhis.rules.models.RuleValidationIssue

/**
 * The kind of an exception raised while evaluating a rule, and the expression issues it carries.
 *
 * @property cause the human-readable cause, used in the error message
 */
internal data class RuleErrorClassification(
    val kind: RuleErrorKind,
    val cause: String,
    val issues: List<RuleValidationIssue> = emptyList(),
)

/**
 * Classifies an exception raised while evaluating a rule condition or action.
 *
 * [RuleConfigurationException], [IllegalExpressionException] and [ParseException] all extend
 * [IllegalArgumentException], so they are checked before the generic [IllegalArgumentException],
 * which the expression functions raise when they reject their input (e.g. the
 * `InvalidArgumentException` and `TypeCoercionException` of the expression parser).
 */
internal fun classifyRuleError(e: Exception): RuleErrorClassification =
    when (e) {
        is RuleConfigurationException -> RuleErrorClassification(RuleErrorKind.CONFIGURATION, e.message.orEmpty())
        is IllegalExpressionException -> {
            val errors = e.validationErrors()
            val issues = errors.ifEmpty { listOf(RuleValidationIssue(e.message.orEmpty())) }
            RuleErrorClassification(RuleErrorKind.EXPRESSION, e.describeIssues().ifEmpty { e.message.orEmpty() }, issues)
        }
        is ParseException ->
            RuleErrorClassification(RuleErrorKind.EXPRESSION, e.message.orEmpty(), listOf(RuleValidationIssue(e.message.orEmpty())))
        // the rule engine always provides the supplementary data, so this can only be a bug
        is MissingSupplementaryDataException -> RuleErrorClassification(RuleErrorKind.UNEXPECTED, e.message.orEmpty())
        is IllegalArgumentException -> RuleErrorClassification(RuleErrorKind.INVALID_ARGUMENT, e.message.orEmpty())
        else -> RuleErrorClassification(RuleErrorKind.UNEXPECTED, e.message ?: e::class.simpleName.orEmpty())
    }
