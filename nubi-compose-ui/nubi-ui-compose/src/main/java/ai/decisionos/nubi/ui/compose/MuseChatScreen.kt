package ai.decisionos.nubi.ui.compose

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch

/**
 * Pure Jetpack Compose Muse chat surface:
 * - Chat draft (`TextFieldValue` with cursor/selection) and pending attachments are hoisted
 *   above tab switching so leaving Chat and returning NEVER loses text or cursor position.
 * - Draft clears ONLY when `onSend` returns `true` (queue accepted).
 * - Smart scroll preservation: returning to Chat or reading older replies NEVER forces a jump
 *   to the bottom; new user sends and active streaming while already near bottom follow smoothly.
 */
@Composable
fun MuseChatScreen(
    messages: List<NubiChatMessage>,
    focusedId: String?,
    isGenerating: Boolean,
    dictation: NubiDictationState,
    draft: TextFieldValue,
    onDraftChange: (TextFieldValue) -> Unit,
    pendingAttachments: List<NubiPendingAttachment>,
    onRemoveAttachment: (String) -> Unit,
    attachMenuOpen: Boolean,
    onAttachMenuOpenChange: (Boolean) -> Unit,
    listState: LazyListState,
    lastTrackedMessageId: String?,
    onUpdateTrackedMessageId: (String?) -> Unit,
    inputsEnabled: Boolean,
    onSend: (String, List<NubiPendingAttachment>) -> Boolean,
    onStop: () -> Unit,
    onAttachmentPick: (String) -> Unit,
    onStartDictation: () -> Unit,
    onCancelDictation: () -> Unit,
    onStopDictation: () -> Unit,
    onEndAndSendDictation: () -> Unit,
    onResolveApproval: (String, Boolean) -> Unit,
    onBriefingPrimaryAction: (String) -> Unit = {},
    onBriefingSecondaryAction: (String) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val scope = rememberCoroutineScope()
    val isNearBottom by remember(listState) {
        derivedStateOf {
            val total = listState.layoutInfo.totalItemsCount
            if (total == 0) true
            else {
                val lastVisible = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
                lastVisible >= (total - 2).coerceAtLeast(0)
            }
        }
    }

    val latestMessage = messages.lastOrNull()
    val latestId = latestMessage?.id
    val latestTextLen = latestMessage?.text?.length ?: 0
    val latestBriefingDone = latestMessage?.briefingCard?.primaryCompleted == true

    // Smart auto-scroll: never jump on tab re-entry; only scroll on brand-new message when user sent it or already near bottom
    LaunchedEffect(latestId, latestTextLen, latestBriefingDone, isGenerating) {
        val total = messages.size + if (isGenerating) 1 else 0
        if (total == 0 || focusedId != null) return@LaunchedEffect
        val isNewMessage = latestId != null && latestId != lastTrackedMessageId
        if (isNewMessage) {
            onUpdateTrackedMessageId(latestId)
            val shouldFollow = latestMessage.calendarCard != null || latestMessage.role == NubiMessageRole.USER || isNearBottom || lastTrackedMessageId == null
            if (shouldFollow) {
                listState.animateScrollToItem(total - 1)
            }
        } else if ((isGenerating || latestBriefingDone) && isNearBottom) {
            listState.animateScrollToItem(total - 1)
        }
    }

    // A remembered click handler must read the current IME value, including subsequent keystrokes.
    val currentDraft by rememberUpdatedState(draft)
    val currentFiles by rememberUpdatedState(pendingAttachments)
    val currentSend by rememberUpdatedState(onSend)
    val submitDraft: () -> Unit = submit@{
        val trimmed = currentDraft.text.trim()
        if (trimmed.isEmpty() && currentFiles.isEmpty()) return@submit
        val accepted = currentSend(trimmed, currentFiles)
        if (accepted) {
            onDraftChange(TextFieldValue(""))
            onAttachMenuOpenChange(false)
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MuseColors.Canvas)
            .imePadding(),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Box(Modifier.weight(1f).fillMaxWidth()) {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = 14.dp,
                        end = 14.dp,
                        top = 154.dp,
                        bottom = 14.dp,
                    ),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    if (messages.isEmpty()) {
                        item(key = "empty_state") {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 48.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = "누비에게 학사·일정·통화·연구 업무를 바로 지시해 보세요.",
                                    color = MuseColors.TextSecondary,
                                    fontSize = 14.sp,
                                )
                            }
                        }
                    } else {
                        items(items = messages, key = { it.id }) { msg ->
                            MuseChatBubble(
                                message = msg,
                                focused = msg.id == focusedId,
                                onResolveApproval = onResolveApproval,
                                onBriefingPrimaryAction = onBriefingPrimaryAction,
                                onBriefingSecondaryAction = onBriefingSecondaryAction,
                            )
                        }
                    }
                    if (isGenerating) {
                        item(key = "typing_indicator") {
                            MuseTypingBubble()
                        }
                    }
                }

                // Floating "jump to latest" pill when user scrolled up reading history
                androidx.compose.animation.AnimatedVisibility(
                    visible = !isNearBottom && messages.isNotEmpty() && !attachMenuOpen,
                    enter = fadeIn(tween(150)),
                    exit = fadeOut(tween(120)),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 8.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .musePressable(0.94f, description = "최신 메시지로 이동") {
                                scope.launch {
                                    val total = messages.size + if (isGenerating) 1 else 0
                                    if (total > 0) listState.animateScrollToItem(total - 1)
                                }
                            }
                            .clip(RoundedCornerShape(18.dp))
                            .background(MuseColors.Popover)
                            .border(1.dp, MuseColors.GlassBorder, RoundedCornerShape(18.dp))
                            .padding(horizontal = 14.dp, vertical = 7.dp),
                    ) {
                        Text(
                            text = "↓ 최신 메시지로",
                            color = MuseColors.TextPrimary,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Medium,
                        )
                    }
                }
            }

            if (pendingAttachments.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    pendingAttachments.forEach { att ->
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .background(MuseColors.SurfaceElevated)
                                .border(1.dp, MuseColors.GlassBorder, RoundedCornerShape(14.dp))
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = MuseIcons.AttachFile,
                                contentDescription = null,
                                tint = MuseColors.AccentBlue,
                                modifier = Modifier.size(14.dp),
                            )
                            Spacer(Modifier.width(5.dp))
                            Text(att.label, color = MuseColors.TextPrimary, fontSize = 12.5.sp)
                            Spacer(Modifier.width(6.dp))
                            Box(
                                modifier = Modifier
                                    .size(18.dp)
                                    .musePressable(0.85f, description = "첨부 제거") {
                                        onRemoveAttachment(att.id)
                                    },
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = MuseIcons.Close,
                                    contentDescription = "첨부 제거",
                                    tint = MuseColors.TextSecondary,
                                    modifier = Modifier.size(13.dp),
                                )
                            }
                        }
                    }
                }
            }

            if (dictation.phase == NubiDictationPhase.IDLE && !isGenerating && draft.text.isEmpty() && pendingAttachments.isEmpty() && messages.none { it.briefingCard != null }) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 14.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    listOf("오늘 뭐 있어?", "오늘 학식 알려 줘", "최근 통화 요약해 줘").forEach { promptText ->
                        Box(
                            modifier = Modifier
                                .musePressable(0.95f, description = promptText) {
                                    if (inputsEnabled) currentSend(promptText, emptyList())
                                }
                                .clip(RoundedCornerShape(18.dp))
                                .background(MuseColors.Surface)
                                .border(1.dp, MuseColors.GlassBorder, RoundedCornerShape(18.dp))
                                .padding(horizontal = 13.dp, vertical = 7.dp),
                        ) {
                            Text(
                                text = promptText,
                                color = MuseColors.TextPrimary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                            )
                        }
                    }
                }
            }

            if (dictation.phase != NubiDictationPhase.IDLE) {
                MuseInlineDictationComposer(
                    existingDraft = draft.text,
                    dictation = dictation,
                    onCancel = onCancelDictation,
                    onStop = onStopDictation,
                    onEndAndSend = onEndAndSendDictation,
                )
            } else {
                MuseFloatingComposer(
                    draft = draft,
                    onDraftChange = onDraftChange,
                    isGenerating = isGenerating,
                    hasAttachments = pendingAttachments.isNotEmpty(),
                    inputsEnabled = inputsEnabled,
                    onToggleAttach = { onAttachMenuOpenChange(!attachMenuOpen) },
                    onSend = submitDraft,
                    onStop = onStop,
                    onMicClick = onStartDictation,
                )
            }
        }

        if (attachMenuOpen) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                    ) { onAttachMenuOpenChange(false) },
            )
        }

        AnimatedVisibility(
            visible = attachMenuOpen,
            enter = fadeIn(tween(150)) + scaleIn(
                initialScale = 0.88f,
                transformOrigin = TransformOrigin(0.15f, 1f),
                animationSpec = tween(180),
            ),
            exit = fadeOut(tween(120)) + scaleOut(
                targetScale = 0.90f,
                transformOrigin = TransformOrigin(0.15f, 1f),
                animationSpec = tween(120),
            ),
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = 14.dp, bottom = 74.dp),
        ) {
            MuseAttachmentPopover(
                onSelect = { kind ->
                    onAttachMenuOpenChange(false)
                    onAttachmentPick(kind)
                },
            )
        }
    }
}

