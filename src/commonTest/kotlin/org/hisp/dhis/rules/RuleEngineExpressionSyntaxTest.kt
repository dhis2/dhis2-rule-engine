package org.hisp.dhis.rules

import org.hisp.dhis.rules.api.ExpressionFunctionParameter
import org.hisp.dhis.rules.api.ExpressionValueType
import org.hisp.dhis.rules.api.RuleEngine
import org.hisp.dhis.rules.engine.RuleVariableValueMapBuilder
import org.hisp.dhis.rules.models.RuleEnrollment
import org.hisp.dhis.rules.models.RuleEnrollmentStatus
import org.hisp.dhis.rules.models.RuleEvent
import org.hisp.dhis.rules.models.RuleEventStatus
import org.hisp.dhis.rules.models.RuleInstant
import org.hisp.dhis.rules.models.RuleLocalDate
import org.hisp.dhis.rules.models.TriggerEnvironment
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class RuleEngineExpressionSyntaxTest {
    private val syntax = RuleEngine.getInstance().getExpressionSyntax()

    @Test
    fun shouldExposeRuleEngineFunctions() {
        val functions = syntax.functions.associateBy { it.name }

        val daysBetween = assertNotNull(functions["d2:daysBetween"])
        assertEquals(ExpressionValueType.NUMBER, daysBetween.returnType)
        assertEquals(
            listOf(
                ExpressionFunctionParameter(ExpressionValueType.DATE, isOptional = false, isVarargs = false, name = "startDate"),
                ExpressionFunctionParameter(ExpressionValueType.DATE, isOptional = false, isVarargs = false, name = "endDate"),
            ),
            daysBetween.parameters,
        )

        val validatePattern = assertNotNull(functions["d2:validatePattern"])
        assertEquals(listOf("text", "regex"), validatePattern.parameters.map { it.name })

        val ceil = assertNotNull(functions["d2:ceil"])
        assertNull(ceil.parameters.single().name)

        val concatenate = assertNotNull(functions["d2:concatenate"])
        assertTrue(concatenate.parameters.last().isVarargs)

        assertTrue(functions.containsKey("d2:hasValue"))
        assertTrue(functions.containsKey("d2:inOrgUnitGroup"))
    }

    @Test
    fun shouldNotExposeFunctionsOfOtherExpressionModes() {
        val names = syntax.functions.map { it.name }

        assertFalse(names.contains("sum"))
        assertFalse(names.contains("avg"))
    }

    @Test
    fun shouldExposeBinaryOperators() {
        val operators = syntax.binaryOperators.associateBy { it.symbol }

        val and = assertNotNull(operators["&&"])
        assertEquals(listOf("and"), and.aliases)
        assertEquals(ExpressionValueType.BOOLEAN, and.returnType)
        assertEquals(ExpressionValueType.BOOLEAN, and.operandsType)

        val add = assertNotNull(operators["+"])
        assertEquals(ExpressionValueType.NUMBER, add.returnType)
        assertEquals(ExpressionValueType.NUMBER, add.operandsType)

        val eq = assertNotNull(operators["=="])
        assertEquals(ExpressionValueType.BOOLEAN, eq.returnType)
        assertEquals(ExpressionValueType.SAME, eq.operandsType)
    }

    @Test
    fun shouldExposeUnaryOperators() {
        val operators = syntax.unaryOperators.associateBy { it.symbol }

        assertEquals(setOf("+", "-", "!"), operators.keys)
        assertEquals(listOf("not"), operators.getValue("!").aliases)
        assertEquals(ExpressionValueType.BOOLEAN, operators.getValue("!").operandsType)
    }

    @Test
    fun shouldExposeEnvironmentVariablesWithTheirTypes() {
        assertEquals(
            mapOf(
                "completed_date" to ExpressionValueType.DATE,
                "current_date" to ExpressionValueType.DATE,
                "event_date" to ExpressionValueType.DATE,
                "incident_date" to ExpressionValueType.DATE,
                "enrollment_date" to ExpressionValueType.DATE,
                "due_date" to ExpressionValueType.DATE,
                "event_count" to ExpressionValueType.NUMBER,
                "tei_count" to ExpressionValueType.NUMBER,
                "enrollment_count" to ExpressionValueType.NUMBER,
                "event_id" to ExpressionValueType.STRING,
                "program_stage_id" to ExpressionValueType.STRING,
                "enrollment_id" to ExpressionValueType.STRING,
                "enrollment_status" to ExpressionValueType.STRING,
                "event_status" to ExpressionValueType.STRING,
                "org_unit" to ExpressionValueType.STRING,
                "orgunit_code" to ExpressionValueType.STRING,
                "environment" to ExpressionValueType.STRING,
                "program_name" to ExpressionValueType.STRING,
                "program_stage_name" to ExpressionValueType.STRING,
            ),
            syntax.environmentVariables.associate { it.name to it.valueType },
        )
    }

    @Test
    fun environmentVariableTypesShouldMatchTheValuesAssignedAtRuntime() {
        val enrollment =
            RuleEnrollment(
                enrollment = "enrollmentUid",
                programName = "program",
                incidentDate = RuleLocalDate.parse("2024-01-01"),
                enrollmentDate = RuleLocalDate.parse("2024-01-01"),
                status = RuleEnrollmentStatus.ACTIVE,
                organisationUnit = "orgUnitUid",
                organisationUnitCode = "orgUnitCode",
                attributeValues = emptyList(),
            )
        val event =
            RuleEvent(
                event = "eventUid",
                programStage = "programStageUid",
                programStageName = "stage",
                status = RuleEventStatus.ACTIVE,
                eventDate = RuleLocalDate.parse("2024-01-02"),
                createdDate = RuleInstant.parse("2024-01-02T00:00:00Z"),
                createdAtClientDate = null,
                dueDate = RuleLocalDate.parse("2024-01-02"),
                completedDate = RuleLocalDate.parse("2024-01-02"),
                organisationUnit = "orgUnitUid",
                organisationUnitCode = "orgUnitCode",
                dataValues = emptyList(),
            )
        val valueMap =
            RuleVariableValueMapBuilder().build(
                allConstantValues = emptyMap(),
                ruleVariables = emptyList(),
                ruleEvents = setOf(event),
                ruleEnrollment = enrollment,
                ruleEvent = event,
                environment = TriggerEnvironment.SERVER,
            )

        val expected = syntax.environmentVariables.associate { it.name to it.valueType }
        val actual =
            expected.keys.associateWith { name ->
                ExpressionValueType.from(assertNotNull(valueMap[name], "No runtime value for V{$name}").valueType)
            }
        assertEquals(expected, actual)
    }

    @Test
    fun shouldFlagVariablesNotAvailableForSingleEvents() {
        val notAvailable =
            syntax.environmentVariables
                .filterNot { it.availableForSingleEvents }
                .map { it.name }
                .toSet()

        assertEquals(
            setOf(
                "enrollment_date",
                "incident_date",
                "enrollment_status",
                "enrollment_id",
                "enrollment_count",
                "tei_count",
            ),
            notAvailable,
        )
    }
}
