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

package stanissay.wear.pass.vault

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.wear.compose.foundation.lazy.ScalingLazyColumn
import androidx.wear.compose.foundation.lazy.items
import androidx.wear.compose.material3.Icon
import androidx.wear.compose.material3.ListHeader
import androidx.wear.compose.material3.MaterialTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import stanissay.wear.pass.App
import stanissay.wear.pass.R
import stanissay.wear.pass.utils.ClickableListItem
import stanissay.wear.pass.utils.ColoredPassword
import stanissay.wear.pass.utils.DataConstants
import stanissay.wear.pass.utils.IconRef
import stanissay.wear.pass.utils.LocalAmbient
import stanissay.wear.pass.utils.MainColors
import stanissay.wear.pass.utils.MainDivider
import stanissay.wear.pass.utils.MainText
import stanissay.wear.pass.utils.OtpTick
import stanissay.wear.pass.utils.PageTitle
import stanissay.wear.pass.utils.Revealed
import stanissay.wear.pass.utils.SubTitle
import stanissay.wear.pass.utils.TagRow
import stanissay.wear.pass.utils.TotpParams
import stanissay.wear.pass.utils.UiConstants
import stanissay.wear.pass.utils.otpTick
import stanissay.wear.pass.utils.rememberOtpState
import stanissay.wear.pass.utils.resolveEntryColors
import kotlin.time.Duration.Companion.milliseconds

@Composable
fun GroupScreen(groupId: String?, onGroup: (String) -> Unit, onEntry: (String) -> Unit) {
    val session = (LocalContext.current.applicationContext as App).session
    val view = remember(groupId) { session.index?.group(groupId) }

    ScalingLazyColumn(modifier = Modifier.fillMaxSize()) {
        view?.let { v ->
            item { ListHeader { PageTitle(view.name) } }
            items(v.groups, key = { "g-${it.id}" }) { g ->
                ClickableListItem(height = UiConstants.BASE_SIZE_L, onClick = { onGroup(g.id) }) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(UiConstants.paddingH),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(UiConstants.SPACE)
                    ) {
                        EntryIcon(g.icon, g.name)
                        SubTitle(g.name, modifier = Modifier.weight(1f), textAlign = TextAlign.Start)
                        MainText("${g.entryCount}", color = MaterialTheme.colorScheme.secondary)
                    }
                }
            }
            items(v.entries, key = { "e-${it.id}" }) { e ->
                val rc = e.colors?.let { c -> resolveEntryColors(c, MainColors.TRANSPARENT, MaterialTheme.colorScheme.primary) }
                val otp = if (e.hasOtp) rememberOtpState(e.id) else null
                val p = otp?.params
                val accent = rc?.content ?: MaterialTheme.colorScheme.primary
                ClickableListItem(
                    containerColor = rc?.container,
                    height = UiConstants.BASE_SIZE_L,
                    onClick = { onEntry(e.id) },
                    onLongClick = { otp?.toggle() }
                ) {
                    Row(
                        modifier = Modifier.fillMaxSize()
                            .padding(UiConstants.paddingH),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(UiConstants.SPACE)
                    ) {
                        EntryIcon(e.icon, e.title, hasPasskey = e.hasPasskey, hasOtp = e.hasOtp)
                        when {
                            p != null -> OtpDisplay(
                                p = p,
                                color = accent,
                                track = accent.copy(alpha = 0.25f),
                                modifier = Modifier.weight(1f),
                                inMainList = true
                            )
                            otp?.failed == true -> Box(Modifier.weight(1f)) { MainText(stringResource(R.string.totp_error)) }
                            else -> Column(
                                horizontalAlignment = Alignment.Start,
                                verticalArrangement = Arrangement.Center
                            ) {
                                SubTitle(e.title.ifEmpty { stringResource(R.string.unnamed) }, color = rc?.content)
                                if (e.userName.isNotEmpty()) MainText(
                                    text = e.userName,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    color = rc?.content?: MaterialTheme.colorScheme.secondary
                                )
                                if (e.tags.isNotEmpty()) TagRow(e.tags)
                            }
                        }
                    }
                }
            }
            if (v.groups.isEmpty() && v.entries.isEmpty()) item { MainText(stringResource(R.string.empty)) }
        } ?: item { MainText(stringResource(R.string.no_group)) }
    }
}

