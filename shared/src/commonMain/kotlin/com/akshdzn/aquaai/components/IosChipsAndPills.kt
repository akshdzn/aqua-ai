package com.akshdzn.aquaai.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.akshdzn.aquaai.data.AiModelInfo

/**
 * Borderless iOS-style pill chip for quick prompts or capability toggles.
 */
@Composable
fun IosPromptChip(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    leadingIcon: (@Composable (tint: Color) -> Unit)? = null,
) {
    val colors = AquaTheme.colors
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.95f else 1f,
        animationSpec = tween(110),
        label = "chipScale",
    )

    val containerColor by animateColorAsState(
        targetValue = if (selected) colors.label else colors.pillFill,
        animationSpec = tween(160),
        label = "chipBg",
    )
    val contentColor by animateColorAsState(
        targetValue = if (selected) colors.background else colors.label,
        animationSpec = tween(160),
        label = "chipFg",
    )

    Row(
        modifier = modifier
            .scale(scale)
            .clip(CircleShape)
            .background(containerColor)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick,
            )
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        if (leadingIcon != null) {
            leadingIcon(contentColor)
        }
        Text(
            text = label,
            color = contentColor,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
        )
    }
}

private fun Modifier.liquidGlassRim(sheenColor: Color): Modifier = drawWithContent {
    drawContent()
    val strokeWidth = 1.dp.toPx()
    val inset = strokeWidth / 2f
    val radius = (size.height - strokeWidth) / 2f
    // 45deg bottom-left to top-right specular rim matching Figma linear-gradient(45deg, ...)
    val rimBrush = Brush.linearGradient(
        colors = listOf(Color.Transparent, sheenColor, Color.Transparent),
        start = Offset(0f, size.height),
        end = Offset(size.width, 0f),
    )
    drawRoundRect(
        brush = rimBrush,
        topLeft = Offset(inset, inset),
        size = size.copy(width = size.width - strokeWidth, height = size.height - strokeWidth),
        cornerRadius = CornerRadius(radius, radius),
        style = Stroke(width = strokeWidth),
    )
}

/**
 * iOS 26 Liquid Glass circular floating button (vertical glass gradient + 45deg specular rim).
 */
@Composable
fun IosGlassIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 42.dp,
    content: @Composable (tint: Color) -> Unit,
) {
    val colors = AquaTheme.colors
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.93f else 1f,
        animationSpec = tween(110),
        label = "glassBtnScale",
    )

    val glassFill = Brush.verticalGradient(listOf(colors.glassTop, colors.glassBottom))

    Box(
        modifier = modifier
            .scale(scale)
            .size(size)
            .shadow(
                elevation = 8.dp,
                shape = CircleShape,
                ambientColor = Color.Black.copy(alpha = 0.08f),
                spotColor = Color.Black.copy(alpha = 0.12f),
            )
            .clip(CircleShape)
            .background(glassFill)
            .liquidGlassRim(colors.glassSheen)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        content(colors.label.copy(alpha = 0.78f))
    }
}

/**
 * iOS 26 Liquid Glass floating model selector pill (e.g., "Qwen 2.5 Coder ⌄").
 */
@Composable
fun IosModelSelectorPill(
    modelName: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = AquaTheme.colors
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.96f else 1f,
        animationSpec = tween(110),
        label = "modelPillScale",
    )

    val glassFill = Brush.verticalGradient(listOf(colors.glassTop, colors.glassBottom))

    Row(
        modifier = modifier
            .scale(scale)
            .height(42.dp)
            .shadow(
                elevation = 8.dp,
                shape = CircleShape,
                ambientColor = Color.Black.copy(alpha = 0.08f),
                spotColor = Color.Black.copy(alpha = 0.12f),
            )
            .clip(CircleShape)
            .background(glassFill)
            .liquidGlassRim(colors.glassSheen)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick,
            )
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(
            text = modelName,
            color = colors.label,
            fontSize = 15.sp,
            fontWeight = FontWeight.Medium,
        )
        Icon(
            imageVector = Icons.Rounded.KeyboardArrowDown,
            contentDescription = "Select model",
            tint = colors.secondaryLabel,
            modifier = Modifier.size(18.dp),
        )
    }
}

/**
 * iOS 26 Liquid Glass pill button with leading icon and label (e.g., "New Chat").
 */
@Composable
fun IosGlassPillButton(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = AquaTheme.colors
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.96f else 1f,
        animationSpec = tween(110),
        label = "glassPillBtnScale",
    )

    val glassFill = Brush.verticalGradient(listOf(colors.glassTop, colors.glassBottom))

    Row(
        modifier = modifier
            .scale(scale)
            .height(44.dp)
            .shadow(
                elevation = 8.dp,
                shape = CircleShape,
                ambientColor = Color.Black.copy(alpha = 0.08f),
                spotColor = Color.Black.copy(alpha = 0.12f),
            )
            .clip(CircleShape)
            .background(glassFill)
            .liquidGlassRim(colors.glassSheen)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick,
            )
            .padding(horizontal = 18.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = colors.label,
            modifier = Modifier.size(18.dp),
        )
        Text(
            text = label,
            color = colors.label,
            fontSize = 15.sp,
            fontWeight = FontWeight.Medium,
        )
    }
}

/**
 * iOS-style dropdown menu anchored and centered horizontally below [IosModelSelectorPill].
 */
@Composable
fun IosModelDropdownMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    installedModels: List<AiModelInfo>,
    selectedModelId: String,
    onSelectModel: (AiModelInfo) -> Unit,
    onDownloadModelsClick: () -> Unit,
) {
    if (!expanded) return
    val colors = AquaTheme.colors
    val menuShape = RoundedCornerShape(20.dp)
    val yOffsetPx = with(LocalDensity.current) { 50.dp.roundToPx() }

    Popup(
        alignment = Alignment.TopCenter,
        offset = IntOffset(0, yOffsetPx),
        onDismissRequest = onDismissRequest,
        properties = PopupProperties(focusable = true),
    ) {
        Column(
            modifier = Modifier
                .width(248.dp)
                .shadow(
                    elevation = 18.dp,
                    shape = menuShape,
                    ambientColor = Color.Black.copy(alpha = 0.14f),
                    spotColor = Color.Black.copy(alpha = 0.20f),
                )
                .clip(menuShape)
                .background(colors.surface)
                .padding(vertical = 6.dp),
        ) {
            if (installedModels.isEmpty()) {
                Text(
                    text = "No models installed",
                    color = colors.tertiaryLabel,
                    fontSize = 13.sp,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                )
            } else {
                installedModels.forEachIndexed { index, model ->
                    val isSelected = model.id == selectedModelId
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                onSelectModel(model)
                                onDismissRequest()
                            }
                            .padding(horizontal = 16.dp, vertical = 11.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = model.name,
                                color = colors.label,
                                fontSize = 14.sp,
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                            )
                            Text(
                                text = model.sizeLabel,
                                color = colors.tertiaryLabel,
                                fontSize = 11.sp,
                            )
                        }
                        if (isSelected) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = "Selected",
                                tint = colors.accent,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                    if (index < installedModels.lastIndex) {
                        AquaDivider(startIndent = 16.dp)
                    }
                }
            }

            AquaDivider()

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        onDismissRequest()
                        onDownloadModelsClick()
                    }
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Download,
                    contentDescription = null,
                    tint = colors.accent,
                    modifier = Modifier.size(18.dp),
                )
                Text(
                    text = "Download Models...",
                    color = colors.accent,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                )
            }
        }
    }
}
