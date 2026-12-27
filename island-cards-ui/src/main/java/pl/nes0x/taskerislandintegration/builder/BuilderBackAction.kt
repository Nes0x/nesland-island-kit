package pl.nes0x.taskerislandintegration.builder

/** Next action for the Back button and the predictive back gesture inside the builder. */
enum class BuilderBackAction { OptionSubgroup, OptionList, CollapsePreview, PreviousStep, Exit }

fun builderBackAction(
    focusedOption: String?,
    focusedSubgroup: Int?,
    hasPreview: Boolean,
    previewExpanded: Boolean,
    previousStep: Int?,
): BuilderBackAction = when {
    focusedOption != null && focusedSubgroup != null -> BuilderBackAction.OptionSubgroup
    focusedOption != null -> BuilderBackAction.OptionList
    hasPreview && previewExpanded -> BuilderBackAction.CollapsePreview
    previousStep != null -> BuilderBackAction.PreviousStep
    else -> BuilderBackAction.Exit
}
