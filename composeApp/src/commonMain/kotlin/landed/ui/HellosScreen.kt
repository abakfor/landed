package landed.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import landed.AppModel
import landed.model.Challenge
import landed.model.Hello
import landed.model.HellosStatus
import landed.model.Ladder

@Composable
fun HellosScreen(model: AppModel) {
    val open = model.openChallenge
    if (open != null) ChallengePage(model, open) else LadderPage(model)
}

@Composable
private fun LadderPage(model: AppModel) {
    val status = model.hellos
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("Hellos", style = Type.Heading)
        Text("Moving is two lists: paperwork and people. This is the people list.", style = Type.Small)

        Card {
            Text(status.rank.label, style = Type.Heading)
            Text(
                buildString {
                    append("${status.points} points")
                    status.pointsToNext?.let { append(" · $it to ${status.nextRank?.label}") }
                },
                style = Type.Small,
            )
            Bar(status.rankProgress)
            Spacer(Modifier.height(4.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                Stat("${status.doneThisWeek}/${Ladder.WEEKLY_GOAL}", "This week")
                Stat("${status.streakWeeks}", "Week streak")
                Stat("${status.total}", "All hellos")
            }
        }

        status.surpriseSentence()?.let { sentence ->
            Card(background = Palette.Insight) {
                Text("Your fear vs reality", style = Type.Strong.copy(color = Palette.InsightInk))
                Text(sentence, style = Type.Body.copy(color = Palette.InsightInk))
            }
        }

        Ladder.levels.forEach { level ->
            val unlocked = status.isUnlocked(level.number)
            Spacer(Modifier.height(4.dp))
            Text("Level ${level.number} · ${level.name}", style = Type.Section)
            Text(
                if (unlocked) level.note
                else "Locked. Do ${Ladder.TO_UNLOCK_NEXT} on level ${level.number - 1} to open it.",
                style = Type.Small,
            )
            level.challenges.forEach { challenge ->
                ChallengeRow(challenge, status, unlocked) { model.open(challenge.id) }
            }
        }
    }
}

@Composable
private fun Stat(value: String, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = Type.Heading.copy(color = Palette.Accent, fontSize = Type.Section.fontSize))
        Text(label, style = Type.Small)
    }
}

@Composable
private fun ChallengeRow(
    challenge: Challenge,
    status: HellosStatus,
    unlocked: Boolean,
    onOpen: () -> Unit,
) {
    val done = status.isDone(challenge.id)
    val times = status.timesDone(challenge.id)
    Card(
        onClick = if (unlocked) onOpen else null,
        background = if (unlocked) Palette.Card else Palette.Locked,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(
                Modifier
                    .size(28.dp)
                    .background(if (done) Palette.Ticked else Palette.CalmBack, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Text(if (done) "✓" else if (unlocked) "" else "·", style = Type.Pill.copy(color = Color.White))
            }
            Column(Modifier.fillMaxWidth(0.7f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(challenge.title, style = Type.Strong)
                Text(
                    when {
                        !unlocked -> "Locked"
                        challenge.boss && times > 0 -> "Monthly challenge · done $times times"
                        challenge.boss -> "Monthly challenge · ${challenge.tiny}"
                        times > 1 -> "Done $times times · ${challenge.tiny}"
                        else -> challenge.tiny
                    },
                    style = Type.Small,
                )
            }
            Spacer(Modifier.fillMaxWidth(0.04f))
            Text("+${challenge.points}", style = Type.Strong.copy(color = Palette.Accent))
        }
    }
}

@Composable
private fun ChallengePage(model: AppModel, challengeId: String) {
    val challenge = Ladder.challenge(challengeId) ?: return
    val level = Ladder.level(challenge.level)
    val earned = model.justEarned

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            "← Back to the ladder",
            style = Type.Strong.copy(color = Palette.Accent),
            modifier = Modifier.clickable { model.closeChallenge() },
        )
        Text("LEVEL ${challenge.level} · ${level?.name?.uppercase() ?: ""}", style = Type.Eyebrow)
        Text(challenge.title, style = Type.Heading)

        if (earned != null) {
            Card {
                Text(
                    if (earned > 0) "+$earned points" else "Logged again",
                    style = Type.Display.copy(color = Palette.Accent),
                )
                Text(
                    "You expected ${Hello.label(model.expected ?: 3)}, it was " +
                        "${Hello.label(model.actual ?: 3)}. Every hello makes the next one cheaper.",
                    style = Type.Body,
                )
                if (earned == 0) {
                    Text(
                        "No points this time: those land once per challenge. The hello still counts " +
                            "towards your week and your streak.",
                        style = Type.Small,
                    )
                }
                Spacer(Modifier.height(4.dp))
                PrimaryButton("Back to the ladder") { model.closeChallenge() }
            }
        } else {
            Card {
                Text("Start tiny", style = Type.Strong)
                Text(challenge.tiny, style = Type.Body)
                Text(challenge.tip, style = Type.Small)
            }
            Card {
                Text("Before: how do you think it will go?", style = Type.Strong)
                RatingRow(Hello.RATING_LABELS, model.expected) { model.rateExpected(it) }
            }
            Card {
                Text("After: how did it actually go?", style = Type.Strong)
                RatingRow(Hello.RATING_LABELS, model.actual) { model.rateActual(it) }
                Spacer(Modifier.height(4.dp))
                PrimaryButton("I did it", enabled = model.canFinish) { model.finishChallenge() }
                Text(
                    "Both ratings are needed. Comparing the fear with what happened is the whole point.",
                    style = Type.Small,
                )
            }
        }
    }
}
