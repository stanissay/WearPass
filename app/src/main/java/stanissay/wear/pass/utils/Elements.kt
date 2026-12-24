/*
 * KeePass manager for Wear OS
 * Copyright (C) 2026 [stanissay]
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 */

package stanissay.wear.pass.utils

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.wear.compose.material3.CircularProgressIndicator
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.ProgressIndicatorColors
import androidx.wear.compose.material3.Text
import androidx.wear.compose.material3.ripple

@Composable
fun MainTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = ColorStyle,
        typography = TypographyStyle,
        shapes = ShapesStyle
    ) {
        Box(
            modifier = Modifier.fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
        ) { content() }
    }
}

@Composable
fun CircularBar() {
    Box(
        modifier = Modifier.fillMaxSize()
            .background(MainColors.TRANSPARENT),
        contentAlignment = Alignment.Center
    ) {
        CircularProgressIndicator(
            colors = ProgressIndicatorColors(
                indicatorBrush = SolidColor(MaterialTheme.colorScheme.secondary),
                trackBrush = SolidColor(MaterialTheme.colorScheme.primary),
                overflowTrackBrush = SolidColor(MaterialTheme.colorScheme.primary),
                disabledIndicatorBrush = SolidColor(MaterialTheme.colorScheme.secondary),
                disabledTrackBrush = SolidColor(MaterialTheme.colorScheme.primary),
                disabledOverflowTrackBrush = SolidColor(MaterialTheme.colorScheme.primary)
            )
        )
    }
}

@Composable
fun ClickableBox(
    modifier: Modifier = Modifier,
    background: Color = MainColors.TRANSPARENT,
    borderColor: Color = MainColors.TRANSPARENT,
    shape: Shape = ShapesStyle.small,
    contentAlignment: Alignment = Alignment.Center,
    rippleRadius: Dp = Dp.Unspecified,
    rippleColor: Color = MaterialTheme.colorScheme.primary,
    bounded: Boolean = true,
    onClick: () -> Unit = {},
    onLongClick: (() -> Unit)? = null,
    onDoubleClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }

    val clickModifier = when {
        onLongClick == null && onDoubleClick == null -> {
            Modifier.clickable(
                onClick = onClick,
                indication = ripple(bounded, rippleRadius, rippleColor),
                interactionSource = interactionSource
            )
        }
        onLongClick == null && onDoubleClick != null -> {
            Modifier.combinedClickable(
                onClick = onClick,
                onDoubleClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onDoubleClick()
                },
                indication = ripple(bounded, rippleRadius, rippleColor),
                interactionSource = interactionSource
            )
        }
        onLongClick != null && onDoubleClick == null -> {
            Modifier.combinedClickable(
                onClick = onClick,
                onLongClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onLongClick()
                },
                indication = ripple(bounded, rippleRadius, rippleColor),
                interactionSource = interactionSource
            )
        }
        else -> {
            Modifier.combinedClickable(
                onClick = onClick,
                onLongClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onLongClick?.invoke()
                },
                onDoubleClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onDoubleClick?.invoke()
                },
                indication = ripple(bounded, rippleRadius, rippleColor),
                interactionSource = interactionSource
            )
        }
    }

    Box(
        modifier = modifier
            .clip(shape)
            .background(background)
            .border(
                width = UiConstants.THICKNESS,
                color = borderColor,
                shape = shape
            )
            .then(clickModifier)
    ) {
        Box(
            modifier = Modifier
                .align(contentAlignment)
                .matchParentSize(),
            contentAlignment = contentAlignment
        ) { content() }
    }
}

@Composable
fun ClickableListItem(
    modifier: Modifier = Modifier,
    containerColor: Color? = null,
    height: Dp = UiConstants.BASE_SIZE,
    onClick: () -> Unit = {},
    onLongClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    ClickableBox(
        modifier = modifier.fillMaxWidth().height(height),
        background = containerColor?: MainColors.TRANSPARENT,
        borderColor = MaterialTheme.colorScheme.secondary,
        onClick = onClick,
        onLongClick = onLongClick
    ) { content() }
}

@Composable
fun KeyButton(label: String, onClick: () -> Unit) {
    ClickableBox(
        modifier = Modifier.size(UiConstants.BUTTON_SIZE),
        shape = CircleShape,
        borderColor = MaterialTheme.colorScheme.secondary,
        onClick = onClick
    ) { MainText(label) }
}

@Composable
fun StepperRow(label: String, value: Int, min: Int, max: Int, onChange: (Int) -> Unit) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = UiConstants.SPACE),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        MainText(label, style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.secondary)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(UiConstants.SPACE)) {
            ClickableBox(
                onClick = { if(value > min) onChange(value - 1) },
                modifier = Modifier.width(UiConstants.BASE_SIZE)
            ) { MainText("−") }
            Text("$value", style = MaterialTheme.typography.bodyMedium)
            ClickableBox(
                onClick = { if(value < max) onChange(value + 1) },
                modifier = Modifier.width(UiConstants.BASE_SIZE)
            ) { MainText("+") }
        }
    }
}

