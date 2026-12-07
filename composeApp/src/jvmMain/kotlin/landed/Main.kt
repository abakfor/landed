package landed

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.width
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application

/**
 * Landed on the desktop.
 *
 * The window is deliberately narrow: this is a phone app, and a person at a council office desk
 * with a laptop should see the same thing their phone shows, not a stretched version of it.
 */
fun main() = application {
    Window(onCloseRequest = ::exitApplication, title = "Landed") {
        Box(contentAlignment = Alignment.TopCenter) {
            Box(Modifier.width(420.dp).fillMaxHeight()) {
                LandedApp()
            }
        }
    }
}
