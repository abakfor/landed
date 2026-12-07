package landed

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import landed.ui.AskScreen
import landed.ui.HellosScreen
import landed.ui.JourneyScreen
import landed.ui.LandedTheme
import landed.ui.LetterScreen
import landed.ui.Palette
import landed.ui.PrimaryButton
import landed.ui.QuietButton
import landed.ui.Type

/**
 * The whole app, on every platform.
 *
 * A phone, a laptop window and a browser tab run this same function; the only thing that differs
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
                    }
                    Spacer(Modifier.height(24.dp))
                }
                BottomBar(model)
            }
        }
    }
}

/** The one question the app has to ask, because every deadline in the plan hangs off it. */
@Composable
private fun FirstRun(model: AppModel) {
    Column(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.Center,
    ) {
        Text("Landed", style = Type.Display)
        Spacer(Modifier.height(8.dp))
        Text(
            "Two lists come with moving country: the paperwork, and the people. This app keeps both.",
            style = Type.Body,
        )
        Spacer(Modifier.height(20.dp))
        Text("When did you arrive?", style = Type.Section)
        Spacer(Modifier.height(4.dp))
        Text("Your deadlines are worked out from that day. Nothing is sent anywhere.", style = Type.Small)
        Spacer(Modifier.height(16.dp))
        listOf("Today" to 0, "About a week ago" to 7, "About two weeks ago" to 12, "About a month ago" to 30)
            .forEach { (label, daysAgo) ->
                QuietButton(label, modifier = Modifier.fillMaxWidth()) { model.setArrival(daysAgo) }
                Spacer(Modifier.height(8.dp))
            }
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
                    .clickable { model.go(tab) }
                    .padding(vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Box(
                    Modifier
                        .width(28.dp)
                        .height(4.dp)
                        .background(
                            if (chosen) Palette.Accent else Color.Transparent,
                            RoundedCornerShape(2.dp),
                        ),
                )
                Text(
                    tab.label,
                    style = Type.Pill.copy(color = if (chosen) Palette.Accent else Palette.Muted),
                )
            }
        }
    }
}
