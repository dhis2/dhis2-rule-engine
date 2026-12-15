package org.hisp.dhis.rules

import org.hisp.dhis.lib.expression.spi.MissingSupplementaryDataException
import org.hisp.dhis.rules.api.RuleEngine
import org.hisp.dhis.rules.api.RuleEngineContext
import org.hisp.dhis.rules.engine.RuleConfigurationException
import org.hisp.dhis.rules.engine.classifyRuleError
import org.hisp.dhis.rules.models.*
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class RuleErrorEffectTest {
    private val variables =
        listOf(
            RuleVariableCurrentEvent("text", true, ArrayList(), "de_text", RuleValueType.TEXT),
            RuleVariableCurrentEvent("age", true, ArrayList(), "de_age", RuleValueType.NUMERIC),
        )

    private val event =
        RuleEvent(
            event = "event",
            programStage = "stage",
            programStageName = "",
            status = RuleEventStatus.ACTIVE,
            eventDate = RuleLocalDate.currentDate(),
            createdDate = RuleInstant.now(),
            createdAtClientDate = null,
            dueDate = RuleLocalDate.currentDate(),
            organisationUnit = "",
            organisationUnitCode = "",
            completedDate = null,
            dataValues = listOf(RuleDataValue("de_text", "abc"), RuleDataValue("de_age", "12.5")),
        )

    private val enrollment =
        RuleEnrollment(
            enrollment = "enrollment",
            programName = "program",
            incidentDate = RuleLocalDate.currentDate(),
            enrollmentDate = RuleLocalDate.currentDate(),
            status = RuleEnrollmentStatus.ACTIVE,
            organisationUnit = "ou",
            organisationUnitCode = "ou_code",
            attributeValues = emptyList(),
        )

    private fun assign(
        data: String,
        field: String = "target",
    ) = RuleAction(data, RuleAction.ASSIGN, mapOf("field" to field))

    private fun context(vararg rules: Rule) = RuleEngineContext(rules.toList(), variables, environment = TriggerEnvironment.SERVER)

    private fun evaluateAll(vararg rules: Rule): List<RuleEffect> =
        RuleEngine.getInstance().evaluateAll(null, listOf(event), context(*rules)).single().ruleEffects

    private fun singleActionError(data: String): RuleEvaluationError {
        val action = assign(data)
        val effect = evaluateAll(Rule("true", listOf(action), "rule", "name")).single { it.error != null }
        assertEquals(RuleAction.ERROR, effect.ruleAction.type)
        val error = assertNotNull(effect.error)
        assertEquals(RuleErrorSource.ACTION, error.source)
        assertEquals(action, error.failedAction)
        assertEquals(data, error.expression)
        assertEquals(effect.data, error.message)
        return error
    }

    @Test
    fun invalidConditionProducesConditionExpressionError() {
        val rule = Rule("#{nope} > 1", listOf(assign("1")), "rule", "name")
        val effect = evaluateAll(rule).first()
        assertEquals(RuleAction.ERROR, effect.ruleAction.type)
        val error = assertNotNull(effect.error)
        assertEquals(RuleErrorSource.RULE_CONDITION, error.source)
        assertEquals(RuleErrorKind.EXPRESSION, error.kind)
        assertNull(error.failedAction)
        assertEquals("#{nope} > 1", error.expression)
        assertTrue(error.issues.any { it.message.contains("nope") }, error.issues.toString())
        assertTrue(error.message.startsWith("Rule name with id rule"), error.message)
        assertTrue(error.message.contains("raised an error"), error.message)
    }

    @Test
    fun unparsableConditionProducesConditionExpressionError() {
        val error = assertNotNull(evaluateAll(Rule("1 +", listOf(assign("1")), "rule")).first().error)
        assertEquals(RuleErrorSource.RULE_CONDITION, error.source)
        assertEquals(RuleErrorKind.EXPRESSION, error.kind)
        assertTrue(error.issues.isNotEmpty())
    }

    @Test
    fun failedActionErrorTakesItsPlaceAmongTheRuleEffects() {
        val a1 = assign("'one'", "f1")
        val a2 = assign("#{nope}", "f2")
        val a3 = assign("'three'", "f3")
        val effects = evaluateAll(Rule("true", listOf(a1, a2, a3), "rule"))
        assertEquals(4, effects.size)
        assertEquals(a1, effects[0].ruleAction)
        assertEquals("one", effects[0].data)
        assertNull(effects[0].error)
        assertEquals(RuleAction.ERROR, effects[1].ruleAction.type)
        assertEquals(a2, effects[1].error?.failedAction)
        assertEquals(RuleEffect("rule", a2, null), effects[2])
        assertEquals(a3, effects[3].ruleAction)
        assertEquals("three", effects[3].data)
        assertNull(effects[3].error)
    }

    @Test
    fun zScoreWithAgeOutOfTableIsInvalidArgument() {
        val error = singleActionError("d2:zScoreWFA(#{age}, 10, 'male')")
        assertEquals(RuleErrorKind.INVALID_ARGUMENT, error.kind)
        assertEquals("target", error.failedAction?.field())
        assertTrue(error.issues.isEmpty())
        assertTrue(error.message.contains("rejected its input"), error.message)
        assertTrue(error.message.contains("ageInMonths"), error.message)
    }

    @Test
    fun nonIntegerArgumentIsInvalidArgument() {
        assertEquals(RuleErrorKind.INVALID_ARGUMENT, singleActionError("d2:substring('abc', 1.5, 3)").kind)
    }

    @Test
    fun malformedAssignIsConfigurationError() {
        val effect = evaluateAll(Rule("true", listOf(RuleAction("2+2", RuleAction.ASSIGN)), "rule")).single()
        val error = assertNotNull(effect.error)
        assertEquals(RuleErrorSource.ACTION, error.source)
        assertEquals(RuleErrorKind.CONFIGURATION, error.kind)
        assertTrue(error.message.contains("raised an error"), error.message)
    }

    @Test
    fun unknownVariableInActionIsExpressionError() {
        val error = singleActionError("#{nope} + 1")
        assertEquals(RuleErrorKind.EXPRESSION, error.kind)
        assertTrue(error.issues.any { it.message.contains("nope") }, error.issues.toString())
    }

    @Test
    fun variableValueOfWrongTypeIsInvalidArgument() {
        assertEquals(RuleErrorKind.INVALID_ARGUMENT, singleActionError("d2:floor(#{text})").kind)
    }

    @Test
    fun literalOfWrongTypeIsExpressionError() {
        assertEquals(RuleErrorKind.EXPRESSION, singleActionError("d2:floor('abc')").kind)
    }

    @Test
    fun actionErrorMessageNamesTheActionType() {
        val error = singleActionError("#{nope}")
        assertTrue(error.message.startsWith("Action ASSIGN from rule name with id rule"), error.message)
        assertFalse(error.message.contains("RuleAction"), error.message)
    }

    @Test
    fun exceptionsAreClassifiedInOrder() {
        assertEquals(RuleErrorKind.CONFIGURATION, classifyRuleError(RuleConfigurationException("bad")).kind)
        assertEquals(RuleErrorKind.INVALID_ARGUMENT, classifyRuleError(IllegalArgumentException("bad")).kind)
        assertEquals(RuleErrorKind.UNEXPECTED, classifyRuleError(MissingSupplementaryDataException("d2:hasUserRole", "USER_ROLES")).kind)
        assertEquals(RuleErrorKind.UNEXPECTED, classifyRuleError(NullPointerException()).kind)
        assertEquals(RuleErrorKind.UNEXPECTED, classifyRuleError(IllegalStateException("bad")).kind)
        assertEquals(RuleErrorKind.UNEXPECTED, classifyRuleError(UnsupportedOperationException("bad")).kind)
    }

    @Test
    fun singleTargetEventEvaluationReturnsErrorEffects() {
        val ok = assign("'ok'", "f1")
        val rules = arrayOf(Rule("true", listOf(ok, assign("#{nope}", "f2")), "r1"), Rule("#{nope}", listOf(ok), "r2"))

        val effects = RuleEngine.getInstance().evaluate(event, null, emptyList(), context(*rules))
        val all = RuleEngine.getInstance().evaluateAll(null, listOf(event), context(*rules)).single().ruleEffects
        assertEquals(all, effects)
        assertEquals(
            listOf(null, RuleErrorSource.ACTION, null, RuleErrorSource.RULE_CONDITION, null),
            effects.map { it.error?.source },
        )
        assertEquals(listOf("f1", null, "f2", null, "f1"), effects.map { it.ruleAction.field() })
    }

    @Test
    fun singleTargetEnrollmentEvaluationReturnsErrorEffects() {
        val action = assign("1")
        val rule = Rule("#{nope}", listOf(action), "rule")

        val effects = RuleEngine.getInstance().evaluate(enrollment, emptyList(), context(rule))

        assertEquals(listOf(RuleErrorSource.RULE_CONDITION, null), effects.map { it.error?.source })
        assertEquals(RuleEffect("rule", action, null), effects[1])
    }

    @Test
    fun shouldAssignEmptyValueToFieldWhenAssignExpressionRejectsItsInput() {
        val action = assign("d2:zScoreWFA(#{age}, 10, 'male')")

        val effects = evaluateAll(Rule("true", listOf(action), "rule"))

        assertEquals(2, effects.size)
        assertEquals(RuleErrorKind.INVALID_ARGUMENT, effects[0].error?.kind)
        assertEquals(RuleAction.ERROR, effects[0].ruleAction.type)
        assertEquals(RuleEffect("rule", action, null), effects[1])
    }

    @Test
    fun shouldKeepOtherActionsInOrderWhenAssignExpressionRejectsItsInput() {
        val a1 = assign("'one'", "f1")
        val a2 = assign("d2:zScoreWFA(#{age}, 10, 'male')", "f2")
        val a3 = assign("'three'", "f3")

        val effects = evaluateAll(Rule("true", listOf(a1, a2, a3), "rule"))

        assertEquals(listOf(a1.type, RuleAction.ERROR, a2.type, a3.type), effects.map { it.ruleAction.type })
        assertEquals(listOf("one", effects[1].data, null, "three"), effects.map { it.data })
        assertEquals(listOf(a1, a2, a2, a3), listOf(effects[0].ruleAction, effects[1].error?.failedAction, effects[2].ruleAction, effects[3].ruleAction))
    }

    @Test
    fun shouldAssignEmptyValueToFieldWhenAssignExpressionIsInvalid() {
        val action = assign("#{nope} + 1")

        val effects = evaluateAll(Rule("true", listOf(action), "rule"))

        assertEquals(2, effects.size)
        assertEquals(RuleErrorKind.EXPRESSION, effects[0].error?.kind)
        assertEquals(RuleEffect("rule", action, null), effects[1])
    }

    @Test
    fun shouldAssignEmptyValueToAssignTargetsWhenRuleConditionRaisesAnError() {
        val assignAction = assign("'value'", "f1")
        val displayAction = RuleAction("'text'", "DISPLAYTEXT", mapOf("content" to "content", "location" to "feedback"))

        val effects = evaluateAll(Rule("d2:zScoreWFA(#{age}, 10, 'male') > 0", listOf(assignAction, displayAction), "rule"))

        assertEquals(2, effects.size)
        assertEquals(RuleErrorSource.RULE_CONDITION, effects[0].error?.source)
        assertEquals(RuleEffect("rule", assignAction, null), effects[1])
    }

    @Test
    fun shouldClearVariableForSubsequentRulesWhenRuleConditionRaisesAnError() {
        val assignText = RuleAction("'value'", RuleAction.ASSIGN, mapOf("content" to "#{text}"))
        val stale = assign("'stale'", "f2")

        val effects =
            evaluateAll(
                Rule("#{nope}", listOf(assignText), "r1", priority = 1),
                Rule("d2:hasValue(#{text})", listOf(stale), "r2", priority = 2),
            )

        assertEquals(2, effects.size)
        assertEquals(RuleErrorSource.RULE_CONDITION, effects[0].error?.source)
        assertEquals("de_text", effects[1].ruleAction.field())
        assertNull(effects[1].data)
        assertNull(effects[1].error)
    }

    @Test
    fun shouldNotAssignWhenAssignIsMalformed() {
        val effect = evaluateAll(Rule("true", listOf(RuleAction("d2:zScoreWFA(#{age}, 10, 'male')", RuleAction.ASSIGN)), "rule")).single()

        assertEquals(RuleErrorKind.CONFIGURATION, effect.error?.kind)
    }

    @Test
    fun shouldClearVariableForSubsequentRulesWhenAssignExpressionRejectsItsInput() {
        val clearText = RuleAction("d2:zScoreWFA(#{age}, 10, 'male')", RuleAction.ASSIGN, mapOf("content" to "#{text}"))
        val stale = assign("'stale'", "f2")

        val effects =
            evaluateAll(
                Rule("true", listOf(clearText), "r1", priority = 1),
                Rule("d2:hasValue(#{text})", listOf(stale), "r2", priority = 2),
            )

        assertEquals(2, effects.size)
        assertEquals(RuleErrorKind.INVALID_ARGUMENT, effects[0].error?.kind)
        assertEquals(RuleAction.ASSIGN, effects[1].ruleAction.type)
        assertEquals("de_text", effects[1].ruleAction.field())
        assertNull(effects[1].data)
        assertNull(effects[1].error)
    }

    @Test
    fun shouldReturnErrorWithEmptyAssignFromSingleTargetEvaluation() {
        val action = assign("d2:zScoreWFA(#{age}, 10, 'male')")

        val effects = RuleEngine.getInstance().evaluate(event, null, emptyList(), context(Rule("true", listOf(action), "rule")))

        assertEquals(2, effects.size)
        assertEquals(RuleErrorKind.INVALID_ARGUMENT, effects[0].error?.kind)
        assertEquals(RuleEffect("rule", action, null), effects[1])
    }
}
