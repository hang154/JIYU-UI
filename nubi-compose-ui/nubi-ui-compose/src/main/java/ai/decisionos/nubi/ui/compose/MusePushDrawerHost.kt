package ai.decisionos.nubi.ui.compose

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/**
 * Muse horizontal push-aside drawer host (`HatchSidePanelHostKt` physics):
 * - Close threshold: 0.20f of drawer width
 * - Fling threshold: 0.6f * drawerWidthPx/sec
 * - Snap duration: 250ms ease-out
 * - Gestures automatically pause when a modal overlay or IME is active so text cursor
 *   selection and covered overlays never conflict.
 * - On wide tablets (>= 840dp), docks permanently as a crisp left rail.
 */
@Composable
fun MusePushDrawerHost(
    isOpen: Boolean,
    gesturesEnabled: Boolean,
    onOpenChange: (Boolean) -> Unit,
    activeTab: NubiTab,
    onSelectTab: (NubiTab) -> Unit,
    onOpenConnectors: () -> Unit,
    onOpenAvatarPanel: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenSearch: () -> Unit,
    groupAvailable: Boolean = false,
    inGroup: Boolean = false,
    onGroup: () -> Unit = {},
    content: @Composable (isWideDocked: Boolean) -> Unit,
) {
    BoxWithConstraints(modifier = Modifier.fillMaxSize().background(MuseColors.Canvas)) {
        val isWide = maxWidth >= 840.dp
        if (isWide) {
            LaunchedEffect(isOpen) { if (isOpen) onOpenChange(false) }
            Row(modifier = Modifier.fillMaxSize()) {
                MuseDrawerPanelContent(
                    activeTab = activeTab,
                    onSelectTab = onSelectTab,
                    onOpenConnectors = onOpenConnectors,
                    onOpenAvatarPanel = onOpenAvatarPanel,
                    onOpenSettings = onOpenSettings,
                    onOpenSearch = onOpenSearch,
                    groupAvailable = groupAvailable, inGroup = inGroup, onGroup = onGroup,
                    modifier = Modifier.width(276.dp).fillMaxHeight(),
                )
                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    content(true)
                }
            }
            return@BoxWithConstraints
        }

        val density = LocalDensity.current
        val drawerWidthDp = (maxWidth * 0.80f).coerceAtMost(330.dp)
        val drawerWidthPx = with(density) { drawerWidthDp.toPx() }
        val offsetPx = remember { Animatable(0f) }
        val scope = rememberCoroutineScope()
        val haptic = LocalHapticFeedback.current
        val ease = remember { CubicBezierEasing(0.22f, 1f, 0.36f, 1f) }

        LaunchedEffect(isOpen, drawerWidthPx) {
            offsetPx.animateTo(
                targetValue = if (isOpen) drawerWidthPx else 0f,
                animationSpec = tween(durationMillis = 250, easing = ease),
            )
        }

        val progress = (offsetPx.value / drawerWidthPx).coerceIn(0f, 1f)

        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(
                    if (gesturesEnabled) {
                        Modifier.pointerInput(drawerWidthPx, isOpen) {
                            val tracker = VelocityTracker()
                            detectHorizontalDragGestures(
                                onDragStart = {
                                    tracker.resetTracking()
                                },
                                onHorizontalDrag = { change, dragAmount ->
                                    if (!isOpen && offsetPx.value <= 0f && dragAmount <= 0f) return@detectHorizontalDragGestures
                                    change.consume()
                                    tracker.addPosition(change.uptimeMillis, change.position)
                                    val target = (offsetPx.value + dragAmount).coerceIn(0f, drawerWidthPx)
                                    scope.launch { offsetPx.snapTo(target) }
                                },
                                onDragEnd = {
                                    val vx = tracker.calculateVelocity().x
                                    val flingThreshold = drawerWidthPx * 0.6f
                                    val shouldOpen = when {
                                        vx > flingThreshold -> true
                                        vx < -flingThreshold -> false
                                        isOpen -> offsetPx.value > drawerWidthPx * (1f - 0.20f)
                                        else -> offsetPx.value > drawerWidthPx * 0.20f
                                    }
                                    if (shouldOpen != isOpen) {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onOpenChange(shouldOpen)
                                    } else {
                                        scope.launch {
                                            offsetPx.animateTo(
                                                if (shouldOpen) drawerWidthPx else 0f,
                                                animationSpec = tween(250, easing = ease),
                                            )
                                        }
                                    }
                                },
                                onDragCancel = {
                                    scope.launch {
                                        offsetPx.animateTo(
                                            if (isOpen) drawerWidthPx else 0f,
                                            animationSpec = tween(250, easing = ease),
                                        )
                                    }
                                },
                            )
                        }
                    } else {
                        Modifier
                    }
                ),
        ) {
            if (progress > 0.005f) {
                MuseDrawerPanelContent(
                    activeTab = activeTab,
                    onSelectTab = {
                        onSelectTab(it)
                        onOpenChange(false)
                    },
                    onOpenConnectors = {
                        onOpenChange(false)
                        onOpenConnectors()
                    },
                    onOpenAvatarPanel = {
                        onOpenChange(false)
                        onOpenAvatarPanel()
                    },
                    onOpenSettings = {
                        onOpenChange(false)
                        onOpenSettings()
                    },
                    groupAvailable = groupAvailable, inGroup = inGroup, onGroup = onGroup,
                    onOpenSearch = {
                        onOpenChange(false)
                        onOpenSearch()
                    },
                    modifier = Modifier
                        .width(drawerWidthDp)
                        .fillMaxHeight()
                        .graphicsLayer {
                            translationX = -drawerWidthPx * 0.18f * (1f - progress)
                            alpha = (0.35f + 0.65f * progress).coerceIn(0f, 1f)
                        },
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .offset { IntOffset(offsetPx.value.roundToInt(), 0) }
                    .background(MuseColors.Canvas),
            ) {
                content(false)

                if (progress > 0.01f) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = 0.42f * progress))
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                            ) { onOpenChange(false) },
                    )
                }
            }
        }
    }
}

