package org.hisp.dhis.rules.models

import kotlin.js.JsExport

/**
 * Why a rule failed during evaluation, which also tells who can fix it.
 */
@JsExport
enum class RuleErrorKind {
    /**
     * The expression is invalid, e.g. an unknown variable or a literal of the wrong type.
     * The rule author fixes it.
     */
    EXPRESSION,

    /**
     * The rule or action metadata is malformed, e.g. an ASSIGN with neither field nor content.
     * The rule author fixes it.
     */
    CONFIGURATION,

    /**
     * The expression is valid, but a function rejected the input values, e.g. an age that is not
     * covered by the z-score tables, or a variable value that cannot be converted to a number.
     * Nobody has to fix the rule: the client decides how to react (warn, clear the target, ignore).
     */
    INVALID_ARGUMENT,

    /**
     * Anything else, e.g. a bug in the rule engine or the expression parser. Developers fix it.
     */
    UNEXPECTED,
}
