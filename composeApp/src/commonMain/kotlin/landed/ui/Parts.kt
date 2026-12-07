package landed.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

/** The white card everything in this app sits in. */
@Composable
fun Card(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    background: Color = Palette.Card,
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape = RoundedCornerShape(16.dp)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(background, shape)
            .border(1.dp, Palette.Line, shape)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
        content = content,
    )
}

/**
 * A badge: a deadline, a status, a count.
 *
 * It never wraps. "26 days late" broken across two lines reads as two half-thoughts, and a badge
 * is meant to be taken in at a glance; the text beside it gives way instead.
 */
@Composable
fun Pill(text: String, back: Color, ink: Color, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = Type.Pill.copy(color = ink),
        maxLines = 1,
        softWrap = false,
        modifier = modifier
            .background(back, RoundedCornerShape(50))
            .padding(horizontal = 10.dp, vertical = 5.dp),
    )
}

/** A progress rail. [fraction] is clamped, so a bad number cannot draw outside the bar. */
@Composable
fun Bar(
    fraction: Float,
    modifier: Modifier = Modifier,
    colour: Color = Palette.Accent,
    label: String? = null,
) {
    val shape = RoundedCornerShape(50)
    Box(
        modifier
            .then(
                if (label != null) Modifier.semantics {
                    contentDescription = label
                    progressBarRangeInfo = ProgressBarRangeInfo(fraction.coerceIn(0f, 1f), 0f..1f)
                } else Modifier,
            )
            .fillMaxWidth()
            .height(10.dp)
            .background(Palette.Rail, shape),
    ) {
        Box(
            Modifier
                .fillMaxWidth(fraction.coerceIn(0f, 1f))
                .height(10.dp)
                .background(colour, shape),
        )
    }
}

/**
 * The smallest thing a finger should have to hit.
 *
 * 48dp: Android's floor, and above iOS's 44pt, so one number serves every target this app has.
 */
val TOUCH_TARGET = 48.dp

/**
 * The tick box on a journey step.
 *
 * The box people see is 24dp, which is the right size next to a line of text. The box people can
 * hit is [TOUCH_TARGET], because this is the control the whole Journey tab turns on and it is
 * pressed with a thumb, often one-handed, often on a bus. The visual size and the tappable size
 * are different numbers on purpose.
 */
@Composable
fun TickBox(ticked: Boolean, onTick: (() -> Unit)? = null, label: String? = null) {
    val shape = RoundedCornerShape(7.dp)
    Box(
        modifier = Modifier
            .size(TOUCH_TARGET)
            .then(
                if (onTick != null) {
                    Modifier
                        .toggleable(value = ticked, role = Role.Checkbox, onValueChange = { onTick() })
                        .semantics { if (label != null) contentDescription = label }
                } else {
                    Modifier.clearAndSetSemantics { }
                },
            ),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(24.dp)
                .background(if (ticked) Palette.Ticked else Color.Transparent, shape)
                .border(2.dp, if (ticked) Palette.Ticked else Palette.Muted, shape),
            contentAlignment = Alignment.Center,
        ) {
            // The glyph repeats what the checkbox state already says, so it is hidden
            // from the accessibility tree rather than read out as "tick".
            if (ticked) {
                Text(
                    "✓",
                    style = Type.Pill.copy(color = Color.White),
                    modifier = Modifier.clearAndSetSemantics { },
                )
            }
        }
    }
}

/** The app's one button. */
@Composable
fun PrimaryButton(
    text: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    Box(
        modifier = modifier
            .background(if (enabled) Palette.Accent else Palette.Accent.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .heightIn(min = TOUCH_TARGET)
            .padding(horizontal = 18.dp, vertical = 13.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, style = Type.Strong.copy(color = Color.White))
    }
}

/** The quieter one, for the choice a person should not feel pushed into. */
@Composable
fun QuietButton(text: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Box(
        modifier = modifier
            .background(Palette.Card, RoundedCornerShape(12.dp))
            .border(1.dp, Palette.Line, RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .heightIn(min = TOUCH_TARGET)
            .padding(horizontal = 16.dp, vertical = 13.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, style = Type.Strong)
    }
}

/**
 * The five-point scale, used twice on a challenge: once before and once after.
 *
 * The labels are words rather than numbers alone, because "how do you think it will go" is not a
 * question anybody answers in integers.
 */
@Composable
fun RowScope.RatingButton(number: Int, label: String, chosen: Boolean, onPick: () -> Unit) {
    val shape = RoundedCornerShape(10.dp)
    Column(
        modifier = Modifier
            .weight(1f)
            .background(if (chosen) Palette.Accent else Palette.Card, shape)
            .border(1.dp, if (chosen) Palette.Accent else Palette.Line, shape)
            .clickable(onClick = onPick)
            .heightIn(min = 54.dp)
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(number.toString(), style = Type.Strong.copy(color = if (chosen) Color.White else Palette.Ink))
        Text(
            label,
            style = Type.Pill.copy(color = if (chosen) Color.White else Palette.Muted),
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
fun RatingRow(labels: List<String>, chosen: Int?, onPick: (Int) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
        labels.forEachIndexed { index, label ->
            RatingButton(index + 1, label, chosen == index + 1) { onPick(index + 1) }
        }
    }
}

/** A choice among a few: the route, the weekly goal. Chosen is filled, the rest are outlines. */
@Composable
fun Choice(text: String, chosen: Boolean, modifier: Modifier = Modifier, onPick: () -> Unit) {
    val shape = RoundedCornerShape(12.dp)
    Box(
        modifier = modifier
            .background(if (chosen) Palette.Accent else Palette.Card, shape)
            .border(1.dp, if (chosen) Palette.Accent else Palette.Line, shape)
            .selectable(selected = chosen, role = Role.RadioButton, onClick = onPick)
            .heightIn(min = TOUCH_TARGET)
            .padding(horizontal = 10.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text,
            style = Type.Strong.copy(color = if (chosen) Color.White else Palette.Ink),
            textAlign = TextAlign.Center,
        )
    }
}
