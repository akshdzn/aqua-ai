package com.akshdzn.aquaai.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Borderless iOS 26 style floating pill composer bar with optional subtle metadata caption above.
 */
@Composable
fun IosChatInputBar(
    value: String,
    onValueChange: (String) -> Unit,
    onSend: () -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "Ask a question...",
    captionLeft: String? = null,
    captionRight: String? = null,
    isGenerating: Boolean = false,
    onStopGenerating: () -> Unit = {},
    onAttachClick: () -> Unit = {},
    onMicClick: () -> Unit = {},
) {
    val colors = AquaTheme.colors
    val hasText = value.isNotBlank()

    val actionBg by animateColorAsState(
        targetValue = when {
            isGenerating -> colors.label
            hasText -> colors.label
            else -> Color.Transparent
        },
        animationSpec = tween(160),
        label = "inputActionBg",
    )

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        if (captionLeft != null || captionRight != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = captionLeft.orEmpty(),
                    color = colors.tertiaryLabel,
                    fontSize = 12.sp,
                )
                Text(
                    text = captionRight.orEmpty(),
                    color = colors.tertiaryLabel,
                    fontSize = 12.sp,
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(28.dp))
                .background(colors.pillFill)
                .padding(horizontal = 8.dp, vertical = 7.dp),
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            // Leading '+' attachment button
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onAttachClick,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = "Attach",
                    tint = colors.secondaryLabel,
                    modifier = Modifier.size(20.dp),
                )
            }

            // Expanding text input
            Box(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 34.dp, max = 112.dp)
                    .padding(vertical = 6.dp),
                contentAlignment = Alignment.CenterStart,
            ) {
                if (value.isEmpty()) {
                    Text(
                        text = placeholder,
                        color = colors.secondaryLabel,
                        fontSize = 15.sp,
                    )
                }
                BasicTextField(
                    value = value,
                    onValueChange = onValueChange,
                    modifier = Modifier.fillMaxWidth(),
                    textStyle = TextStyle(
                        color = colors.label,
                        fontSize = 15.sp,
                        lineHeight = 20.sp,
                        fontFamily = AquaTheme.fontFamily,
                    ),
                    cursorBrush = SolidColor(colors.accent),
                    maxLines = 4,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Sentences,
                        imeAction = ImeAction.Send,
                    ),
                    keyboardActions = KeyboardActions(
                        onSend = {
                            if (hasText && !isGenerating) onSend()
                        },
                    ),
                )
            }

            // Trailing Mic / Send / Stop button
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(actionBg)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                    ) {
                        when {
                            isGenerating -> onStopGenerating()
                            hasText -> onSend()
                            else -> onMicClick()
                        }
                    },
                contentAlignment = Alignment.Center,
            ) {
                val state = when {
                    isGenerating -> InputActionState.Stop
                    hasText -> InputActionState.Send
                    else -> InputActionState.Mic
                }
                AnimatedContent(
                    targetState = state,
                    transitionSpec = {
                        (fadeIn(tween(140)) + scaleIn(initialScale = 0.8f, animationSpec = tween(140)))
                            .togetherWith(fadeOut(tween(100)) + scaleOut(targetScale = 0.8f, animationSpec = tween(100)))
                    },
                    label = "inputActionIcon",
                ) { target ->
                    when (target) {
                        InputActionState.Stop -> Icon(
                            imageVector = Icons.Rounded.Stop,
                            contentDescription = "Stop",
                            tint = colors.background,
                            modifier = Modifier.size(18.dp),
                        )
                        InputActionState.Send -> Icon(
                            imageVector = Icons.Rounded.ArrowUpward,
                            contentDescription = "Send",
                            tint = colors.background,
                            modifier = Modifier.size(18.dp),
                        )
                        InputActionState.Mic -> Icon(
                            imageVector = Icons.Rounded.Mic,
                            contentDescription = "Voice input",
                            tint = colors.secondaryLabel,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }
        }
    }
}

private enum class InputActionState {
    Mic,
    Send,
    Stop,
}
