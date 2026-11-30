package org.hisp.dhis.rules.engine

import org.hisp.dhis.lib.expression.Expression
import org.hisp.dhis.lib.expression.ExpressionMode
import org.hisp.dhis.lib.expression.spi.IllegalExpressionException
import org.hisp.dhis.lib.expression.spi.ParseException
import org.hisp.dhis.lib.expression.spi.ValueType
import org.hisp.dhis.rules.api.DataItem
import org.hisp.dhis.rules.api.RuleContextRequirements
import org.hisp.dhis.rules.api.RuleEngine
import org.hisp.dhis.rules.api.RuleEngineContext
import org.hisp.dhis.rules.models.*
import org.hisp.dhis.rules.utils.filterRules
import org.hisp.dhis.rules.utils.orderEvents

internal class DefaultRuleEngine : RuleEngine {
    override fun evaluate(
        target: RuleEvent,
        ruleEnrollment: RuleEnrollment?,
        ruleEvents: List<RuleEvent>,
        executionContext: RuleEngineContext,
    ): List<RuleEffect> {
        val valueMap =
            RuleVariableValueMapBuilder().build(
                executionContext.constantsValues,
                executionContext.ruleVariables,
                ruleEvents.toSet(),
                ruleEnrollment,
                target,
                environment = executionContext.environment,
            )
        return RuleConditionEvaluator(executionContext.ruleVariables).getRuleEffects(
            TrackerObjectType.EVENT,
            target.event,
            valueMap,
            RuleConditionEvaluator.convertSupplementaryData(executionContext.ruleSupplementaryData),
            filterRules(executionContext.rules, target).sorted(),
            AttributeType.DATA_ELEMENT,
            executionContext.includeErrorEffects,
        )
    }

    override fun evaluate(
        target: RuleEnrollment,
        ruleEvents: List<RuleEvent>,
        executionContext: RuleEngineContext,
    ): List<RuleEffect> {
        val valueMap =
            RuleVariableValueMapBuilder().build(
                executionContext.constantsValues,
                executionContext.ruleVariables,
                ruleEvents.toSet(),
                target,
                environment = executionContext.environment,
            )
        return RuleConditionEvaluator(executionContext.ruleVariables).getRuleEffects(
            TrackerObjectType.ENROLLMENT,
            target.enrollment,
            valueMap,
            RuleConditionEvaluator.convertSupplementaryData(executionContext.ruleSupplementaryData),
            filterRules(executionContext.rules).sorted(),
            AttributeType.TRACKED_ENTITY_ATTRIBUTE,
            executionContext.includeErrorEffects,
        )
    }

    override fun evaluateAll(
        enrollmentTarget: RuleEnrollment?,
        eventsTarget: List<RuleEvent>,
        executionContext: RuleEngineContext,
    ): List<RuleEffects> {
        val valueMap =
            RuleVariableValueMapBuilder()
                .multipleBuild(
                    executionContext.constantsValues,
                    executionContext.ruleVariables,
                    eventsTarget.toSet(),
                    enrollmentTarget,
                    environment = executionContext.environment,
                )
        return RuleEngineMultipleExecution().execute(
            executionContext.rules,
            executionContext.ruleVariables,
            valueMap,
            executionContext.ruleSupplementaryData,
        )
    }

    override fun analyzeContextRequirements(rules: List<Rule>, variables: List<RuleVariable>): RuleContextRequirements {
        return RuleEngineAnalyzer.analyzeContextRequirements(rules, variables)
    }

    override fun validate(
        expression: String,
        dataItemStore: Map<String, DataItem>,
    ): RuleValidationResult {
        // Rule condition expression should be evaluated against Boolean
        return getExpressionDescription(expression, ExpressionMode.RULE_ENGINE_CONDITION, dataItemStore)
    }

    override fun validateDataFieldExpression(
        expression: String,
        dataItemStore: Map<String, DataItem>,
    ): RuleValidationResult {
        // Rule action data field should be evaluated against all i.e Boolean, String, Date and Numerical value
        return getExpressionDescription(expression, ExpressionMode.RULE_ENGINE_ACTION, dataItemStore)
    }

    private fun getExpressionDescription(
        expression: String,
        mode: ExpressionMode,
        dataItemStore: Map<String, DataItem>,
    ): RuleValidationResult =
        try {
            val validationMap: Map<String, ValueType> = dataItemStore.mapValues { e -> e.value.valueType.toValueType() }
            Expression(expression, mode, false).validate(validationMap)
            val displayNames: Map<String, String> = dataItemStore.mapValues { e -> e.value.displayName }
            val description = Expression(expression, mode, false).describe(displayNames)
            RuleValidationResult(valid = true, description = description)
        } catch (ex: IllegalExpressionException) {
            val errors = ex.validationErrors()
            val warnings = ex.validationWarnings()
            RuleValidationResult(
                valid = false,
                exception = RuleEngineValidationException(ex),
                errorMessage = describeIssues(errors, warnings),
                errors = errors,
                warnings = warnings,
            )
        } catch (ex: ParseException) {
            RuleValidationResult(
                valid = false,
                exception = RuleEngineValidationException(ex),
                errorMessage = ex.message,
                errors = listOf(RuleValidationIssue(ex.message.orEmpty())),
            )
        }

    override fun order(
        ruleEvents: List<RuleEvent>,
    ): List<RuleEvent> {
        return orderEvents(ruleEvents)
    }
}
