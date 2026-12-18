package org.hisp.dhis.rules

import org.hisp.dhis.rules.api.RuleEngine
import org.hisp.dhis.rules.models.Rule
import org.hisp.dhis.rules.models.RuleAction
import org.hisp.dhis.rules.models.RuleDataValue
import org.hisp.dhis.rules.models.RuleEffect
import org.hisp.dhis.rules.models.RuleEvent
import org.hisp.dhis.rules.models.RuleEventStatus
import org.hisp.dhis.rules.models.RuleInstant
import org.hisp.dhis.rules.models.RuleLocalDate
import org.hisp.dhis.rules.models.RuleValueType
import org.hisp.dhis.rules.models.RuleVariableCurrentEvent
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * A missing numeric value is no longer replaced with 0 (DHIS2-22320): a comparison or an arithmetic
 * operation involving it is unknown (null). A rule condition treats unknown as not satisfied and an
 * action expression evaluating to unknown produces an effect without data.
 */
class MissingNumberValueTest {
    @Test
    fun comparisonWithMissingNumberIsNotSatisfied() {
        listOf(
            "#{x} == 0",
            "#{x} != 0",
            "#{x} < 5",
            "#{x} <= 5",
            "#{x} > 5",
            "#{x} >= 5",
            "#{x} + 1 == 1",
        ).forEach { condition ->
            assertTrue(evaluateMissing(condition).isEmpty(), "Condition '$condition' must not be satisfied")
        }
    }

    @Test
    fun negatedComparisonWithMissingNumberIsNotSatisfied() {
        assertTrue(evaluateMissing("!(#{x} > 5)").isEmpty())
        assertTrue(evaluateMissing("!(#{x} == 0)").isEmpty())
    }

    @Test
    fun logicalOperatorsWithMissingNumberFollowThreeValuedLogic() {
        assertTrue(evaluateMissing("#{x} > 5 && true").isEmpty())
        assertTrue(evaluateMissing("#{x} > 5 || false").isEmpty())
        assertEquals(1, evaluateMissing("#{x} > 5 || true").size)
        assertTrue(evaluateMissing("#{x} > 5 && false").isEmpty())
    }

    @Test
    fun comparisonWithNullLiteralChecksPresence() {
        assertEquals(1, evaluateMissing("#{x} == null").size)
        assertTrue(evaluateMissing("#{x} != null").isEmpty())
        assertTrue(evaluate("#{x} == null", value = "3").isEmpty())
        assertEquals(1, evaluate("#{x} != null", value = "3").size)
    }

    @Test
    fun presenceFunctionsDetectMissingNumber() {
        assertEquals(1, evaluateMissing("!d2:hasValue('x')").size)
        assertEquals(1, evaluateMissing("d2:count('x') == 0").size)
        assertEquals(1, evaluateMissing("!d2:hasValue('x') || #{x} == 0").size)
    }

    @Test
    fun missingNumberIsDistinctFromZero() {
        assertEquals(1, evaluate("#{x} == 0", value = "0").size)
        assertTrue(evaluate("#{x} != 0", value = "0").isEmpty())
        assertTrue(evaluateMissing("#{x} == 0").isEmpty())
    }

    @Test
    fun arithmeticWithMissingNumberProducesEffectWithoutData() {
        listOf(
            "#{x} + 1",
            "#{x} - 1",
            "#{x} * 2",
            "#{x} / 2",
            "#{x} % 2",
            "#{x} ^ 2",
            "-#{x}",
        ).forEach { expression ->
            val effects = evaluateMissing("true", expression)
            assertEquals(1, effects.size, "Expression '$expression' must produce an effect")
            assertNull(effects[0].data, "Expression '$expression' must evaluate to no data")
        }
    }

    @Test
    fun numericFunctionsWithMissingNumberProduceEffectWithoutData() {
        listOf(
            "d2:round(#{x})",
            "d2:floor(#{x})",
            "d2:ceil(#{x})",
            "d2:modulus(#{x}, 2)",
            "d2:exponent(#{x}, 2)",
            "d2:zing(#{x})",
        ).forEach { expression ->
            val effects = evaluateMissing("true", expression)
            assertEquals(1, effects.size, "Expression '$expression' must produce an effect")
            assertNull(effects[0].data, "Expression '$expression' must evaluate to no data")
        }
    }

    @Test
    fun functionsCountingValuesTreatMissingNumberAsAbsent() {
        assertEquals("0", evaluateMissing("true", "d2:oizp(#{x})").single().data)
        assertEquals("1", evaluateMissing("true", "d2:zpvc(#{x}, 1)").single().data)
    }

    @Test
    fun arithmeticWithPresentNumberIsUnchanged() {
        assertEquals("3", evaluate("true", "#{x} + 1", value = "2").single().data)
        assertEquals("2", evaluate("true", "d2:round(#{x})", value = "2.4").single().data)
        assertEquals(1, evaluate("#{x} < 5", value = "2").size)
    }

    @Test
    fun assignOfMissingNumberProducesEffectWithoutData() {
        val assign = RuleAction("#{x} + 1", "ASSIGN", mapOf("field" to "target_data_element"))
        val effects = evaluate(Rule("true", listOf(assign), "rule"), value = null)
        assertEquals(1, effects.size)
        assertNull(effects[0].data)
        assertEquals(assign, effects[0].ruleAction)
    }

    private fun evaluateMissing(
        condition: String,
        data: String = "1",
    ): List<RuleEffect> = evaluate(condition, data, value = null)

    private fun evaluate(
        condition: String,
        data: String = "1",
        value: String?,
    ): List<RuleEffect> {
        val action = RuleAction(data, "DISPLAYTEXT", mapOf("content" to "content", "location" to "feedback"))
        return evaluate(Rule(condition, listOf(action), "rule"), value)
    }

    private fun evaluate(
        rule: Rule,
        value: String?,
    ): List<RuleEffect> {
        val variable = RuleVariableCurrentEvent("x", true, emptyList(), X_DATA_ELEMENT, RuleValueType.NUMERIC)
        val dataValues =
            listOfNotNull(
                RuleDataValue(OTHER_DATA_ELEMENT, "1"),
                value?.let { RuleDataValue(X_DATA_ELEMENT, it) },
            )
        val event =
            RuleEvent(
                event = "event",
                programStage = "program_stage",
                programStageName = "",
                status = RuleEventStatus.ACTIVE,
                eventDate = RuleLocalDate.currentDate(),
                createdDate = RuleInstant.now(),
                createdAtClientDate = null,
                dueDate = RuleLocalDate.currentDate(),
                completedDate = null,
                organisationUnit = "",
                organisationUnitCode = null,
                dataValues = dataValues,
            )
        val context = RuleEngineTestUtils.getRuleEngineContext(rule, listOf(variable))
        return RuleEngine.getInstance().evaluate(event, null, emptyList(), context)
    }

    private companion object {
        const val X_DATA_ELEMENT = "x_data_element"
        const val OTHER_DATA_ELEMENT = "other_data_element"
    }
}