@Composable
fun MainText(
    text: AnnotatedString,
    modifier: Modifier = Modifier,
    style: TextStyle = MaterialTheme.typography.bodyMedium,
    fontSize: TextUnit = style.fontSize,
    textAlign: TextAlign = TextAlign.Center,
    color: Color = MaterialTheme.colorScheme.onBackground,
    maxLines: Int = Int.MAX_VALUE,
    overflow: TextOverflow = TextOverflow.Clip,
    textDecoration: TextDecoration = TextDecoration.None
) {
    Text(
        text = text,
        modifier = modifier,
        textAlign = textAlign,
        style = style,
        color = color,
        maxLines = maxLines,
        textDecoration = textDecoration,
        overflow = overflow,
        fontSize = fontSize
    )
}

@Composable
fun MainText(
    text: String,
    modifier: Modifier = Modifier,
    style: TextStyle = MaterialTheme.typography.bodyMedium,
    fontSize: TextUnit = style.fontSize,
    textAlign: TextAlign = TextAlign.Center,
    color: Color = MaterialTheme.colorScheme.onBackground,
    maxLines: Int = Int.MAX_VALUE,
    overflow: TextOverflow = TextOverflow.Clip,
    textDecoration: TextDecoration = TextDecoration.None
) {
    MainText(
        text = AnnotatedString(text),
        modifier = modifier,
        style = style,
        textAlign = textAlign,
        color = color,
        maxLines = maxLines,
        overflow = overflow,
        textDecoration = textDecoration,
        fontSize = fontSize
    )
}

@Composable
fun PageTitle(
    text: String,
    modifier: Modifier = Modifier,
    color: Color? = null
) {
    MainText(
        text = text,
        modifier = modifier,
        style = MaterialTheme.typography.displayMedium,
        textAlign = TextAlign.Center,
        color = color?: MaterialTheme.colorScheme.primary,
        maxLines = 2
    )
}

@Composable
fun SubTitle(
    text: String,
    modifier: Modifier = Modifier,
    textAlign: TextAlign = TextAlign.Center,
    color: Color? = null
) {
    MainText(
        text = text,
        modifier = modifier,
        style = MaterialTheme.typography.titleMedium,
        color = color ?: MaterialTheme.colorScheme.primary,
        textAlign = textAlign,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis
    )
}

@Composable
fun ColoredPassword(password: String) {
    val letterColor = MaterialTheme.colorScheme.onBackground
    val digitColor = MaterialTheme.colorScheme.primary
    val symbolColor = MaterialTheme.colorScheme.secondary

    val text = remember(password, letterColor) {
        buildAnnotatedString {
            var i = 0
            while (i < password.length) {
                val cp = password.codePointAt(i)
                val len = Character.charCount(cp)

                val [shown, color] = when {
                    cp == ' '.code -> "␣" to symbolColor
                    Character.isDigit(cp) -> password.substring(i, i + len) to digitColor
                    Character.isLetter(cp) -> password.substring(i, i + len) to letterColor
                    else -> password.substring(i, i + len) to symbolColor
                }
                withStyle(SpanStyle(color = color)) { append(shown) }

                i += len
            }
        }
    }

    MainText(
        text = text,
        style = MaterialTheme.typography.bodyLarge
    )
}

@Composable
fun MainDivider() {
    Box(
        modifier = Modifier
            .padding(vertical = UiConstants.SPACE)
            .fillMaxWidth().height(UiConstants.THICKNESS)
            .background(MaterialTheme.colorScheme.secondary)
    )
}

@Composable
fun MainCheckBox(check: Boolean) {
    Box(
        modifier = Modifier.size(UiConstants.BASE_SIZE_XXS)
            .clip(CircleShape)
            .background(
                if (check) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.secondary
            )
    )
}

@Composable
fun TagRow(tags: List<String>) {
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(UiConstants.SPACE),
        verticalArrangement = Arrangement.spacedBy(UiConstants.SPACE),
    ) {
        tags.forEach { tag ->
            Box(
                modifier = Modifier.background(color = MaterialTheme.colorScheme.primary, shape = MaterialTheme.shapes.extraSmall).padding(UiConstants.THICKNESS),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier.background(color = MaterialTheme.colorScheme.background, shape = MaterialTheme.shapes.extraSmall),
                    contentAlignment = Alignment.Center
                ) {
                    MainText(
                        text = tag,
                        style = MaterialTheme.typography.labelMedium,
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = UiConstants.SPACE)
                    )
                }
            }
        }
    }
}