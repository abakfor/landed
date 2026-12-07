package landed.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import landed.AppModel
import landed.model.DueState
import landed.model.Journey
import landed.model.StepView

@Composable
fun JourneyScreen(model: AppModel, journey: Journey) {
    val ticked = model.ticked
    val done = journey.doneCount(ticked)

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("${journey.route.uppercase()} · ${journey.country.uppercase()}", style = Type.Eyebrow)
        Text("Day ${journey.dayInCountry(model.today)} in the ${journey.country}", style = Type.Display)
        Text("$done of ${journey.steps.size} steps done · tap a box to tick it", style = Type.Small)
        Bar(done.toFloat() / journey.steps.size)

        Spacer(Modifier.height(6.dp))
        Text("Up next", style = Type.Section)
        journey.upNext(model.today, ticked).forEach { view ->
            StepCard(view) { model.toggleStep(view.step.id) }
        }

        Spacer(Modifier.height(6.dp))
        Text("Your journey", style = Type.Section)
        journey.progress(ticked).forEach { stage ->
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(
                    Modifier
                        .size(26.dp)
                        .background(if (stage.complete) Palette.Accent else Color.Transparent, CircleShape)
                        .border(3.dp, if (stage.started) Palette.Accent else Palette.Rail, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    if (stage.complete) Text("✓", style = Type.Pill.copy(color = Color.White))
                }
                Text(stage.stage.label, style = if (stage.started && !stage.complete) Type.Strong else Type.Body, modifier = Modifier.fillMaxWidth(0.72f))
                Text("${stage.done}/${stage.total}", style = Type.Small)
            }
        }

        Spacer(Modifier.height(10.dp))
        Text("Everything in your plan", style = Type.Section)
        journey.progress(ticked).forEach { stage ->
            Text(stage.stage.label, style = Type.Small)
            journey.steps.filter { it.stage == stage.stage }.forEach { step ->
                StepCard(journey.view(step, model.today, ticked)) { model.toggleStep(step.id) }
            }
            Spacer(Modifier.height(4.dp))
        }
    }
}

@Composable
private fun StepCard(view: StepView, onTick: () -> Unit) {
    val (back, ink) = when (view.state) {
        DueState.DONE -> Palette.TickedBack to Palette.TickedInk
        DueState.LATE -> Palette.LateBack to Palette.LateInk
        DueState.SOON -> Palette.SoonBack to Palette.SoonInk
        DueState.OPEN -> Palette.CalmBack to Palette.CalmInk
        else -> Palette.CalmBack to Palette.CalmInk
    }
    Card(onClick = onTick) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            TickBox(view.done)
            Column(Modifier.fillMaxWidth(0.66f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    view.step.title,
                    style = Type.Strong.copy(
                        textDecoration = if (view.done) TextDecoration.LineThrough else TextDecoration.None,
                    ),
                )
                Text(view.step.summary, style = Type.Small)
            }
            Spacer(Modifier.fillMaxWidth(0.02f))
            Pill(view.badge, back, ink)
        }
    }
}