@Composable
private fun MuseChatBubble(
    message: NubiChatMessage,
    focused: Boolean,
    onResolveApproval: (String, Boolean) -> Unit,
    onBriefingPrimaryAction: (String) -> Unit,
    onBriefingSecondaryAction: (String) -> Unit,
) {
    message.calendarCard?.let {
        MuseCalendarCard(it,onResolveApproval)
        return
    }
    if (message.briefingCard != null && message.role == NubiMessageRole.ASSISTANT) {
        MuseMorningBriefingBubble(
            card = message.briefingCard,
            focused = focused,
            onPrimaryAction = onBriefingPrimaryAction,
            onSecondaryAction = onBriefingSecondaryAction,
        )
        return
    }
    val isUser = message.role == NubiMessageRole.USER
    val isShortReply = message.text.length <= 28 && !message.text.contains('\n') &&
        message.badge == null && message.approvalAction == null && message.attachments.isEmpty()

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start,
    ) {
        val bubbleShape = if (isShortReply) RoundedCornerShape(22.dp) else RoundedCornerShape(20.dp)
        Column(
            modifier = Modifier
                .widthIn(max = 316.dp)
                .clip(bubbleShape)
                .background(if (isUser) MuseColors.UserBubbleBlue else MuseColors.AssistantBubble)
                .then(
                    if (focused) Modifier.border(2.dp, MuseColors.AccentBlue, bubbleShape)
                    else if (!isUser) Modifier.border(0.75.dp, MuseColors.Hairline, bubbleShape)
                    else Modifier
                )
                .padding(
                    horizontal = if (isShortReply) 16.dp else 15.dp,
                    vertical = if (isShortReply) 11.dp else 13.dp,
                ),
        ) {
            if (!message.badge.isNullOrBlank()) {
                Text(
                    text = message.badge,
                    color = if (isUser) Color(0xCCFFFFFF) else MuseColors.Link,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(bottom = 5.dp),
                )
            }
            if (message.attachments.isNotEmpty()) {
                Row(
                    modifier = Modifier.padding(bottom = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    message.attachments.forEach { att ->
                        Text(
                            text = "📎 $att",
                            color = if (isUser) Color(0xE6FFFFFF) else MuseColors.TextSecondary,
                            fontSize = 12.sp,
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (isUser) Color(0x33000000) else MuseColors.Chip)
                                .padding(horizontal = 8.dp, vertical = 3.dp),
                        )
                    }
                }
            }
            if (isUser) {
                Text(message.text, color = Color.White, fontSize = 15.5.sp, lineHeight = 22.5.sp)
            } else {
                MuseAssistantText(message.text)
                SafetyActions(null, message.text)
            }
            if (message.approvalAction != null) {
                val action = message.approvalAction
                Spacer(Modifier.height(10.dp))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(MuseColors.SurfaceElevated)
                        .border(1.dp, MuseColors.GlassBorder, RoundedCornerShape(14.dp))
                        .padding(11.dp),
                ) {
                    Text(
                        text = action.summary,
                        color = MuseColors.TextSecondary,
                        fontSize = 12.5.sp,
                        lineHeight = 18.sp,
                    )
                    Spacer(Modifier.height(8.dp))
                    if (action.resolved != null) {
                        Text(
                            text = action.resolved,
                            color = if (action.resolved.contains("승인")) MuseColors.AccentGreen else MuseColors.TextSecondary,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                    } else {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .musePressable(0.95f, description = action.approveLabel) {
                                        onResolveApproval(action.approvalId, true)
                                    }
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(MuseColors.AccentBlue)
                                    .padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(action.approveLabel, color = Color.White, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                            }
                            Box(
                                modifier = Modifier
                                    .musePressable(0.95f, description = action.rejectLabel) {
                                        onResolveApproval(action.approvalId, false)
                                    }
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(MuseColors.Chip)
                                    .padding(horizontal = 14.dp, vertical = 8.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(action.rejectLabel, color = MuseColors.TextPrimary, fontSize = 12.5.sp, fontWeight = FontWeight.Medium)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MuseMorningBriefingBubble(
    card: NubiMorningBriefingCard,
    focused: Boolean,
    onPrimaryAction: (String) -> Unit,
    onSecondaryAction: (String) -> Unit,
) {
    val shape = RoundedCornerShape(22.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 360.dp)
            .clip(shape)
            .background(MuseColors.AssistantBubble)
            .border(
                width = if (focused) 2.dp else 1.dp,
                color = if (focused) MuseColors.AccentBlue else MuseColors.GlassBorder,
                shape = shape,
            )
            .padding(16.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = card.title,
                color = MuseColors.TextPrimary,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
            )
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(MuseColors.SurfaceElevated)
                    .padding(horizontal = 9.dp, vertical = 4.dp),
            ) {
                Text(
                    text = card.dateLabel,
                    color = MuseColors.TextSecondary,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }

        if (card.sourceChecks.isNotEmpty()) {
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                card.sourceChecks.forEach { label ->
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(MuseColors.ReadySurface)
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                    ) {
                        Text(
                            text = "✓ $label",
                            color = MuseColors.AccentGreen,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(12.dp))
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(MuseColors.Inset)
                .border(0.75.dp, MuseColors.Hairline, RoundedCornerShape(16.dp))
                .padding(horizontal = 12.dp, vertical = 6.dp),
        ) {
            card.lines.forEachIndexed { index, line ->
                if (index > 0) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(0.75.dp)
                            .background(MuseColors.Hairline),
                    )
                }
                val (chipBg, chipFg) = when (line.tone) {
                    NubiBriefingTone.DANGER -> MuseColors.DangerSurface to MuseColors.AccentDanger
                    NubiBriefingTone.READY -> MuseColors.ReadySurface to MuseColors.AccentGreen
                    NubiBriefingTone.INFO -> MuseColors.InfoSurface to MuseColors.AccentBlue
                    NubiBriefingTone.NEUTRAL -> MuseColors.SurfaceElevated to MuseColors.TextSecondary
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 9.dp),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .width(44.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(chipBg)
                            .padding(vertical = 3.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = line.category,
                            color = chipFg,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = line.headline,
                            color = MuseColors.TextPrimary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            lineHeight = 20.sp,
                        )
                        if (line.detail.isNotBlank()) {
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = line.detail,
                                color = MuseColors.TextSecondary,
                                fontSize = 12.sp,
                                lineHeight = 17.sp,
                            )
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                modifier = Modifier
                    .weight(1.25f)
                    .musePressable(0.95f, description = if (card.primaryCompleted) card.primaryDoneLabel else card.primaryActionLabel) {
                        onPrimaryAction(card.id)
                    }
                    .clip(RoundedCornerShape(14.dp))
                    .background(if (card.primaryCompleted) MuseColors.AccentGreen else MuseColors.AccentBlue)
                    .padding(vertical = 11.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = if (card.primaryCompleted) "✓ ${card.primaryDoneLabel}" else card.primaryActionLabel,
                    color = Color.White,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
            Box(
                modifier = Modifier
                    .weight(0.85f)
                    .musePressable(0.95f, description = card.secondaryActionLabel) {
                        onSecondaryAction(card.id)
                    }
                    .clip(RoundedCornerShape(14.dp))
                    .background(MuseColors.SurfaceElevated)
                    .border(1.dp, MuseColors.GlassBorder, RoundedCornerShape(14.dp))
                    .padding(vertical = 11.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = card.secondaryActionLabel,
                    color = MuseColors.TextPrimary,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }

        AnimatedVisibility(
            visible = card.primaryCompleted && !card.confirmationNote.isNullOrBlank(),
            enter = fadeIn(tween(180)),
            exit = fadeOut(tween(120)),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp)
                    .clip(RoundedCornerShape(13.dp))
                    .background(MuseColors.ReadySurface)
                    .padding(horizontal = 12.dp, vertical = 9.dp),
            ) {
                Text(
                    text = card.confirmationNote.orEmpty(),
                    color = MuseColors.AccentGreen,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    lineHeight = 18.sp,
                )
            }
        }
    }
}

@Composable
private fun MuseTypingBubble() {
    val transition = rememberInfiniteTransition(label = "muse_typing")
    val a1 by transition.animateFloat(
        initialValue = 0.30f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(tween(520, easing = LinearEasing), RepeatMode.Reverse),
        label = "dot1",
    )
    val a2 by transition.animateFloat(
        initialValue = 0.30f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(tween(520, delayMillis = 140, easing = LinearEasing), RepeatMode.Reverse),
        label = "dot2",
    )
    val a3 by transition.animateFloat(
        initialValue = 0.30f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(tween(520, delayMillis = 280, easing = LinearEasing), RepeatMode.Reverse),
        label = "dot3",
    )

    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(20.dp))
            .background(MuseColors.AssistantBubble)
            .border(0.75.dp, MuseColors.Hairline, RoundedCornerShape(20.dp))
            .padding(horizontal = 16.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        listOf(a1, a2, a3).forEach { alpha ->
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .alpha(alpha)
                    .clip(CircleShape)
                    .background(MuseColors.TextSecondary),
            )
        }
    }
}

@Composable
private fun MuseFloatingComposer(
    draft: TextFieldValue,
    onDraftChange: (TextFieldValue) -> Unit,
    isGenerating: Boolean,
    hasAttachments: Boolean,
    inputsEnabled: Boolean,
    onToggleAttach: () -> Unit,
    onSend: () -> Unit,
    onStop: () -> Unit,
    onMicClick: () -> Unit,
) {
    val hasText = draft.text.isNotBlank() || hasAttachments
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 8.dp)
            .clip(RoundedCornerShape(28.dp))
            .background(MuseColors.Input)
            .border(1.dp, MuseColors.GlassBorder, RoundedCornerShape(28.dp))
            .padding(start = 6.dp, end = 6.dp, top = 5.dp, bottom = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .musePressable(0.88f, description = "첨부 메뉴", onClick = onToggleAttach),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = MuseIcons.Add,
                contentDescription = "첨부",
                tint = MuseColors.TextPrimary,
                modifier = Modifier.size(22.dp),
            )
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 4.dp, vertical = 8.dp),
            contentAlignment = Alignment.CenterStart,
        ) {
            if (draft.text.isEmpty()) {
                Text(
                    text = "메시지",
                    color = MuseColors.TextSecondary,
                    fontSize = 16.sp,
                )
            }
            BasicTextField(
                value = draft,
                onValueChange = onDraftChange,
                enabled = inputsEnabled,
                modifier = Modifier
                    .fillMaxWidth()
                    .focusProperties { canFocus = inputsEnabled },
                textStyle = TextStyle(
                    color = MuseColors.TextPrimary,
                    fontSize = 16.sp,
                    lineHeight = 22.sp,
                ),
                cursorBrush = SolidColor(MuseColors.AccentBlue),
                maxLines = 5,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(onSend = { if (!isGenerating) onSend() }),
            )
        }

        if (isGenerating) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .musePressable(0.88f, description = "음성 입력", onClick = onMicClick),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = MuseIcons.Mic,
                    contentDescription = "음성 입력",
                    tint = MuseColors.TextSecondary,
                    modifier = Modifier.size(20.dp),
                )
            }
            Spacer(Modifier.width(4.dp))
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .musePressable(0.88f, description = "생성 중지", onClick = onStop)
                    .clip(CircleShape)
                    .background(MuseColors.AccentBlue),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = MuseIcons.Stop,
                    contentDescription = "중지",
                    tint = Color.White,
                    modifier = Modifier.size(18.dp),
                )
            }
        } else if (hasText) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .musePressable(0.88f, description = "메시지 전송", onClick = onSend)
                    .clip(CircleShape)
                    .background(MuseColors.AccentBlue),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = MuseIcons.ArrowUp,
                    contentDescription = "전송",
                    tint = Color.White,
                    modifier = Modifier.size(20.dp),
                )
            }
        } else {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .musePressable(0.88f, description = "음성 입력", onClick = onMicClick),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = MuseIcons.Mic,
                    contentDescription = "음성 입력",
                    tint = MuseColors.TextPrimary,
                    modifier = Modifier.size(21.dp),
                )
            }
        }
    }
}

