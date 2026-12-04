package org.hisp.dhis.rules.api

import org.hisp.dhis.rules.utils.RuleEngineUtils

object EnvironmentVariables {
    /**
     * The environment variables with the [ItemValueType] that matches the value the engine assigns at runtime (see
     * `RuleVariableValueMapBuilder`). [ItemValueType] is kept here because the deprecated [ENV_VARIABLES] exposes it.
     */
    internal class Definition(
        val name: String,
        val valueType: ItemValueType,
        val availableForSingleEvents: Boolean = true,
    ) {
        fun toEnvironmentVariable() =
            EnvironmentVariable(name, ExpressionValueType.from(valueType.toValueType()), availableForSingleEvents)
    }

    internal val ALL: List<Definition> =
        listOf(
            Definition(RuleEngineUtils.ENV_VAR_COMPLETED_DATE, ItemValueType.DATE),
            Definition(RuleEngineUtils.ENV_VAR_CURRENT_DATE, ItemValueType.DATE),
            Definition(RuleEngineUtils.ENV_VAR_EVENT_DATE, ItemValueType.DATE),
            Definition(RuleEngineUtils.ENV_VAR_INCIDENT_DATE, ItemValueType.DATE, availableForSingleEvents = false),
            Definition(RuleEngineUtils.ENV_VAR_ENROLLMENT_DATE, ItemValueType.DATE, availableForSingleEvents = false),
            Definition(RuleEngineUtils.ENV_VAR_DUE_DATE, ItemValueType.DATE),
            Definition(RuleEngineUtils.ENV_VAR_EVENT_COUNT, ItemValueType.NUMBER),
            Definition(RuleEngineUtils.ENV_VAR_TEI_COUNT, ItemValueType.NUMBER, availableForSingleEvents = false),
            Definition(RuleEngineUtils.ENV_VAR_ENROLLMENT_COUNT, ItemValueType.NUMBER, availableForSingleEvents = false),
            Definition(RuleEngineUtils.ENV_VAR_EVENT_ID, ItemValueType.TEXT),
            Definition(RuleEngineUtils.ENV_VAR_PROGRAM_STAGE_ID, ItemValueType.TEXT),
            Definition(RuleEngineUtils.ENV_VAR_ENROLLMENT_ID, ItemValueType.TEXT, availableForSingleEvents = false),
            Definition(RuleEngineUtils.ENV_VAR_ENROLLMENT_STATUS, ItemValueType.TEXT, availableForSingleEvents = false),
            Definition(RuleEngineUtils.ENV_VAR_EVENT_STATUS, ItemValueType.TEXT),
            Definition(RuleEngineUtils.ENV_VAR_OU, ItemValueType.TEXT),
            Definition(RuleEngineUtils.ENV_VAR_OU_CODE, ItemValueType.TEXT),
            Definition(RuleEngineUtils.ENV_VAR_ENVIRONMENT, ItemValueType.TEXT),
            Definition(RuleEngineUtils.ENV_VAR_PROGRAM_NAME, ItemValueType.TEXT),
            Definition(RuleEngineUtils.ENV_VAR_PROGRAM_STAGE_NAME, ItemValueType.TEXT),
        )

    @Deprecated(
        "Use RuleEngine.getExpressionSyntax().environmentVariables, which also says whether each variable is " +
            "available for single events. This property will become internal in a future major version.",
    )
    val ENV_VARIABLES: Map<String, ItemValueType> = ALL.associate { it.name to it.valueType }
}
