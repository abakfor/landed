@file:OptIn(ExperimentalComposeUiApi::class)

package landed

import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.window.ComposeViewport
import kotlinx.browser.document

/** Landed in a browser tab: the same composables, compiled to WebAssembly. */
fun main() {
    ComposeViewport(document.body!!) {
        LandedApp()
    }
}