@Composable
private fun MuseDrawerPanelContent(
    activeTab: NubiTab,
    onSelectTab: (NubiTab) -> Unit,
    onOpenConnectors: () -> Unit,
    onOpenAvatarPanel: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenSearch: () -> Unit,
    groupAvailable: Boolean,
    inGroup: Boolean,
    onGroup: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .background(MuseColors.Canvas)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 14.dp),
    ) {
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            Text(
                text = "누비",
                color = MuseColors.TextPrimary,
                fontSize = 26.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
            )

            Spacer(Modifier.height(10.dp))
            Text(
                text = "탭",
                color = MuseColors.TextSecondary,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.padding(horizontal = 8.dp),
            )
            Text(
                text = "한 번에 바로 전환하며 스크롤과 초안이 유지됩니다",
                color = MuseColors.TextMuted,
                fontSize = 12.sp,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            )
            Spacer(Modifier.height(8.dp))

            NubiTab.entries.forEach { tab ->
                val selected = !inGroup && tab == activeTab
                val icon = when (tab) {
                    NubiTab.CHAT -> if (selected) MuseIcons.ChatFilled else MuseIcons.ChatOutline
                    NubiTab.NOTICES -> if (selected) MuseIcons.BellFilled else MuseIcons.BellOutline
                    NubiTab.CALLS -> if (selected) MuseIcons.PhoneFilled else MuseIcons.PhoneOutline
                    NubiTab.GOALS -> if (selected) MuseIcons.CheckSquareFilled else MuseIcons.CheckSquareOutline
                    NubiTab.LIBRARY -> if (selected) MuseIcons.GridFilled else MuseIcons.GridOutline
                }
                DrawerItemRow(
                    icon = icon,
                    label = tab.label,
                    selected = selected,
                    onClick = { onSelectTab(tab) },
                )
                if (tab == NubiTab.CHAT && groupAvailable) {
                    DrawerItemRow(MuseIcons.Group, "단체 채팅", inGroup, onGroup)
                }
            }

            Spacer(Modifier.height(14.dp))
            HorizontalDivider(color = MuseColors.Hairline)
            Spacer(Modifier.height(12.dp))

            Text(
                text = "더 보기",
                color = MuseColors.TextSecondary,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.padding(horizontal = 8.dp),
            )
            Spacer(Modifier.height(6.dp))
            DrawerItemRow(
                icon = MuseIcons.Plug,
                label = "커넥터 · 학교 연동",
                selected = false,
                onClick = onOpenConnectors,
            )
            DrawerItemRow(
                icon = MuseIcons.AddBox,
                label = "활동 · 브라우저",
                selected = false,
                onClick = onOpenAvatarPanel,
            )

            Spacer(Modifier.height(14.dp))
            HorizontalDivider(color = MuseColors.Hairline)
            Spacer(Modifier.height(12.dp))

            Text(
                text = "단일 세션 유지",
                color = MuseColors.TextSecondary,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.padding(horizontal = 8.dp),
            )
            Text(
                text = "모든 학사·통화·목표 맥락이 한 대화방에 이어집니다.",
                color = MuseColors.TextMuted,
                fontSize = 12.5.sp,
                lineHeight = 18.sp,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            )
        }

        // Bottom Muse utility bar: Settings (dedicated) + Search (dedicated) + Chat
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .musePressable(0.90f, description = "설정 열기", onClick = onOpenSettings)
                    .clip(CircleShape)
                    .background(MuseColors.SurfaceElevated)
                    .border(1.dp, MuseColors.GlassBorder, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(MuseIcons.Settings, contentDescription = "설정", tint = MuseColors.TextPrimary, modifier = Modifier.size(20.dp))
            }
            Row(
                modifier = Modifier
                    .weight(1f)
                    .height(44.dp)
                    .musePressable(0.96f, description = "통합 검색 열기", onClick = onOpenSearch)
                    .clip(RoundedCornerShape(22.dp))
                    .background(MuseColors.SurfaceElevated)
                    .border(1.dp, MuseColors.GlassBorder, RoundedCornerShape(22.dp))
                    .padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(MuseIcons.Search, contentDescription = null, tint = MuseColors.TextSecondary, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("검색", color = MuseColors.TextSecondary, fontSize = 14.sp)
            }
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .musePressable(0.90f, description = "기본 채팅으로 이동") { onSelectTab(NubiTab.CHAT) }
                    .clip(CircleShape)
                    .background(MuseColors.SurfaceElevated)
                    .border(1.dp, MuseColors.GlassBorder, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(MuseIcons.ComposeNote, contentDescription = "대화", tint = MuseColors.TextPrimary, modifier = Modifier.size(21.dp))
            }
        }
    }
}

@Composable
private fun DrawerItemRow(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp)
            .musePressable(0.97f, description = label, onClick = onClick)
            .clip(RoundedCornerShape(14.dp))
            .background(if (selected) MuseColors.SurfaceElevated else Color.Transparent)
            .padding(horizontal = 12.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (selected) MuseColors.TextPrimary else MuseColors.TextSecondary,
            modifier = Modifier.size(22.dp),
        )
        Spacer(Modifier.width(14.dp))
        Text(
            text = label,
            color = if (selected) MuseColors.TextPrimary else MuseColors.Body,
            fontSize = 15.5.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            maxLines = 1,
        )
    }
}
