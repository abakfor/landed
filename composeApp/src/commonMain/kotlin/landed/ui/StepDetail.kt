package landed.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import landed.AppModel
import landed.model.DueState
import landed.model.Journey
import landed.model.Step

/** One step, in full: why it matters, what to bring, what to do, and the page that is the truth. */
@Composable
fun StepDetail(model: AppModel, journey: Journey, step: Step) {
    val view = journey.view(step, model.today, model.ticked)
    val (back, ink) = badgeColours(view.state)

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            "← Back to the plan",
            style = Type.Strong.copy(color = Palette.Accent),
            modifier = Modifier.clickable { model.closeStep() },
        )
        Text(step.stage.label.uppercase(), style = Type.Eyebrow)
        Text(step.title, style = Type.Heading)
        Pill(view.badge, back, ink)
        Text(step.summary, style = Type.Body)

        if (step.why.isNotBlank()) {
            Card {
                Text("Why it matters", style = Type.Strong)
                Text(step.why, style = Type.Body)
            }
        }

        if (step.documents.isNotEmpty()) {
            Card {
                Text("What you need", style = Type.Strong)
                step.documents.forEach { Text("· $it", style = Type.Body) }
            }
        }

        if (step.howTo.isNotEmpty()) {
            Card {
                Text("How to do it", style = Type.Strong)
                step.howTo.forEachIndexed { index, line ->
                    Text("${index + 1}. $line", style = Type.Body)
                }
            }
        }

        if (step.source.isNotBlank()) {
            Card {
                Text("The official page", style = Type.Strong)
                Text(step.sourceName, style = Type.Body)
                Text(step.source, style = Type.Small.copy(color = Palette.Accent))
                Text(
                    "Rules change. This app summarises; that page decides.",
                    style = Type.Small,
                )
            }
        }

        PrimaryButton(
            if (view.done) "Untick this step" else "Tick this step as done",
            modifier = Modifier,
        ) { model.toggleStep(step.id) }
        Spacer(Modifier.height(8.dp))
    }
}

internal fun badgeColours(state: DueState): Pair<androidx.compose.ui.graphics.Color, androidx.compose.ui.graphics.Color> =
    when (state) {
        DueState.DONE -> Palette.TickedBack to Palette.TickedInk
        DueState.LATE -> Palette.LateBack to Palette.LateInk
        DueState.SOON -> Palette.SoonBack to Palette.SoonInk
        else -> Palette.CalmBack to Palette.CalmInk
    }
