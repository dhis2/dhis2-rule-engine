package org.hisp.dhis.rules.api

/**
 * An operator that can be used in rule engine expressions (conditions and data fields).
 *
 * @param symbol the canonical symbol of the operator, e.g. `&&`
 * @param aliases alternative spellings of the operator that are also accepted, e.g. `and`
 * @param returnType the type of the value returned by the operator
 * @param operandsType the type expected for the operand(s). Treat it as a hint, not as a strict rule:
 * - [ExpressionValueType.SAME] (`==`, `!=`) does not require both operands to have the same type. Values are
 *   coerced before comparing, so e.g. `#{numericVar} == ''` is valid.
 * - The comparison operators (`<`, `>`, `<=`, `>=`) are declared as [ExpressionValueType.NUMBER], but at evaluation
 *   time they also compare two dates (e.g. `#{dob} < V{event_date}`) and compare two strings lexically.
 */
data class ExpressionOperator(
    val symbol: String,
    val aliases: List<String>,
    val returnType: ExpressionValueType,
    val operandsType: ExpressionValueType,
)
