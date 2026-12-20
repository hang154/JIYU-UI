package ai.decisionos.nubi.ui.compose

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Immutable
internal class MusePalette(val dark: Boolean) {
    private fun tone(day: Long, night: Long) = Color(if (dark) night else day)

    val Canvas = tone(0xFFFFFFFF, 0xFF000000)
    val Surface = tone(0xFFF7F8FA, 0xFF141417)
    val SurfaceElevated = tone(0xFFEDF0F5, 0xFF1C1C21)
    val ActiveSegment = tone(0xFFFFFFFF, 0xFF323238)
    val GlassPill = tone(0xEDF6F7FA, 0xD91A1A1F)
    val GlassBorder = tone(0x210F172A, 0x26FFFFFF)
    val Hairline = tone(0x150F172A, 0x1AFFFFFF)
    val Popover = tone(0xFAFFFFFF, 0xF21C1C22)
    val Input = tone(0xFFF6F7FA, 0xFF17171B)
    val Inset = tone(0xFFFFFFFF, 0xFF0E0E11)
    val Chip = tone(0xFFE6EAF1, 0xFF2B2B33)
    val AssistantBubble = tone(0xFFF4F6F9, 0xFF1A1A1F)
    val UserBubbleBlue = tone(0xFF0863D5, 0xFF0A7CFF)
    val AccentBlue = tone(0xFF075FCE, 0xFF0A84FF)
    val AccentGreen = tone(0xFF06743C, 0xFF30D158)
    val AccentDanger = tone(0xFFBA2638, 0xFFFF453A)
    val Warning = tone(0xFF925200, 0xFFFFB340)
    val Link = tone(0xFF0957B2, 0xFF7CB7FF)
    val InfoSurface = tone(0xFFE4EFFF, 0xFF152946)
    val DangerSurface = tone(0xFFFFECEF, 0xFF33181A)
    val ReadySurface = tone(0xFFE1F6EB, 0xFF102A18)
    val WarningSurface = tone(0xFFFFF2DC, 0xFF2A1F10)
    val TextPrimary = tone(0xFF151922, 0xFFF5F5F7)
    val TextSecondary = tone(0xFF50596B, 0xFFA2A2AD)
    val TextMuted = tone(0xFF5A6474, 0xFF9898A3)
    val Body = tone(0xFF333B48, 0xFFDCDCE2)
}

private val day = MusePalette(false)
private val night = MusePalette(true)
private val localPalette = staticCompositionLocalOf { day }
internal val MuseColors: MusePalette
    @Composable @ReadOnlyComposable get() = localPalette.current

@Composable
fun NubiMuseTheme(content: @Composable () -> Unit) {
    val palette = if (isSystemInDarkTheme()) night else day
    val scheme = remember(palette) {
        val base = if (palette.dark) darkColorScheme() else lightColorScheme()
        base.copy(
            primary = palette.AccentBlue,
            onPrimary = Color.White,
            background = palette.Canvas,
            onBackground = palette.TextPrimary,
            surface = palette.Surface,
            onSurface = palette.TextPrimary,
            surfaceVariant = palette.SurfaceElevated,
            onSurfaceVariant = palette.TextSecondary,
            error = palette.AccentDanger,
        )
    }
    CompositionLocalProvider(localPalette provides palette) {
        MaterialTheme(colorScheme = scheme, content = content)
    }
}

/**
 * Full-screen modal touch/drag/focus barrier.
 * Guarantees clicks, drags, focus, and IME never leak through to covered screens behind an overlay.
 */
@Composable
fun MuseModalSurface(
    modifier: Modifier = Modifier,
    backgroundColor: Color = MuseColors.Canvas,
    clearBackgroundFocus: Boolean = true,
    content: @Composable BoxScope.() -> Unit,
) {
    val focusManager = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    LaunchedEffect(clearBackgroundFocus) {
        if (clearBackgroundFocus) {
            focusManager.clearFocus(force = true)
            keyboard?.hide()
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(backgroundColor)
            // Block any unconsumed click/drag from ever reaching covered sibling layers
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {},
            )
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Final)
                        event.changes.forEach { it.consume() }
                    }
                }
            },
        content = content,
    )
}

/**
 * Accessible Muse/Pickle tactile press modifier:
 * Uses native `clickable` (supports TalkBack, keyboard Enter/Space, and clean gesture arbitration)
 * paired with spring scale bounce and subtle haptic confirmation.
 */
fun Modifier.musePressable(
    pressedScale: Float = 0.94f,
    hapticEnabled: Boolean = true,
    description: String? = null,
    onClick: () -> Unit,
): Modifier = composed {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val haptic = LocalHapticFeedback.current
    val scale by animateFloatAsState(
        targetValue = if (pressed) pressedScale else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow, dampingRatio = 0.65f),
        label = "muse_press_scale",
    )

    this
        .scale(scale)
        .then(
            if (description != null) {
                Modifier.semantics { contentDescription = description }
            } else {
                Modifier
            }
        )
        .clickable(
            interactionSource = interactionSource,
            indication = null,
            role = Role.Button,
            onClick = {
                if (hapticEnabled) {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                }
                onClick()
            },
        )
}