@Composable
private fun MuseInlineDictationComposer(
    existingDraft: String,
    dictation: NubiDictationState,
    onCancel: () -> Unit,
    onStop: () -> Unit,
    onEndAndSend: () -> Unit,
) {
    val finishing = dictation.phase == NubiDictationPhase.FINISHING
    val minutes = dictation.elapsedSeconds / 60
    val seconds = dictation.elapsedSeconds % 60
    val timerText = String.format("%d:%02d", minutes, seconds)

    val combinedDisplay = remember(existingDraft, dictation.streamingText) {
        val base = existingDraft.trimEnd()
        val live = dictation.streamingText.trimStart()
        when {
            base.isEmpty() -> live
            live.isEmpty() -> base
            else -> "$base $live"
        }
    }

    // Matches Muse TapDictationComposerKt + DictationStreamingTextKt + HatchVoiceComposerKt:
    // Expanded composer pill with streaming words on top (max 4 lines) and [× | 0:03 | waveform | ■ | ↑] on bottom.
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 8.dp)
            .clip(RoundedCornerShape(28.dp))
            .background(MuseColors.Input)
            .border(1.dp, Color(0x400A84FF), RoundedCornerShape(28.dp))
            .padding(start = 6.dp, end = 6.dp, top = if (combinedDisplay.isNotEmpty()) 12.dp else 5.dp, bottom = 5.dp),
    ) {
        if (combinedDisplay.isNotEmpty()) {
            val splitAt = (combinedDisplay.lastIndexOf(' ').takeIf { it > 0 } ?: 0)
            val styled = buildAnnotatedString {
                if (splitAt > 0) {
                    withStyle(SpanStyle(color = MuseColors.TextPrimary)) {
                        append(combinedDisplay.substring(0, splitAt))
                    }
                    withStyle(SpanStyle(color = MuseColors.Link)) {
                        append(combinedDisplay.substring(splitAt))
                    }
                } else {
                    withStyle(SpanStyle(color = MuseColors.Link)) {
                        append(combinedDisplay)
                    }
                }
            }
            Text(
                text = styled,
                fontSize = 16.sp,
                lineHeight = 22.sp,
                maxLines = 4,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 2.dp),
            )
            Spacer(Modifier.height(6.dp))
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Leading: Cancel (×) — Muse DictationCancelButton
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .musePressable(0.88f, description = "음성 입력 취소", onClick = onCancel),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = MuseIcons.Close,
                    contentDescription = "취소",
                    tint = MuseColors.TextPrimary,
                    modifier = Modifier.size(20.dp),
                )
            }

            // Tabular-numeral timer — Muse HatchVoiceComposerKt.DictationTimer
            Text(
                text = timerText,
                color = MuseColors.TextSecondary,
                style = TextStyle(
                    fontSize = 14.sp,
                    fontFeatureSettings = "tnum",
                    fontWeight = FontWeight.Medium,
                ),
                modifier = Modifier
                    .widthIn(min = 40.dp)
                    .padding(start = 4.dp, end = 6.dp),
            )

            // 32dp live scrolling bar waveform — Muse HatchVoiceComposerKt.DictationWaveform
            val bars = if (dictation.waveformBars.isEmpty()) {
                listOf(0.2f, 0.35f, 0.5f, 0.3f, 0.7f, 0.45f, 0.25f, 0.6f, 0.4f, 0.2f, 0.55f, 0.8f, 0.35f, 0.25f, 0.5f, 0.3f)
            } else {
                dictation.waveformBars
            }
            val waveColor = MuseColors.TextPrimary.copy(alpha = if (finishing) 0.35f else 0.88f)
            Canvas(
                modifier = Modifier
                    .weight(1f)
                    .height(32.dp)
                    .padding(horizontal = 4.dp),
            ) {
                val count = bars.size.coerceAtLeast(1)
                val barWidth = 2.6.dp.toPx()
                val gap = ((size.width - count * barWidth) / (count - 1).coerceAtLeast(1)).coerceIn(2.dp.toPx(), 6.dp.toPx())
                val totalW = count * barWidth + (count - 1) * gap
                val startX = ((size.width - totalW) / 2f).coerceAtLeast(0f)
                val minH = 4.dp.toPx()
                val maxH = size.height * 0.82f
                bars.forEachIndexed { idx, amp ->
                    val h = (minH + (maxH - minH) * amp.coerceIn(0.05f, 1f))
                    val x = startX + idx * (barWidth + gap)
                    val y = (size.height - h) / 2f
                    drawRoundRect(
                        color = waveColor,
                        topLeft = Offset(x, y),
                        size = Size(barWidth, h),
                        cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f),
                    )
                }
            }

            Spacer(Modifier.width(6.dp))

            // Trailing 1: Stop dictation & keep editable text — Muse DictationStopButton
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .alpha(if (finishing) 0.35f else 1f)
                    .musePressable(0.88f, description = "받아쓰기 완료") {
                        if (!finishing) onStop()
                    }
                    .clip(CircleShape)
                    .background(MuseColors.Chip),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = MuseIcons.Stop,
                    contentDescription = "완료",
                    tint = MuseColors.TextPrimary,
                    modifier = Modifier.size(16.dp),
                )
            }

            Spacer(Modifier.width(6.dp))

            // Trailing 2: End & send immediately — Muse endAndSend()
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .musePressable(0.88f, description = "음성 입력 바로 전송") { if (!finishing) onEndAndSend() }
                    .clip(CircleShape)
                    .background(MuseColors.AccentBlue),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = MuseIcons.ArrowUp,
                    contentDescription = "전송",
                    tint = Color.White,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}

@Composable
private fun MuseAttachmentPopover(onSelect: (String) -> Unit) {
    Column(
        modifier = Modifier
            .width(184.dp)
            .clip(RoundedCornerShape(22.dp))
            .background(MuseColors.Popover)
            .border(1.dp, MuseColors.GlassBorder, RoundedCornerShape(22.dp))
            .padding(vertical = 8.dp),
    ) {
        AttachmentRow(MuseIcons.Camera, "카메라") { onSelect("카메라") }
        AttachmentRow(MuseIcons.Image, "사진") { onSelect("사진") }
        AttachmentRow(MuseIcons.PlayCircle, "동영상") { onSelect("동영상") }
        AttachmentRow(MuseIcons.AttachFile, "파일") { onSelect("파일") }
    }
}

@Composable
private fun AttachmentRow(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .musePressable(0.96f, description = label, onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = MuseColors.TextPrimary, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(14.dp))
        Text(label, color = MuseColors.TextPrimary, fontSize = 15.5.sp, fontWeight = FontWeight.Medium)
    }
}
