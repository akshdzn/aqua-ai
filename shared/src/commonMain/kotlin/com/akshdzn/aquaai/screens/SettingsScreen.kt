package com.akshdzn.aquaai.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBackIosNew
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.akshdzn.aquaai.components.AquaDivider
import com.akshdzn.aquaai.components.AquaGroupedSection
import com.akshdzn.aquaai.components.AquaTheme
import com.akshdzn.aquaai.components.IosGlassIconButton
import com.akshdzn.aquaai.components.IosSegmentedControl
import com.akshdzn.aquaai.components.IosToggleRow

@Composable
fun SettingsScreen(
    darkTheme: Boolean,
    onDarkThemeChange: (Boolean) -> Unit,
    webSearchEnabled: Boolean,
    onWebSearchChange: (Boolean) -> Unit,
    reasoningIndex: Int,
    onReasoningChange: (Int) -> Unit,
    installedModelCount: Int,
    onOpenModelManager: () -> Unit,
    onBack: () -> Unit,
) {
    val colors = AquaTheme.colors

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .systemBarsPadding(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp),
            verticalArrangement = Arrangement.spacedBy(22.dp),
        ) {
            Spacer(modifier = Modifier.height(68.dp))

            AquaGroupedSection(header = "Appearance") {
                IosToggleRow(
                    title = "Dark Mode",
                    subtitle = "Switch between iOS 26 light and dark tokens",
                    checked = darkTheme,
                    onCheckedChange = onDarkThemeChange,
                )
            }

            AquaGroupedSection(header = "Assistant") {
                IosToggleRow(
                    title = "Web Search",
                    subtitle = "Allow live grounding when available",
                    checked = webSearchEnabled,
                    onCheckedChange = onWebSearchChange,
                )
                AquaDivider(startIndent = 16.dp)
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = "Reasoning Effort",
                        color = colors.label,
                        fontSize = 15.sp,
                    )
                    IosSegmentedControl(
                        options = listOf("Fast", "Balanced", "Deep"),
                        selectedIndex = reasoningIndex,
                        onSelect = onReasoningChange,
                    )
                }
            }

            AquaGroupedSection(header = "Models & Storage") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onOpenModelManager)
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "Manage Local Models",
                            color = colors.label,
                            fontSize = 16.sp,
                        )
                        Text(
                            text = "$installedModelCount installed locally",
                            color = colors.secondaryLabel,
                            fontSize = 12.sp,
                        )
                    }
                    Icon(
                        imageVector = Icons.Rounded.ChevronRight,
                        contentDescription = null,
                        tint = colors.tertiaryLabel,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }

            Spacer(modifier = Modifier.height(32.dp))
        }

        // Top fade + floating Liquid Glass Back button & title
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .background(
                    Brush.verticalGradient(
                        0.0f to colors.background,
                        0.68f to colors.background.copy(alpha = 0.94f),
                        1.0f to Color.Transparent,
                    )
                )
                .padding(horizontal = 18.dp, vertical = 12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                IosGlassIconButton(onClick = onBack) { tint ->
                    Icon(
                        imageVector = Icons.Rounded.ArrowBackIosNew,
                        contentDescription = "Back",
                        tint = tint,
                        modifier = Modifier.size(18.dp),
                    )
                }
                Text(
                    text = "Settings",
                    color = colors.label,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
    }
}
