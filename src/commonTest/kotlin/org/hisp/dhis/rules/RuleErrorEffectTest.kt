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

    private fun context(
        vararg rules: Rule,
        includeErrorEffects: Boolean = false,
    ) = RuleEngineContext(rules.toList(), variables, environment = TriggerEnvironment.SERVER, includeErrorEffects = includeErrorEffects)

    private fun evaluateAll(vararg rules: Rule): List<RuleEffect> =
        RuleEngine.getInstance().evaluateAll(null, listOf(event), context(*rules)).single().ruleEffects

    private fun singleActionError(data: String): RuleEvaluationError {
        val action = assign(data)
        val effect = evaluateAll(Rule("true", listOf(action), "rule", "name")).single()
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
        val effect = evaluateAll(rule).single()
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
        val error = assertNotNull(evaluateAll(Rule("1 +", listOf(assign("1")), "rule")).single().error)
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
        assertEquals(3, effects.size)
        assertEquals(a1, effects[0].ruleAction)
        assertEquals("one", effects[0].data)
        assertNull(effects[0].error)
        assertEquals(RuleAction.ERROR, effects[1].ruleAction.type)
        assertEquals(a2, effects[1].error?.failedAction)
        assertEquals(a3, effects[2].ruleAction)
        assertEquals("three", effects[2].data)
        assertNull(effects[2].error)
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
    fun singleTargetEventEvaluationReturnsErrorEffectsOnlyWhenIncluded() {
        val ok = assign("'ok'", "f1")
        val rules = arrayOf(Rule("true", listOf(ok, assign("#{nope}", "f2")), "r1"), Rule("#{nope}", listOf(ok), "r2"))

        val without = RuleEngine.getInstance().evaluate(event, null, emptyList(), context(*rules))
        assertEquals(listOf(ok), without.map { it.ruleAction })

        val with = RuleEngine.getInstance().evaluate(event, null, emptyList(), context(*rules, includeErrorEffects = true))
        val all = RuleEngine.getInstance().evaluateAll(null, listOf(event), context(*rules)).single().ruleEffects
        assertEquals(all, with)
        assertEquals(3, with.size)
        assertEquals(listOf(null, RuleErrorSource.ACTION, RuleErrorSource.RULE_CONDITION), with.map { it.error?.source })
    }

    @Test
    fun singleTargetEnrollmentEvaluationReturnsErrorEffectsOnlyWhenIncluded() {
        val rule = Rule("#{nope}", listOf(assign("1")), "rule")

        assertTrue(RuleEngine.getInstance().evaluate(enrollment, emptyList(), context(rule)).isEmpty())

        val with = RuleEngine.getInstance().evaluate(enrollment, emptyList(), context(rule, includeErrorEffects = true))
        assertEquals(RuleErrorSource.RULE_CONDITION, with.single().error?.source)
    }
}
