package com.nexos.app.design.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material.icons.Icons
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nexos.app.design.NexosColors
import com.nexos.app.design.NexosMotion
import com.nexos.app.design.NexosTypography
import androidx.compose.foundation.background

/**
 * ElectricButton — primary Nexos action button with a luminous electric-blue gradient.
 * Provides instant press feedback via transform scale (compositor-friendly).
 */
@Composable
fun ElectricButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    text: String,
    icon: androidx.compose.runtime.Composable = {},
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
) {
    var pressed by remember { mutableStateOf(false) }

    Box(
        modifier = modifier
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = {
                    if (enabled) onClick()
                },
            )
            .fillMaxWidth()
            .height(52.dp)
            .background(
                brush = if (enabled) {
                    Brush.verticalGradient(
                        colors = listOf(
                            NexosColors.Primary,
                            NexosColors.Secondary,
                        ),
                    )
                } else {
                    Brush.verticalGradient(
                        colors = listOf(
                            NexosColors.Primary.copy(alpha = 0.3f),
                            NexosColors.Secondary.copy(alpha = 0.3f),
                        ),
                    )
                },
                shape = androidx.compose.foundation.shape.RoundedCornerShape(14.dp),
            )
            .graphicsLayer {
                scaleX = if (pressed && enabled) 0.96f else 1f
                scaleY = if (pressed && enabled) 0.96f else 1f
                translationY = if (pressed && enabled) 1f else 0f
            }
            .pointerInput(Unit) {
                detectTapGestures(
                    onPress = { isPressed ->
                        if (enabled) pressed = isPressed
                    },
                    onTap = {}
                )
            },
        contentAlignment = Alignment.Center,
    ) {
        androidx.compose.foundation.layout.Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = androidx.compose.foundation.layout.Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            icon()
            Text(
                text = text,
                style = NexosTypography.LabelLarge.copy(
                    color = if (enabled) Color(0xFF001E2A) else Color(0xFF001E2A).copy(alpha = 0.5f),
                ),
            )
        }
    }
}

/**
 * OutlineButton — thin electric-blue outline button for secondary actions.
 */
@Composable
fun OutlineButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    text: String,
) {
    var pressed by remember { mutableStateOf(false) }

    Box(
        modifier = modifier
            .clickable(
                indication = null,
                onClick = {
                    if (enabled) onClick()
                },
            )
            .fillMaxWidth()
            .height(52.dp)
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.Transparent,
                        Color.Transparent,
                    ),
                ),
                shape = androidx.compose.foundation.shape.RoundedCornerShape(14.dp),
                border = androidx.compose.foundation.BorderStroke(
                    width = 1.5.dp,
                    brush = if (enabled) {
                        Brush.verticalGradient(
                            colors = listOf(
                                NexosColors.Primary.copy(alpha = 0.6f),
                                NexosColors.Secondary.copy(alpha = 0.4f),
                            ),
                        )
                    } else {
                        Brush.verticalGradient(
                            colors = listOf(
                                NexosColors.Primary.copy(alpha = 0.2f),
                                NexosColors.Secondary.copy(alpha = 0.2f),
                            ),
                        )
                    },
                    shape = androidx.compose.foundation.shape.RoundedCornerShape(14.dp),
                ),
            )
            .graphicsLayer {
                scaleX = if (pressed && enabled) 0.96f else 1f
                scaleY = if (pressed && enabled) 0.96f else 1f
            }
            .pointerInput(Unit) {
                detectTapGestures(
                    onPress = { isPressed ->
                        if (enabled) pressed = isPressed
                    },
                    onTap = {}
                )
            },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            style = NexosTypography.LabelLarge.copy(
                color = if (enabled) NexosColors.Primary else NexosColors.Primary.copy(alpha = 0.4f),
            ),
        )
    }
}
