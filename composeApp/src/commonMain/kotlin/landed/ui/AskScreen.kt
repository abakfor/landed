package landed.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import landed.AppModel
import landed.model.Guide

@Composable
fun AskScreen(model: AppModel) {
    var typed by remember { mutableStateOf("") }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("Ask Landed", style = Type.Heading)
        Text(
            "Answers from the guide inside the app. No network, and no guessing: a question it " +
                "cannot answer is told so.",
            style = Type.Small,
        )

        Guide.suggested.forEach { question ->
            QuietButton(question, modifier = Modifier.fillMaxWidth()) { model.ask(question) }
        }

        Spacer(Modifier.height(2.dp))
        OutlinedTextField(
            value = typed,
            onValueChange = { typed = it },
            modifier = Modifier.fillMaxWidth(),
            placeholder = { Text("Ask in your own words", style = Type.Small) },
            textStyle = Type.Body,
        )
        PrimaryButton("Ask", enabled = typed.isNotBlank()) { model.ask(typed) }

        model.reply?.let { reply ->
            Spacer(Modifier.height(4.dp))
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
                Text(
                    reply.question,
                    style = Type.Body.copy(color = Color.White),
                    modifier = Modifier
                        .fillMaxWidth(0.85f)
                        .background(Palette.Accent, RoundedCornerShape(18.dp, 18.dp, 4.dp, 18.dp))
                        .padding(12.dp),
                )
            }
            Card {
                Text(reply.answer, style = Type.Body)
            }
            Text(
                if (reply.matched) "From the guide in this app · works offline"
                else "Not in the guide · nothing was invented",
                style = Type.Small,
            )
        }
    }
}
