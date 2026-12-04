package org.hisp.dhis.rules

import org.hisp.dhis.rules.models.RuleErrorKind
import org.hisp.dhis.rules.models.RuleErrorSource
import org.hisp.dhis.rules.models.RuleValidationIssue

@JsExport
data class RuleEvaluationErrorJs(
    val source: RuleErrorSource,
    val kind: RuleErrorKind,
    val message: String,
    val failedAction: RuleActionJs? = null,
    val expression: String? = null,
    val issues: Array<RuleValidationIssue> = emptyArray(),
)
