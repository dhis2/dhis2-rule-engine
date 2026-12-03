package org.hisp.dhis.rules.api

import org.hisp.dhis.rules.engine.DefaultRuleEngine
import org.hisp.dhis.rules.engine.RuleExpressionSyntaxProvider
import org.hisp.dhis.rules.models.*
import kotlin.jvm.JvmStatic

interface RuleEngine {
    fun analyzeContextRequirements(rules: List<Rule>, variables: List<RuleVariable>): RuleContextRequirements

    fun validate(
        expression: String,
        dataItemStore: Map<String, DataItem>,
    ): RuleValidationResult

    fun validateDataFieldExpression(
        expression: String,
        dataItemStore: Map<String, DataItem>,
    ): RuleValidationResult

    fun evaluateAll(
        enrollmentTarget: RuleEnrollment?,
        eventsTarget: List<RuleEvent>,
        executionContext: RuleEngineContext,
    ): List<RuleEffects>

    fun evaluate(
        target: RuleEnrollment,
        ruleEvents: List<RuleEvent>,
        executionContext: RuleEngineContext,
    ): List<RuleEffect>

    fun evaluate(
        target: RuleEvent,
        ruleEnrollment: RuleEnrollment?,
        ruleEvents: List<RuleEvent>,
        executionContext: RuleEngineContext,
    ): List<RuleEffect>

    fun order(
        ruleEvents: List<RuleEvent>,
    ): List<RuleEvent>

    /**
     * The syntax is static: it does not depend on the state of the engine instance.
     *
     * The declared types are meant to help with suggestions and hints when writing an expression. They are not a
     * complete set of strict typing rules: the engine coerces values at evaluation time, so expressions that a strict
     * reading of the types would reject can still evaluate correctly. See [ExpressionOperator.operandsType] for
     * details.
     *
     * @return the functions, operators and environment variables that can be used in program rule expressions
     * (conditions and data field expressions)
     */
    fun getExpressionSyntax(): RuleExpressionSyntax = RuleExpressionSyntaxProvider.syntax

    companion object {
        @JvmStatic
        fun getInstance(): RuleEngine = DefaultRuleEngine()
    }
}