@Composable
fun MuseFloatingHeader(
    agentName: String,
    isGenerating: Boolean,
    showDrawerButton: Boolean,
    isChatTab: Boolean,
    onOpenDrawer: () -> Unit,
    onAvatarClick: () -> Unit,
    onCallQuickClick: () -> Unit,
    onConnectorClick: () -> Unit,
    modifier: Modifier = Modifier,
    onOpenGroup: (() -> Unit)? = null,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    0f to MuseColors.Canvas.copy(alpha = 0.92f),
                    0.65f to MuseColors.Canvas.copy(alpha = 0.60f),
                    1f to Color.Transparent,
                )
            )
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp),
    ) {
        if (showDrawerButton) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(top = 4.dp)
                    .size(44.dp)
                    .musePressable(0.90f, description = "메뉴 열기", onClick = onOpenDrawer)
                    .clip(CircleShape)
                    .background(MuseColors.GlassPill)
                    .border(1.dp, MuseColors.GlassBorder, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = MuseIcons.DragHandle,
                    contentDescription = "메뉴 열기",
                    tint = MuseColors.TextPrimary,
                    modifier = Modifier.size(20.dp),
                )
            }
        }

        if (isChatTab && onOpenGroup != null) {
            Box(
                modifier = Modifier.align(Alignment.TopStart)
                    .padding(start = if (showDrawerButton) 50.dp else 0.dp, top = 4.dp)
                    .size(44.dp).musePressable(description = "단체 채팅 열기", onClick = onOpenGroup)
                    .clip(CircleShape).background(MuseColors.GlassPill)
                    .border(1.dp, MuseColors.GlassBorder, CircleShape),
                contentAlignment = Alignment.Center,
            ) { Icon(MuseIcons.Group, null, Modifier.size(21.dp), tint = MuseColors.TextPrimary) }
        }

        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .musePressable(0.93f, description = "$agentName 아바타 패널 열기", onClick = onAvatarClick),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(contentAlignment = Alignment.Center) {
                Image(
                    painter = painterResource(
                        id = if (isGenerating) R.drawable.nubi_avatar_working else R.drawable.nubi_avatar_idle
                    ),
                    contentDescription = agentName,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(60.dp)
                        .clip(CircleShape)
                        .border(
                            width = if (isGenerating) 1.5.dp else 1.dp,
                            color = if (isGenerating) Color(0x660A84FF) else MuseColors.GlassBorder,
                            shape = CircleShape,
                        ),
                )
            }
            Column(
                modifier = Modifier
                    .offset(y = (-6).dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(MuseColors.Popover)
                    .border(0.8.dp, MuseColors.GlassBorder, RoundedCornerShape(14.dp))
                    .padding(horizontal = 11.dp, vertical = 3.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = agentName,
                    color = MuseColors.TextPrimary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                )
                if (isGenerating) {
                    Text(
                        text = "처리 중",
                        color = MuseColors.TextSecondary,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                    )
                }
            }
        }

        if (isChatTab) {
            Row(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 4.dp)
                    .height(44.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .background(MuseColors.GlassPill)
                    .border(1.dp, MuseColors.GlassBorder, RoundedCornerShape(22.dp))
                    .padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .musePressable(0.88f, description = "통화 기록", onClick = onCallQuickClick),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = MuseIcons.PhoneOutline,
                        contentDescription = "통화 기록",
                        tint = MuseColors.TextPrimary,
                        modifier = Modifier.size(19.dp),
                    )
                }
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .musePressable(0.88f, description = "커넥터 및 학교 연동", onClick = onConnectorClick),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = MuseIcons.SparklesOutline,
                        contentDescription = "커넥터",
                        tint = MuseColors.TextPrimary,
                        modifier = Modifier.size(19.dp),
                    )
                }
            }
        } else {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 4.dp)
                    .size(44.dp)
                    .musePressable(0.90f, description = "커넥터 및 옵션", onClick = onConnectorClick)
                    .clip(CircleShape)
                    .background(MuseColors.GlassPill)
                    .border(1.dp, MuseColors.GlassBorder, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = MuseIcons.MoreHoriz,
                    contentDescription = "옵션",
                    tint = MuseColors.TextPrimary,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}

@Composable
fun MuseBottomNavBar(
    activeTab: NubiTab,
    unreadNotices: Int,
    onSelect: (NubiTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(MuseColors.Canvas)
            .navigationBarsPadding()
            .padding(horizontal = 8.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceAround,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        NubiTab.entries.forEach { tab ->
            val selected = tab == activeTab
            val icon = when (tab) {
                NubiTab.CHAT -> if (selected) MuseIcons.ChatFilled else MuseIcons.ChatOutline
                NubiTab.NOTICES -> if (selected) MuseIcons.BellFilled else MuseIcons.BellOutline
                NubiTab.CALLS -> if (selected) MuseIcons.PhoneFilled else MuseIcons.PhoneOutline
                NubiTab.GOALS -> if (selected) MuseIcons.CheckSquareFilled else MuseIcons.CheckSquareOutline
                NubiTab.LIBRARY -> if (selected) MuseIcons.GridFilled else MuseIcons.GridOutline
            }
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .musePressable(0.88f, description = tab.label) { onSelect(tab) },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = tab.label,
                    tint = if (selected) MuseColors.TextPrimary else MuseColors.TextSecondary,
                    modifier = Modifier.size(23.dp),
                )
                if (tab == NubiTab.NOTICES && unreadNotices > 0) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .offset(x = (-10).dp, y = 10.dp)
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(MuseColors.AccentBlue),
                    )
                }
            }
        }
    }
}
