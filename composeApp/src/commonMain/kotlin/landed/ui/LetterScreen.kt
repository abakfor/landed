package landed.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import landed.AppModel
import landed.model.LetterReading

@Composable
fun LetterScreen(model: AppModel) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("Letter Lens", style = Type.Heading)
        Text(
            "Paste an official letter, an email or a text message. It is read on this device and " +
                "sent nowhere.",
            style = Type.Small,
        )

        OutlinedTextField(
            value = model.letterText,
            onValueChange = { model.typeLetter(it) },
            modifier = Modifier.fillMaxWidth().heightIn(min = 150.dp),
            placeholder = { Text("Paste the letter here", style = Type.Small) },
            textStyle = Type.Body,
        )

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            PrimaryButton("Explain this letter", enabled = model.letterText.isNotBlank()) { model.explainLetter() }
            QuietButton("Try a sample") { model.pasteSample() }
        }

        model.reading?.let { reading -> Reading(reading, model) }
    }
}

@Composable
private fun Reading(reading: LetterReading, model: AppModel) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (reading.scam) {
            Card(background = Palette.LateBack) {
                Pill("Likely a scam", Palette.LateBack, Palette.LateInk)
                Text("In plain words", style = Type.Strong.copy(color = Palette.LateInk))
                Text(reading.plainWords, style = Type.Body.copy(color = Palette.LateInk))
            }
        } else {
            Card {
                Pill(reading.kind.label, Palette.CalmBack, Palette.CalmInk)
                Spacer(Modifier.height(2.dp))
                Text("In plain words", style = Type.Strong)
                Text(reading.plainWords, style = Type.Body)
            }
        }

        if (reading.deadline != null || reading.amounts.isNotEmpty()) {
            Card {
                Text("Don't miss", style = Type.Strong)
                reading.deadline?.let { deadline ->
                    val days = reading.daysLeft ?: 0
                    Text(
                        deadline.fullLabel() + when {
                            days > 1 -> " · in $days days"
                            days == 1 -> " · tomorrow"
                            days == 0 -> " · today"
                            days == -1 -> " · 1 day ago"
                            else -> " · ${-days} days ago"
                        },
                        style = Type.Body,
                    )
                }
                if (reading.amounts.isNotEmpty()) {
                    Text("Money mentioned: ${reading.amounts.joinToString(", ")}", style = Type.Body)
                }
            }
        }

        if (reading.whatToDo.isNotEmpty()) {
            Card {
                Text("What to do", style = Type.Strong)
                reading.whatToDo.forEach { line ->
                    Text("· $line", style = Type.Body)
                }
            }
        }

        if (reading.stepId != null && !reading.scam) {
            PrimaryButton("Open the matching step in my plan") { model.openStepFromLetter() }
        }

        Text(
            "Letter Lens matches dates, amounts and wording. It is rules, not a model, and it can " +
                "be wrong: check anything that matters with your adviser.",
            style = Type.Small,
        )
    }
}
