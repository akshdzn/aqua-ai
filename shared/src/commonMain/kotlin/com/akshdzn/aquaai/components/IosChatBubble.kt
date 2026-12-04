package com.akshdzn.aquaai.components

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Clean borderless user prompt bubble matching the AquaAI Figma layout (22dp radius, soft neutral fill).
 */
@Composable
fun IosUserBubble(
    text: String,
    modifier: Modifier = Modifier,
) {
    val colors = AquaTheme.colors

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.End,
    ) {
        Box(
            modifier = Modifier
                .widthIn(max = 290.dp)
                .clip(RoundedCornerShape(22.dp))
                .background(colors.userBubble)
                .padding(horizontal = 16.dp, vertical = 12.dp),
        ) {
            Text(
                text = text,
                color = colors.userBubbleText,
                fontSize = 15.sp,
                lineHeight = 20.sp,
            )
        }
    }
}

/**
 * Cardless, borderless AI response rendered directly on the canvas with optional streaming dots & actions.
 */
@Composable
fun IosAssistantBubble(
    text: String,
    modifier: Modifier = Modifier,
    isStreaming: Boolean = false,
    copied: Boolean = false,
    onCopyClick: (() -> Unit)? = null,
    onRegenerateClick: (() -> Unit)? = null,
) {
    val colors = AquaTheme.colors

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.Start,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (isStreaming && text.isBlank()) {
            IosTypingIndicator(dotColor = colors.secondaryLabel)
        } else {
            Text(
                text = text,
                color = colors.label,
                fontSize = 15.sp,
                lineHeight = 22.sp,
            )
            if (isStreaming) {
                IosTypingIndicator(dotColor = colors.secondaryLabel)
            }
        }

        if (!isStreaming && (onCopyClick != null || onRegenerateClick != null)) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (onCopyClick != null) {
                    Row(
                        modifier = Modifier
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = onCopyClick,
                            )
                            .padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        if (copied) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = "Copied",
                                tint = colors.systemGreen,
                                modifier = Modifier.size(14.dp),
                            )
                            Text(
                                text = "Copied",
                                color = colors.systemGreen,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.ContentCopy,
                                contentDescription = "Copy",
                                tint = colors.tertiaryLabel,
                                modifier = Modifier.size(14.dp),
                            )
                            Text(
                                text = "Copy",
                                color = colors.tertiaryLabel,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                            )
                        }
                    }
                }
                if (onRegenerateClick != null) {
                    Row(
                        modifier = Modifier
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = onRegenerateClick,
                            )
                            .padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = "Retry",
                            tint = colors.tertiaryLabel,
                            modifier = Modifier.size(14.dp),
                        )
                        Text(
                            text = "Retry",
                            color = colors.tertiaryLabel,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                        )
                    }
                }
            }
        }
    }
}

/**
 * Three-dot pulsing typing/streaming indicator.
 */
@Composable
fun IosTypingIndicator(
    dotColor: Color = AquaTheme.colors.secondaryLabel,
    modifier: Modifier = Modifier,
) {
    val transition = rememberInfiniteTransition(label = "iosTyping")
    Row(
        modifier = modifier.padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        repeat(3) { index ->
            val alpha by transition.animateFloat(
                initialValue = 0.22f,
                targetValue = 1f,
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = 550, delayMillis = index * 160),
                    repeatMode = RepeatMode.Reverse,
                ),
                label = "typingDot$index",
            )
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .alpha(alpha)
                    .clip(CircleShape)
                    .background(dotColor),
            )
        }
    }
}
