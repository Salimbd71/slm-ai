package com.slm.slmai.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.slm.slmai.R
import com.slm.slmai.domain.model.AssistantGender
import com.slm.slmai.domain.model.VoiceState
import com.slm.slmai.ui.theme.LocalSlmColors

@Composable
fun AssistantAvatarBadge(
    gender: AssistantGender,
    voiceState: VoiceState,
    onToggleGender: () -> Unit,
    modifier: Modifier = Modifier,
    avatarSize: Dp = 56.dp,
    showSwitcherChip: Boolean = true,
) {
    val slmColors = LocalSlmColors.current
    val isActive = voiceState == VoiceState.LISTENING || voiceState == VoiceState.SPEAKING

    val infiniteTransition = rememberInfiniteTransition(label = "avatar_ring")
    val ringRotation by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (isActive) 2400 else 7000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "ring_rotation",
    )
    val pulseScale by animateFloatAsState(
        targetValue = if (isActive) 1.07f else 1.0f,
        animationSpec = spring(dampingRatio = 0.55f),
        label = "avatar_scale",
    )
    val ringColor by animateColorAsState(
        targetValue = when (gender) {
            AssistantGender.FEMALE -> slmColors.neonPrimary
            AssistantGender.MALE -> slmColors.neonAccent
        },
        label = "avatar_ring_color",
    )

    val drawableRes = when (gender) {
        AssistantGender.FEMALE -> R.drawable.img_avatar_female
        AssistantGender.MALE -> R.drawable.img_avatar_male
    }

    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier
                .size(avatarSize + 10.dp)
                .scale(pulseScale)
                .drawBehind {
                    rotate(ringRotation) {
                        drawCircle(
                            brush = Brush.sweepGradient(
                                colors = listOf(
                                    ringColor,
                                    slmColors.neonSecondary,
                                    Color.Transparent,
                                    ringColor,
                                ),
                            ),
                            style = Stroke(width = if (isActive) 3.5.dp.toPx() else 2.dp.toPx()),
                        )
                    }
                }
                .padding(5.dp),
            contentAlignment = Alignment.Center,
        ) {
            Image(
                painter = painterResource(id = drawableRes),
                contentDescription = "${gender.label} assistant avatar",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(avatarSize)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surface)
                    .border(1.dp, ringColor.copy(alpha = 0.5f), CircleShape),
            )
        }

        if (showSwitcherChip) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = if (gender == AssistantGender.FEMALE) "Nova" else "Orion",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Surface(
                    shape = RoundedCornerShape(50),
                    color = slmColors.glassFill,
                    border = androidx.compose.foundation.BorderStroke(1.dp, slmColors.glassBorder),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(50))
                        .clickable(onClick = onToggleGender)
                        .testTag("toggle_gender_chip"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = if (gender == AssistantGender.FEMALE) "Female" else "Male",
                            style = MaterialTheme.typography.labelSmall,
                            color = ringColor,
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(
                            imageVector = Icons.Rounded.SwapHoriz,
                            contentDescription = "Switch assistant gender",
                            tint = ringColor,
                            modifier = Modifier.size(14.dp),
                        )
                    }
                }
            }
        }
    }
}
