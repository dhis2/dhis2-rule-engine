package org.hisp.dhis.rules.engine

import org.hisp.dhis.lib.expression.Expression
import org.hisp.dhis.lib.expression.ExpressionMode
import org.hisp.dhis.lib.expression.ast.BinaryOperator
import org.hisp.dhis.lib.expression.ast.FunctionSignature
import org.hisp.dhis.lib.expression.ast.UnaryOperator
import org.hisp.dhis.rules.api.EnvironmentVariables
import org.hisp.dhis.rules.api.ExpressionFunction
import org.hisp.dhis.rules.api.ExpressionFunctionParameter
import org.hisp.dhis.rules.api.ExpressionOperator
import org.hisp.dhis.rules.api.ExpressionValueType
import org.hisp.dhis.rules.api.RuleExpressionSyntax

/**
 * Builds the [RuleExpressionSyntax] once. It is static: it only depends on the expression parser and on the
 * environment variables the engine provides.
 */
internal object RuleExpressionSyntaxProvider {
    // Conditions and data fields share the same syntax, so the available functions and operators are the same
    val syntax: RuleExpressionSyntax by lazy {
        RuleExpressionSyntax(
            functions = Expression.getFunctions(ExpressionMode.RULE_ENGINE_CONDITION).map { it.toExpressionFunction() },
            binaryOperators = Expression.getBinaryOperators().map { it.toExpressionOperator() },
            unaryOperators =
                Expression.getUnaryOperators(ExpressionMode.RULE_ENGINE_CONDITION).map { it.toExpressionOperator() },
            environmentVariables = EnvironmentVariables.ALL.map { it.toEnvironmentVariable() },
        )
    }

    private fun FunctionSignature.toExpressionFunction() =
        ExpressionFunction(
            name = getName(),
            returnType = ExpressionValueType.from(getReturnType()),
            parameters =
                parameters.map {
                    ExpressionFunctionParameter(
                        type = ExpressionValueType.from(it.type),
                        isOptional = it.isOptional,
                        isVarargs = it.isVarargs,
                        name = it.name,
                    )
                },
        )

    private fun BinaryOperator.toExpressionOperator() =
        ExpressionOperator(
            symbol = symbol,
            aliases = aliases,
            returnType = ExpressionValueType.from(getValueType()),
            operandsType = ExpressionValueType.from(operandsType),
        )

    // unary operators expect an operand of the type they return
    private fun UnaryOperator.toExpressionOperator() =
        ExpressionOperator(
            symbol = symbol,
            aliases = aliases,
            returnType = ExpressionValueType.from(getValueType()),
            operandsType = ExpressionValueType.from(getValueType()),
        )
}