@Composable
fun EntryScreen(entryId: String) {
    val ambient = LocalAmbient.current
    val session = (LocalContext.current.applicationContext as App).session
    val entry = remember(entryId) { session.index?.entry(entryId) }
    var revealed by remember(entryId) { mutableStateOf<Revealed?>(null) }
    val rc = entry?.colors?.let { c -> resolveEntryColors(c, MainColors.TRANSPARENT, MaterialTheme.colorScheme.primary) }

    LaunchedEffect(ambient) { if (ambient) revealed = null }

    LaunchedEffect(revealed?.id) {
        if (revealed != null) {
            delay(DataConstants.PASSWORD_VISIBLE_MS.milliseconds)
            revealed = null
        }
    }

    fun toggle(id: String, load: () -> String?) {
        revealed = if (revealed?.id == id) null else load()?.let { Revealed(id, it) }
    }

    ScalingLazyColumn(modifier = Modifier.fillMaxSize()) {
        entry?.let { e ->
            item { EntryIcon(e.icon, e.title, hasPasskey = e.passkey != null, hasOtp = e.hasOtp) }
            item {
                ListHeader(
                    backgroundColor = rc?.container ?: MainColors.TRANSPARENT,
                    modifier = Modifier.clip(CircleShape)
                ) { PageTitle(e.title, color = rc?.content) }
            }
            if (entry.tags.isNotEmpty()) item { TagRow(entry.tags) }
            if (e.userName.isNotEmpty()) item { Field(stringResource(R.string.login), e.userName) }
            if (e.hasPassword) {
                item {
                    val shown = revealed?.id == DataConstants.PASSWORD
                    ClickableListItem(onClick = {
                        toggle(DataConstants.PASSWORD) {
                            session.index?.password(
                                entryId
                            )
                        }
                    }) { if (shown) ColoredPassword(revealed!!.value) else MainText(stringResource(R.string.password)) }
                }
            }
            if (entry.hasOtp) item { OtpField(entryId) }
            if (e.url.isNotEmpty()) item { Field(stringResource(R.string.URL), e.url) }
            if (e.notes.isNotEmpty()) item { Field(stringResource(R.string.notes), e.notes) }

            if(entry.customFields.isNotEmpty()) {
                item { MainDivider() }
                entry.customFields.forEach { f ->
                    if (!f.isProtected) {
                        if (!f.value.isNullOrEmpty()) item { Field(f.name, f.value) }
                    } else {
                        val id = "cf:${f.name}"
                        val shown = revealed?.id == id
                        item {
                            ClickableListItem(onClick = { toggle(id) { session.index?.customFieldValue(entryId, f.name) } }) {
                                if(shown) ColoredPassword(revealed!!.value) else MainText(f.name)
                            }
                        }
                    }
                }
            }

            entry.passkey?.let { pk ->
                item { MainDivider() }
                item { Field(stringResource(R.string.passkey), "${pk.relyingParty}\n${pk.userName}") }
            }

            if (entry.attachments.isNotEmpty()) {
                item { MainDivider() }
                item { SubTitle(stringResource(R.string.attachments)) }
                items(entry.attachments) { name -> MainText(name) }
            }
        } ?: item { MainText(stringResource(R.string.no_entry)) }
    }
}

@Composable
private fun Field(label: String, value: String) {
    Column(
        modifier = Modifier.fillMaxWidth()
            .padding(UiConstants.paddingH)
    ) {
        SubTitle(label)
        MainText(value, textAlign = TextAlign.Start)
    }
}

