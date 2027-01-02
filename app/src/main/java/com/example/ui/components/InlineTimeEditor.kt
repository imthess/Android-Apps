package com.example.ui.components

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalSolsticeAccent
import com.example.ui.theme.OutfitFamily
import com.example.ui.theme.visibleAccentOutline
import kotlinx.coroutines.delay

enum class InlineTimeSegment {
    HOUR,
    MINUTE,
    SECOND
}

@Composable
private fun InlineDigitBox(
    value: Int,
    range: IntRange,
    isFocused: Boolean,
    fontFamily: FontFamily,
    imeAction: ImeAction,
    focusRequester: FocusRequester,
    onFocused: () -> Unit,
    onValueChanged: (Int) -> Unit,
    onAdvanceOrDone: () -> Unit,
    label: String? = null,
    testTag: String,
    modifier: Modifier = Modifier
) {
    val visAccent = visibleAccentOutline(LocalSolsticeAccent.current)
    val maxDigits = 2
    val formatted = value.toString().padStart(2, '0')
    var fieldValue by remember {
        mutableStateOf(TextFieldValue(text = formatted, selection = TextRange(0, formatted.length)))
    }
    var selectAllOnFocus by remember { mutableStateOf(false) }

    // Keep text synced when focus moves in or when external state changes while unfocused.
    LaunchedEffect(isFocused) {
        if (isFocused) {
            fieldValue = TextFieldValue(
                text = formatted,
                selection = TextRange(0, formatted.length)
            )
            selectAllOnFocus = true
        } else {
            val committed = fieldValue.text.toIntOrNull()?.coerceIn(range.first, range.last) ?: value
            if (committed != value) onValueChanged(committed)
            val synced = committed.toString().padStart(2, '0')
            fieldValue = TextFieldValue(text = synced, selection = TextRange(synced.length))
            selectAllOnFocus = false
        }
    }

    val containerBg = if (isFocused) visAccent.copy(alpha = 0.20f) else MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.55f)
    val borderColor = if (isFocused) visAccent.copy(alpha = 0.72f) else MaterialTheme.colorScheme.outlineVariant

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxWidth()
                .height(68.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(containerBg)
                .border(if (isFocused) 1.5.dp else 1.dp, borderColor, RoundedCornerShape(16.dp))
                .clickable { focusRequester.requestFocus() }
                .padding(horizontal = 6.dp)
        ) {
            BasicTextField(
                value = fieldValue,
                onValueChange = { incoming ->
                    val rawDigits = incoming.text.filter { it.isDigit() }
                    val digitsOnly = if (selectAllOnFocus && incoming.text.length > fieldValue.text.length && incoming.text.startsWith(fieldValue.text)) {
                        // First keystroke replaces the pre-selected digits cleanly.
                        incoming.text.removePrefix(fieldValue.text).filter { it.isDigit() }.take(maxDigits)
                    } else if (selectAllOnFocus && incoming.text.length > fieldValue.text.length && incoming.text.endsWith(fieldValue.text)) {
                        incoming.text.removeSuffix(fieldValue.text).filter { it.isDigit() }.take(maxDigits)
                    } else {
                        rawDigits.take(maxDigits)
                    }
                    selectAllOnFocus = false

                    val newSelection = if (digitsOnly.length == rawDigits.length) {
                        TextRange(incoming.selection.end.coerceIn(0, digitsOnly.length))
                    } else {
                        TextRange(digitsOnly.length)
                    }
                    fieldValue = TextFieldValue(text = digitsOnly, selection = newSelection)

                    val parsed = digitsOnly.toIntOrNull()
                    if (parsed != null && parsed in range) {
                        onValueChanged(parsed)
                    }

                    // Auto-advance to the next field as soon as 2 digits are entered!
                    if (digitsOnly.length == maxDigits && imeAction == ImeAction.Next) {
                        val clamped = (parsed ?: value).coerceIn(range.first, range.last)
                        onValueChanged(clamped)
                        val padded = clamped.toString().padStart(2, '0')
                        fieldValue = TextFieldValue(text = padded, selection = TextRange(padded.length))
                        onAdvanceOrDone()
                    }
                },
                singleLine = true,
                textStyle = MaterialTheme.typography.displayMedium.copy(
                    fontFamily = fontFamily,
                    fontWeight = FontWeight.Medium,
                    fontSize = 40.sp,
                    fontFeatureSettings = "tnum",
                    textAlign = TextAlign.Center,
                    color = if (isFocused) visAccent else MaterialTheme.colorScheme.onSurface
                ),
                cursorBrush = SolidColor(visAccent),
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Number,
                    imeAction = imeAction
                ),
                keyboardActions = KeyboardActions(
                    onNext = {
                        val clamped = fieldValue.text.toIntOrNull()?.coerceIn(range.first, range.last) ?: value
                        onValueChanged(clamped)
                        val padded = clamped.toString().padStart(2, '0')
                        fieldValue = TextFieldValue(text = padded, selection = TextRange(padded.length))
                        onAdvanceOrDone()
                    },
                    onDone = {
                        val clamped = fieldValue.text.toIntOrNull()?.coerceIn(range.first, range.last) ?: value
                        onValueChanged(clamped)
                        val padded = clamped.toString().padStart(2, '0')
                        fieldValue = TextFieldValue(text = padded, selection = TextRange(padded.length))
                        onAdvanceOrDone()
                    }
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(focusRequester)
                    .onFocusChanged { state ->
                        if (state.isFocused) {
                            onFocused()
                        }
                    }
                    .testTag(testTag)
            )
        }
        if (label != null) {
            Spacer(Modifier.height(4.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = if (isFocused) visAccent else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun InlineAlarmTimeEditor(
    hourValue: Int,
    hourRange: IntRange,
    minuteValue: Int,
    initialFocus: InlineTimeSegment,
    onHourChanged: (Int) -> Unit,
    onMinuteChanged: (Int) -> Unit,
    onDone: () -> Unit,
    trailingContent: (@Composable () -> Unit)? = null
) {
    val visAccent = visibleAccentOutline(LocalSolsticeAccent.current)
    val keyboardController = LocalSoftwareKeyboardController.current
    val hourRequester = remember { FocusRequester() }
    val minuteRequester = remember { FocusRequester() }
    var focusedSegment by remember { mutableStateOf(initialFocus) }

    LaunchedEffect(Unit) {
        delay(60L)
        if (initialFocus == InlineTimeSegment.MINUTE) {
            minuteRequester.requestFocus()
        } else {
            hourRequester.requestFocus()
        }
        keyboardController?.show()
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp, horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        InlineDigitBox(
            value = hourValue,
            range = hourRange,
            isFocused = focusedSegment == InlineTimeSegment.HOUR,
            fontFamily = OutfitFamily,
            imeAction = ImeAction.Next,
            focusRequester = hourRequester,
            onFocused = {
                focusedSegment = InlineTimeSegment.HOUR
                keyboardController?.show()
            },
            onValueChanged = onHourChanged,
            onAdvanceOrDone = {
                focusedSegment = InlineTimeSegment.MINUTE
                minuteRequester.requestFocus()
                keyboardController?.show()
            },
            label = "${hourRange.first.toString().padStart(2, '0')}–${hourRange.last.toString().padStart(2, '0')}",
            testTag = "alarm_inline_hour_input",
            modifier = Modifier.weight(1f)
        )
        Text(
            text = ":",
            style = MaterialTheme.typography.displayMedium.copy(fontFamily = OutfitFamily),
            color = visAccent,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 0.dp)
        )
        InlineDigitBox(
            value = minuteValue,
            range = 0..59,
            isFocused = focusedSegment == InlineTimeSegment.MINUTE,
            fontFamily = OutfitFamily,
            imeAction = ImeAction.Done,
            focusRequester = minuteRequester,
            onFocused = {
                focusedSegment = InlineTimeSegment.MINUTE
                keyboardController?.show()
            },
            onValueChanged = onMinuteChanged,
            onAdvanceOrDone = {
                keyboardController?.hide()
                onDone()
            },
            label = "00–59",
            testTag = "alarm_inline_minute_input",
            modifier = Modifier.weight(1f)
        )
        if (trailingContent != null) {
            Spacer(Modifier.width(8.dp))
            trailingContent()
        }
        IconButton(
            onClick = {
                keyboardController?.hide()
                onDone()
            },
            modifier = Modifier.testTag("alarm_inline_done_button")
        ) {
            Icon(
                imageVector = Icons.Rounded.Check,
                contentDescription = "Done editing time",
                tint = visAccent,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

@Composable
fun InlineTimerDurationEditor(
    hours: Int,
    minutes: Int,
    seconds: Int,
    initialFocus: InlineTimeSegment,
    onHoursChanged: (Int) -> Unit,
    onMinutesChanged: (Int) -> Unit,
    onSecondsChanged: (Int) -> Unit,
    onDone: () -> Unit
) {
    val visAccent = visibleAccentOutline(LocalSolsticeAccent.current)
    val keyboardController = LocalSoftwareKeyboardController.current
    val hourRequester = remember { FocusRequester() }
    val minuteRequester = remember { FocusRequester() }
    val secondRequester = remember { FocusRequester() }
    var focusedSegment by remember { mutableStateOf(initialFocus) }

    LaunchedEffect(Unit) {
        delay(60L)
        when (initialFocus) {
            InlineTimeSegment.HOUR -> hourRequester.requestFocus()
            InlineTimeSegment.MINUTE -> minuteRequester.requestFocus()
            InlineTimeSegment.SECOND -> secondRequester.requestFocus()
        }
        keyboardController?.show()
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 14.dp, horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        InlineDigitBox(
            value = hours,
            range = 0..23,
            isFocused = focusedSegment == InlineTimeSegment.HOUR,
            fontFamily = JetBrainsMonoFamily,
            imeAction = ImeAction.Next,
            focusRequester = hourRequester,
            onFocused = {
                focusedSegment = InlineTimeSegment.HOUR
                keyboardController?.show()
            },
            onValueChanged = onHoursChanged,
            onAdvanceOrDone = {
                focusedSegment = InlineTimeSegment.MINUTE
                minuteRequester.requestFocus()
                keyboardController?.show()
            },
            label = "HR",
            testTag = "timer_inline_hour_input",
            modifier = Modifier.weight(1f)
        )
        Text(
            text = ":",
            style = MaterialTheme.typography.headlineLarge.copy(fontFamily = JetBrainsMonoFamily),
            color = visAccent
        )
        InlineDigitBox(
            value = minutes,
            range = 0..59,
            isFocused = focusedSegment == InlineTimeSegment.MINUTE,
            fontFamily = JetBrainsMonoFamily,
            imeAction = ImeAction.Next,
            focusRequester = minuteRequester,
            onFocused = {
                focusedSegment = InlineTimeSegment.MINUTE
                keyboardController?.show()
            },
            onValueChanged = onMinutesChanged,
            onAdvanceOrDone = {
                focusedSegment = InlineTimeSegment.SECOND
                secondRequester.requestFocus()
                keyboardController?.show()
            },
            label = "MIN",
            testTag = "timer_inline_minute_input",
            modifier = Modifier.weight(1f)
        )
        Text(
            text = ":",
            style = MaterialTheme.typography.headlineLarge.copy(fontFamily = JetBrainsMonoFamily),
            color = visAccent
        )
        InlineDigitBox(
            value = seconds,
            range = 0..59,
            isFocused = focusedSegment == InlineTimeSegment.SECOND,
            fontFamily = JetBrainsMonoFamily,
            imeAction = ImeAction.Done,
            focusRequester = secondRequester,
            onFocused = {
                focusedSegment = InlineTimeSegment.SECOND
                keyboardController?.show()
            },
            onValueChanged = onSecondsChanged,
            onAdvanceOrDone = {
                keyboardController?.hide()
                onDone()
            },
            label = "SEC",
            testTag = "timer_inline_second_input",
            modifier = Modifier.weight(1f)
        )
        IconButton(
            onClick = {
                keyboardController?.hide()
                onDone()
            },
            modifier = Modifier.testTag("timer_inline_done_button")
        ) {
            Icon(
                imageVector = Icons.Rounded.Check,
                contentDescription = "Done editing duration",
                tint = visAccent,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}
