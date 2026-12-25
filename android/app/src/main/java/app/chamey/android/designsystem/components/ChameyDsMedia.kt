package app.chamey.android.designsystem.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import app.chamey.android.designsystem.accessibility.LocalChameyReducedMotion
import app.chamey.android.designsystem.icons.ChameyIcons
import app.chamey.android.designsystem.motion.ChameyMotion
import app.chamey.android.designsystem.theme.ChameyDs

@Composable
fun ChameyVideoChrome(
    modifier: Modifier = Modifier,
    video: @Composable () -> Unit,
    rail: @Composable () -> Unit,
    caption: @Composable () -> Unit,
) {
    Box(modifier.fillMaxSize().background(Color.Black)) {
        video()
        Box(
            Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(180.dp)
                .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.72f)))),
        )
        Column(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) { rail() }
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .padding(start = 16.dp, end = 72.dp, bottom = 20.dp),
        ) { caption() }
    }
}

@Composable
fun ChameyVideoActionRail(
    liked: Boolean,
    likeCount: String,
    commentCount: String,
    onLike: () -> Unit,
    onComment: () -> Unit,
    onShare: () -> Unit,
    onSound: () -> Unit,
) {
    val reduced = LocalChameyReducedMotion.current
    val scale by animateFloatAsState(
        targetValue = if (liked && !reduced) 1.12f else 1f,
        animationSpec = ChameyMotion.likeSpring(reduced),
        label = "like-scale",
    )
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(14.dp)) {
        RailAction(ChameyIcons.Like, likeCount, liked, Modifier.scale(scale), onLike)
        RailAction(ChameyIcons.Comment, commentCount, false, Modifier, onComment)
        RailAction(ChameyIcons.Share, "Share", false, Modifier, onShare)
        RailAction(ChameyIcons.Sound, "Sound", false, Modifier, onSound)
    }
}

@Composable
private fun RailAction(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    selected: Boolean,
    modifier: Modifier,
    onClick: () -> Unit,
) {
    val colors = ChameyDs.colors
    val press = rememberChameyPressState()
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(Color.Black.copy(alpha = 0.28f))
                .chameyPressable(true, press, onClick = onClick),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = label, tint = if (selected) colors.actionDanger else Color.White, modifier = Modifier.size(26.dp))
        }
        Text(label, style = ChameyDs.type.micro, color = Color.White)
    }
}

@Composable
fun ChameyCaptionBlock(
    username: String,
    caption: String,
    sound: String,
    modifier: Modifier = Modifier,
) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text("@$username", style = ChameyDs.type.bodyStrong, color = Color.White)
        Text(caption, style = ChameyDs.type.callout, color = Color.White)
        Text(sound, style = ChameyDs.type.caption, color = Color.White.copy(alpha = 0.86f))
    }
}

@Composable
fun ChameyPlaybackScrubber(
    progress: Float,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier
            .fillMaxWidth()
            .height(2.dp)
            .background(Color.White.copy(alpha = 0.24f)),
    ) {
        Box(
            Modifier
                .fillMaxWidth(progress.coerceIn(0f, 1f))
                .height(2.dp)
                .background(ChameyDs.colors.actionPrimary),
        )
    }
}

@Composable
fun ChameyDurationChip(
    duration: String,
    status: String? = null,
    modifier: Modifier = Modifier,
) {
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            duration,
            style = ChameyDs.type.micro.copy(fontFeatureSettings = "tnum"),
            color = Color.White,
            modifier = Modifier
                .clip(RoundedCornerShape(6.dp))
                .background(Color.Black.copy(alpha = 0.55f))
                .padding(horizontal = 6.dp, vertical = 3.dp),
        )
        if (status != null) {
            ChameyDsBadge(status, ChameyBadgeKind.Status)
        }
    }
}