@Composable
fun EntryIcon(icon: IconRef, title: String?, modifier: Modifier = Modifier, hideDefaultKey: Boolean = false, hasPasskey: Boolean = false, hasOtp: Boolean = false) {
    val app = LocalContext.current.applicationContext as App
    val bitmap by produceState<ImageBitmap?>(null, icon) {
        value = withContext(Dispatchers.Default) {
            icon.customId?.let { app.session.index?.customIcon(it) }
                ?: icon.builtIn
                    ?.takeUnless { hideDefaultKey && it == 0 }
                    ?.let { app.builtInIcons.get(it) }
        }
    }
    val bmp = bitmap

    Box(
        modifier = modifier.size(UiConstants.BUTTON_SIZE)
            .clip(MaterialTheme.shapes.extraSmall)
    ) {
        if (bmp != null) {
            Image(
                modifier = Modifier.fillMaxSize().align(Alignment.Center),
                bitmap = bmp,
                contentDescription = null,
                contentScale = ContentScale.Fit
            )
        } else {
            Box(
                modifier = modifier.fillMaxSize().align(Alignment.Center)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.secondary),
                contentAlignment = Alignment.Center
            ) {
                val letter = title?.firstOrNull { it.isLetterOrDigit() }?.uppercaseChar()?.toString() ?: "•"
                MainText(letter, style = MaterialTheme.typography.titleMedium)
            }
        }
        if(hasPasskey) {
            Box(
                modifier = Modifier.size(UiConstants.BASE_SIZE_XS).align(Alignment.BottomEnd)
                    .background(color = MaterialTheme.colorScheme.secondary, shape = CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    modifier = Modifier.fillMaxSize().align(Alignment.Center),
                    painter = painterResource(R.drawable.shield_24px),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        }
        if(hasOtp) {
            Box(
                modifier = Modifier.size(UiConstants.BASE_SIZE_XS).align(Alignment.BottomStart)
                    .background(color = MaterialTheme.colorScheme.secondary, shape = CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    modifier = Modifier.fillMaxSize().align(Alignment.Center),
                    painter = painterResource(R.drawable.timer_24px),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@Composable
fun OtpField(entryId: String) {
    val otp = rememberOtpState(entryId)
    ClickableListItem(onClick = otp::toggle) {
        val p = otp.params
        when {
            p != null -> OtpDisplay(p)
            otp.failed -> MainText(stringResource(R.string.totp_error))
            else -> MainText(stringResource(R.string.totp))
        }
    }
}

@Composable
fun OtpDisplay(
    p: TotpParams,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.primary,
    track: Color = MaterialTheme.colorScheme.secondary,
    inMainList: Boolean = false
) {
    val initial = remember(p) { otpTick(p, System.currentTimeMillis(), null) }
    val tick by produceState(initial, p) {
        while (true) {
            delay((1_000L - System.currentTimeMillis() % 1_000L).milliseconds)
            value = otpTick(p, System.currentTimeMillis(), value)
        }
    }

    Box(modifier = modifier.fillMaxWidth()) {
        OtpCode(
            tick = tick,
            color = color,
            modifier = Modifier.align(if(inMainList) Alignment.CenterStart else Alignment.Center)
        )
        OtpTimer(
            left = tick.left,
            period = p.period,
            color = color,
            track = track,
            modifier = Modifier.align(if(inMainList) Alignment.CenterEnd else Alignment.CenterStart).size(UiConstants.BASE_SIZE)
                .padding(UiConstants.SPACE)
        )
    }
}

@Composable
fun OtpCode(tick: OtpTick, color: Color, modifier: Modifier = Modifier) {
    MainText(
        modifier = modifier,
        text = tick.code,
        color = color,
        style = MaterialTheme.typography.titleMedium.copy(fontFamily = FontFamily.Monospace)
    )
}

@Composable
private fun OtpTimer(left: Int, period: Int, color: Color, track: Color, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val stroke = Stroke(width = UiConstants.THICKNESS.toPx(), cap = StrokeCap.Round)
            val inset = stroke.width / 2f
            val topLeft = Offset(inset, inset)
            val arc = Size(size.width - stroke.width, size.height - stroke.width)
            drawArc(
                color = track, startAngle = 0f, sweepAngle = 360f, useCenter = false,
                topLeft = topLeft, size = arc, style = stroke,
            )
            drawArc(
                color = color, startAngle = -90f, sweepAngle = 360f * left / period, useCenter = false,
                topLeft = topLeft, size = arc, style = stroke,
            )
        }
        MainText("$left", color = color, style = MaterialTheme.typography.labelMedium)
    }
}