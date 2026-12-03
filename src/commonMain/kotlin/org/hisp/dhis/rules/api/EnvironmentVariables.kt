package org.hisp.dhis.rules.api

import org.hisp.dhis.rules.utils.RuleEngineUtils

object EnvironmentVariables {
    internal val ALL: List<EnvironmentVariable> =
        listOf(
            EnvironmentVariable(RuleEngineUtils.ENV_VAR_COMPLETED_DATE, ItemValueType.DATE),
            EnvironmentVariable(RuleEngineUtils.ENV_VAR_CURRENT_DATE, ItemValueType.DATE),
            EnvironmentVariable(RuleEngineUtils.ENV_VAR_EVENT_DATE, ItemValueType.DATE),
            EnvironmentVariable(RuleEngineUtils.ENV_VAR_INCIDENT_DATE, ItemValueType.DATE, availableForSingleEvents = false),
            EnvironmentVariable(RuleEngineUtils.ENV_VAR_ENROLLMENT_DATE, ItemValueType.DATE, availableForSingleEvents = false),
            EnvironmentVariable(RuleEngineUtils.ENV_VAR_DUE_DATE, ItemValueType.DATE),
            EnvironmentVariable(RuleEngineUtils.ENV_VAR_EVENT_COUNT, ItemValueType.NUMBER),
            EnvironmentVariable(RuleEngineUtils.ENV_VAR_TEI_COUNT, ItemValueType.NUMBER, availableForSingleEvents = false),
            EnvironmentVariable(RuleEngineUtils.ENV_VAR_ENROLLMENT_COUNT, ItemValueType.NUMBER, availableForSingleEvents = false),
            EnvironmentVariable(RuleEngineUtils.ENV_VAR_EVENT_ID, ItemValueType.NUMBER),
            EnvironmentVariable(RuleEngineUtils.ENV_VAR_PROGRAM_STAGE_ID, ItemValueType.NUMBER),
            EnvironmentVariable(RuleEngineUtils.ENV_VAR_ENROLLMENT_ID, ItemValueType.NUMBER, availableForSingleEvents = false),
            EnvironmentVariable(RuleEngineUtils.ENV_VAR_ENROLLMENT_STATUS, ItemValueType.TEXT, availableForSingleEvents = false),
            EnvironmentVariable(RuleEngineUtils.ENV_VAR_EVENT_STATUS, ItemValueType.TEXT),
            EnvironmentVariable(RuleEngineUtils.ENV_VAR_OU, ItemValueType.TEXT),
            EnvironmentVariable(RuleEngineUtils.ENV_VAR_OU_CODE, ItemValueType.TEXT),
            EnvironmentVariable(RuleEngineUtils.ENV_VAR_ENVIRONMENT, ItemValueType.TEXT),
            EnvironmentVariable(RuleEngineUtils.ENV_VAR_PROGRAM_NAME, ItemValueType.TEXT),
            EnvironmentVariable(RuleEngineUtils.ENV_VAR_PROGRAM_STAGE_NAME, ItemValueType.TEXT),
        )

    @Deprecated(
        "Use RuleEngine.getExpressionSyntax().environmentVariables, which also says whether each variable is " +
            "available for single events. This property will become internal in a future major version.",
    )
    val ENV_VARIABLES: Map<String, ItemValueType> = ALL.associate { it.name to it.valueType }
}
