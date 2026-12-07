package landed.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import landed.AppModel
import landed.model.Ladder
import landed.model.Route

@Composable
fun MeScreen(model: AppModel) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("Me", style = Type.Heading)

        Card {
            Text("Why you are here", style = Type.Strong)
            Text("It decides which paperwork is yours.", style = Type.Small)
            Spacer(Modifier.height(4.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Route.entries.forEach { route ->
                    Choice(route.label, model.route == route, Modifier.weight(1f)) { model.setRoute(route) }
                }
            }
        }

        Card {
            Text("When you arrived", style = Type.Strong)
            Text(
                model.arrival?.let { "${it.fullLabel()} · ${model.journey?.headline(model.today)}" }
                    ?: "Not set",
                style = Type.Body,
            )
            Text("Every date in your plan is counted from this day.", style = Type.Small)
            Spacer(Modifier.height(4.dp))
            listOf("Today" to 0, "A week ago" to 7, "Two weeks ago" to 12, "A month ago" to 30, "In a week" to -7)
                .forEach { (label, daysAgo) ->
                    QuietButton(label, modifier = Modifier.fillMaxWidth()) { model.moveArrival(daysAgo) }
                    Spacer(Modifier.height(6.dp))
                }
        }

        Card {
            Text("Hellos a week", style = Type.Strong)
            Text(
                "Your own goal, not the app's. Two is small enough to keep in a bad week.",
                style = Type.Small,
            )
            Spacer(Modifier.height(4.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                Ladder.GOAL_RANGE.forEach { goal ->
                    Choice("$goal", model.hellos.weeklyGoal == goal, Modifier.weight(1f)) {
                        model.setWeeklyGoal(goal)
                    }
                }
            }
        }

        Card {
            Text("Where your data is", style = Type.Strong)
            Text(
                "On this device, and nowhere else. There is no account and no server: your plan, " +
                    "your hellos and anything you paste into Letter Lens stay in one file that " +
                    "belongs to this app.",
                style = Type.Body,
            )
        }

        Card {
            Text("What this app is not", style = Type.Strong)
            Text(
                "It is general guidance, not legal or immigration advice — every step links to " +
                    "the official page, and that page is what counts.",
                style = Type.Body,
            )
            Text(
                "Hellos is not therapy. It is built for everyday shyness. If social fear is " +
                    "large enough to shape your life, a GP or your university wellbeing service " +
                    "is the right place to take it.",
                style = Type.Body,
            )
        }

        Card(background = if (model.confirmingStartOver) Palette.LateBack else Palette.Card) {
            Text("Start over", style = Type.Strong)
            if (model.confirmingStartOver) {
                Text(
                    "This clears your plan, every hello you have logged and your settings. It " +
                        "cannot be undone, and there is no copy anywhere else.",
                    style = Type.Body.copy(color = Palette.LateInk),
                )
                Spacer(Modifier.height(4.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PrimaryButton("Yes, clear everything") { model.startOver() }
                    QuietButton("Keep my data") { model.cancelStartOver() }
                }
            } else {
                Text("Clears everything on this device.", style = Type.Small)
                Spacer(Modifier.height(4.dp))
                QuietButton("Start over") { model.askToStartOver() }
            }
        }
    }
}
