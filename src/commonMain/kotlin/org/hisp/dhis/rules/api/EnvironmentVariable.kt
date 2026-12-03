package org.hisp.dhis.rules.api

import kotlin.js.JsExport
import kotlin.jvm.JvmOverloads

/**
 * An environment variable provided by the rule engine, referenced in an expression as `V{name}`.
 *
 * @param name the name of the variable, e.g. `current_date`
 * @param valueType the type of the value of the variable, using the same types as the parameters and return values of
 * [ExpressionFunction] and [ExpressionOperator]
 * @param availableForSingleEvents whether the variable has a value when evaluating events without an enrollment
 * (single events). Variables that are derived from the enrollment are `false`.
 */
@JsExport
data class EnvironmentVariable
    @JvmOverloads
    constructor(
        val name: String,
        val valueType: ExpressionValueType,
        val availableForSingleEvents: Boolean = true,
    )
