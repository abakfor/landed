package landed

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import landed.model.Route
import landed.ui.AskScreen
import landed.ui.Choice
import landed.ui.HellosScreen
import landed.ui.JourneyScreen
import landed.ui.LandedTheme
import landed.ui.LetterScreen
import landed.ui.MeScreen
import landed.ui.Palette
import landed.ui.QuietButton
import landed.ui.TOUCH_TARGET
import landed.ui.Type

/**
 * The whole app, on every platform.
 *
 * A phone, a desktop window and a browser tab run this same function; the only thing that differs
 * is who calls it.
 */
@Composable
fun LandedApp(model: AppModel = remember { AppModel() }) {
    LandedTheme {
        Column(Modifier.fillMaxSize().background(Palette.Ground)) {
            val journey = model.journey
            if (journey == null) {
                FirstRun(model)
            } else {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 20.dp),
                ) {
                    when (model.tab) {
                        Tab.JOURNEY -> JourneyScreen(model, journey)
                        Tab.HELLOS -> HellosScreen(model)
                        Tab.LETTER -> LetterScreen(model)
                        Tab.ASK -> AskScreen(model)
                        Tab.ME -> MeScreen(model)
                    }
                    Spacer(Modifier.height(24.dp))
                }
                BottomBar(model)
            }
        }
    }
}

/**
 * The two questions the app has to ask.
 *
 * Why you are here decides which paperwork is yours; when you arrived decides every date in it.
 * Nothing else is asked, and nothing is asked twice.
 */
@Composable
private fun FirstRun(model: AppModel) {
    var route: Route? by remember { mutableStateOf(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
    ) {
        Text("Landed", style = Type.Display)
        Spacer(Modifier.height(8.dp))
        Text(
            "Two lists come with moving country: the paperwork, and the people. This app keeps both.",
            style = Type.Body,
        )

        Spacer(Modifier.height(24.dp))
        Text("Why are you here?", style = Type.Section)
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            Route.entries.forEach { option ->
                Choice(option.label, route == option, Modifier.weight(1f)) { route = option }
            }
        }

        val chosen = route
        if (chosen != null) {
            Spacer(Modifier.height(24.dp))
            Text("When did you arrive?", style = Type.Section)
            Spacer(Modifier.height(4.dp))
            Text(
                "Your deadlines are counted from that day. Nothing is sent anywhere.",
                style = Type.Small,
            )
            Spacer(Modifier.height(12.dp))
            listOf(
                "In a week" to -7,
                "Today" to 0,
                "About a week ago" to 7,
                "About two weeks ago" to 12,
                "About a month ago" to 30,
            ).forEach { (label, daysAgo) ->
                QuietButton(label, modifier = Modifier.fillMaxWidth()) { model.start(chosen, daysAgo) }
                Spacer(Modifier.height(8.dp))
            }
            Spacer(Modifier.height(8.dp))
            Text("You can change both later, under Me.", style = Type.Small)
        }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun BottomBar(model: AppModel) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Palette.Card)
            .padding(top = 6.dp, bottom = 10.dp),
    ) {
        Tab.entries.forEach { tab ->
            val chosen = model.tab == tab
            Column(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = TOUCH_TARGET)
                    .selectable(
                        selected = chosen,
                        role = Role.Tab,
                        onClick = { model.go(tab) },
                    )
                    .semantics { contentDescription = tab.label }
                    .padding(vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterVertically),
            ) {
                Box(
                    Modifier
                        .width(24.dp)
                        .height(4.dp)
                        .background(
                            if (chosen) Palette.Accent else Color.Transparent,
                            RoundedCornerShape(2.dp),
                        ),
                )
                Text(
                    tab.short,
                    style = Type.Pill.copy(color = if (chosen) Palette.Accent else Palette.Muted),
                )
            }
        }
    }
}
