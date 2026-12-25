package app.chamey.android.designsystem.icons

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.dp

/**
 * Cohesive semi-filled / duotone icon set on a 24 dp grid.
 * Fill sits at 28% so active states can raise fill without changing geometry.
 */
object ChameyIcons {
    val Home: ImageVector by lazy { semi("Home", HOME_FILL, HOME_STROKE) }
    val Discover: ImageVector by lazy { semi("Discover", DISCOVER_FILL, DISCOVER_STROKE) }
    val Create: ImageVector by lazy { semi("Create", CREATE_FILL, CREATE_STROKE) }
    val Messages: ImageVector by lazy { semi("Messages", MESSAGES_FILL, MESSAGES_STROKE) }
    val Profile: ImageVector by lazy { semi("Profile", PROFILE_FILL, PROFILE_STROKE) }
    val Like: ImageVector by lazy { semi("Like", LIKE_FILL, LIKE_STROKE) }
    val Comment: ImageVector by lazy { semi("Comment", COMMENT_FILL, COMMENT_STROKE) }
    val Share: ImageVector by lazy { semi("Share", SHARE_FILL, SHARE_STROKE) }
    val Sound: ImageVector by lazy { semi("Sound", SOUND_FILL, SOUND_STROKE) }
    val Bookmark: ImageVector by lazy { semi("Bookmark", BOOKMARK_FILL, BOOKMARK_STROKE) }
    val Camera: ImageVector by lazy { semi("Camera", CAMERA_FILL, CAMERA_STROKE) }
    val Import: ImageVector by lazy { semi("Import", IMPORT_FILL, IMPORT_STROKE) }
    val Draft: ImageVector by lazy { semi("Draft", DRAFT_FILL, DRAFT_STROKE) }
    val Follow: ImageVector by lazy { semi("Follow", FOLLOW_FILL, FOLLOW_STROKE) }
    val Settings: ImageVector by lazy { semi("Settings", SETTINGS_FILL, SETTINGS_STROKE) }
    val Chart: ImageVector by lazy { semi("Chart", CHART_FILL, CHART_STROKE) }
    val Trend: ImageVector by lazy { semi("Trend", TREND_FILL, TREND_STROKE) }
    val Search: ImageVector by lazy { semi("Search", SEARCH_FILL, SEARCH_STROKE) }
    val Check: ImageVector by lazy { semi("Check", CHECK_FILL, CHECK_STROKE) }
    val Close: ImageVector by lazy { semi("Close", CLOSE_FILL, CLOSE_STROKE) }
    val Warning: ImageVector by lazy { semi("Warning", WARNING_FILL, WARNING_STROKE) }
    val ChevronLeft: ImageVector by lazy { semi("ChevronLeft", "", CHEVRON_LEFT) }
    val ChevronRight: ImageVector by lazy { semi("ChevronRight", "", CHEVRON_RIGHT) }
    val Eye: ImageVector by lazy { semi("Eye", EYE_FILL, EYE_STROKE) }
    val EyeOff: ImageVector by lazy { semi("EyeOff", EYE_FILL, EYE_OFF_STROKE) }
    val Bell: ImageVector by lazy { semi("Bell", BELL_FILL, BELL_STROKE) }
    val Lock: ImageVector by lazy { semi("Lock", LOCK_FILL, LOCK_STROKE) }
    val Play: ImageVector by lazy { semi("Play", PLAY_FILL, PLAY_STROKE) }

    val all: List<Pair<String, ImageVector>>
        get() = listOf(
            "Home" to Home,
            "Discover" to Discover,
            "Create" to Create,
            "Messages" to Messages,
            "Profile" to Profile,
            "Like" to Like,
            "Comment" to Comment,
            "Share" to Share,
            "Sound" to Sound,
            "Bookmark" to Bookmark,
            "Camera" to Camera,
            "Import" to Import,
            "Draft" to Draft,
            "Follow" to Follow,
            "Settings" to Settings,
            "Chart" to Chart,
            "Trend" to Trend,
            "Search" to Search,
            "Check" to Check,
            "Close" to Close,
            "Warning" to Warning,
            "ChevronLeft" to ChevronLeft,
            "ChevronRight" to ChevronRight,
            "Eye" to Eye,
            "EyeOff" to EyeOff,
            "Bell" to Bell,
            "Lock" to Lock,
            "Play" to Play,
        )
}

private fun semi(name: String, fill: String, stroke: String): ImageVector {
    val builder = ImageVector.Builder(
        name = "Chamey.$name",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f,
    )
    if (fill.isNotBlank()) {
        builder.addPath(
            pathData = PathParser().parsePathString(fill).toNodes(),
            fill = SolidColor(Color.Black),
            fillAlpha = 0.28f,
        )
    }
    if (stroke.isNotBlank()) {
        builder.addPath(
            pathData = PathParser().parsePathString(stroke).toNodes(),
            fill = null,
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 1.75f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round,
        )
    }
    return builder.build()
}

private const val HOME_FILL = "M5,11.2 L12,5.2 L19,11.2 V19.2 H5 Z"
private const val HOME_STROKE = "M4.2,11.4 L12,4.6 L19.8,11.4 M6,11.6 V19.4 H18 V11.6"
private const val DISCOVER_FILL = "M12,4.4 A7.6,7.6 0 1,1 11.99,4.4 Z"
private const val DISCOVER_STROKE = "M12,4.2 A7.8,7.8 0 1,1 11.99,4.2 M14.8,9.2 L10.6,10.6 L9.2,14.8 L13.4,13.4 Z"
private const val CREATE_FILL = "M7,7 H17 V17 H7 Z"
private const val CREATE_STROKE = "M7,7 H17 V17 H7 Z M12,9.2 V14.8 M9.2,12 H14.8"
private const val MESSAGES_FILL = "M5,6.2 H19 V15.4 H9.2 L5,18.6 Z"
private const val MESSAGES_STROKE = "M5,6.2 H19 V15.4 H9.2 L5,18.6 Z"
private const val PROFILE_FILL = "M12,11.2 A3.2,3.2 0 1,1 11.99,11.2 M6.4,18.6 C7.2,15.8 9.3,14.4 12,14.4 C14.7,14.4 16.8,15.8 17.6,18.6"
private const val PROFILE_STROKE = "M12,11.4 A3.3,3.3 0 1,1 11.99,11.4 M5.8,19 C6.8,15.6 9.1,14 12,14 C14.9,14 17.2,15.6 18.2,19"
private const val LIKE_FILL = "M12,19.2 C12,19.2 4.8,14.6 4.8,9.8 C4.8,7.4 6.6,5.8 8.8,5.8 C10.2,5.8 11.4,6.5 12,7.6 C12.6,6.5 13.8,5.8 15.2,5.8 C17.4,5.8 19.2,7.4 19.2,9.8 C19.2,14.6 12,19.2 12,19.2 Z"
private const val LIKE_STROKE = LIKE_FILL
private const val COMMENT_FILL = "M5,6 H19 V15.2 H10 L5,18.8 Z"
private const val COMMENT_STROKE = COMMENT_FILL
private const val SHARE_FILL = "M14.8,6.2 L19,10.2 L14.8,14.2 V11.6 C10.4,11.6 7.6,13.2 6,16.8 C6.4,12.2 9.2,9.4 14.8,8.8 Z"
private const val SHARE_STROKE = SHARE_FILL
private const val SOUND_FILL = "M9.2,9.2 H6.4 V14.8 H9.2 L13.2,18 V6 Z"
private const val SOUND_STROKE = "M9.2,9.2 H6.4 V14.8 H9.2 L13.2,18 V6 Z M15.4,9.4 C16.6,10.4 16.6,13.6 15.4,14.6 M17.4,7.6 C19.6,9.6 19.6,14.4 17.4,16.4"
private const val BOOKMARK_FILL = "M7,4.8 H17 V19.2 L12,16.2 L7,19.2 Z"
private const val BOOKMARK_STROKE = BOOKMARK_FILL
private const val CAMERA_FILL = "M4.8,8.2 H8 L9.4,6.2 H14.6 L16,8.2 H19.2 V18 H4.8 Z"
private const val CAMERA_STROKE = "M4.8,8.2 H8 L9.4,6.2 H14.6 L16,8.2 H19.2 V18 H4.8 Z M12,15.4 A3,3 0 1,1 11.99,15.4"
private const val IMPORT_FILL = "M6,14.8 V18.4 H18 V14.8"
private const val IMPORT_STROKE = "M12,5.2 V14.4 M8.6,11.2 L12,14.6 L15.4,11.2 M6,16.8 V18.6 H18 V16.8"
private const val DRAFT_FILL = "M7,4.8 H14.2 L17.2,7.8 V19.2 H7 Z"
private const val DRAFT_STROKE = "M7,4.8 H14.2 L17.2,7.8 V19.2 H7 Z M14.2,4.8 V7.8 H17.2 M9.2,11.2 H15 M9.2,14.2 H13.4"
private const val FOLLOW_FILL = PROFILE_FILL
private const val FOLLOW_STROKE = "M12,11.4 A3.3,3.3 0 1,1 11.99,11.4 M5.8,19 C6.8,15.6 9.1,14 12,14 C13.4,14 14.6,14.4 15.6,15.1 M17.6,16.2 V20.2 M15.6,18.2 H19.6"
private const val SETTINGS_FILL = "M12,9.2 A2.8,2.8 0 1,1 11.99,9.2"
private const val SETTINGS_STROKE = "M12,8.8 A3.2,3.2 0 1,1 11.99,8.8 M12,4.4 V6.2 M12,17.8 V19.6 M4.4,12 H6.2 M17.8,12 H19.6 M6.6,6.6 L7.9,7.9 M16.1,16.1 L17.4,17.4 M17.4,6.6 L16.1,7.9 M7.9,16.1 L6.6,17.4"
private const val CHART_FILL = "M6,13.2 H8.6 V18.4 H6 Z M10.7,9.2 H13.3 V18.4 H10.7 Z M15.4,6.2 H18 V18.4 H15.4 Z"
private const val CHART_STROKE = "M5.2,18.6 H18.8 M6,13.2 H8.6 V18.4 H6 Z M10.7,9.2 H13.3 V18.4 H10.7 Z M15.4,6.2 H18 V18.4 H15.4 Z"
private const val TREND_FILL = "M5.2,15.6 L10,10.8 L13.2,13.6 L18.8,7.6 V11.2"
private const val TREND_STROKE = "M5.2,15.6 L10,10.8 L13.2,13.6 L18.8,7.6 M15.4,7.6 H18.8 V11"
private const val SEARCH_FILL = "M11,5.4 A5.2,5.2 0 1,1 10.99,5.4"
private const val SEARCH_STROKE = "M11,5.2 A5.4,5.4 0 1,1 10.99,5.2 M15.2,15.2 L19,19"
private const val CHECK_FILL = "M6.2,12.2 L10.2,16.2 L17.8,7.8"
private const val CHECK_STROKE = CHECK_FILL
private const val CLOSE_FILL = "M7,7 L17,17 M17,7 L7,17"
private const val CLOSE_STROKE = CLOSE_FILL
private const val WARNING_FILL = "M12,4.8 L20,18.8 H4 Z"
private const val WARNING_STROKE = "M12,4.8 L20,18.8 H4 Z M12,10 V13.6 M12,16.2 V16.4"
private const val CHEVRON_LEFT = "M14.4,6.4 L8.8,12 L14.4,17.6"
private const val CHEVRON_RIGHT = "M9.6,6.4 L15.2,12 L9.6,17.6"
private const val EYE_FILL = "M12,8.2 A3.8,3.8 0 1,1 11.99,8.2"
private const val EYE_STROKE = "M3.8,12 C6.2,7.8 9,6 12,6 C15,6 17.8,7.8 20.2,12 C17.8,16.2 15,18 12,18 C9,18 6.2,16.2 3.8,12 Z M12,9 A3,3 0 1,1 11.99,9"
private const val EYE_OFF_STROKE = "M4.2,4.2 L19.8,19.8 M3.8,12 C6.2,7.8 9,6 12,6 C13.4,6 14.7,6.4 16,7.2 M20.2,12 C19.2,13.8 18,15.2 16.6,16.2 M9.2,9.4 A3,3 0 0,0 14.6,14.6"
private const val BELL_FILL = "M7.2,16.4 H16.8 C16.8,16.4 16.2,14.8 16.2,12.2 C16.2,9.2 14.6,7.2 12,7.2 C9.4,7.2 7.8,9.2 7.8,12.2 C7.8,14.8 7.2,16.4 7.2,16.4 Z"
private const val BELL_STROKE = "M7.2,16.4 H16.8 C16.8,16.4 16.2,14.8 16.2,12.2 C16.2,9.2 14.6,7.2 12,7.2 C9.4,7.2 7.8,9.2 7.8,12.2 C7.8,14.8 7.2,16.4 7.2,16.4 Z M10.4,16.6 C10.6,18 11.2,18.8 12,18.8 C12.8,18.8 13.4,18 13.6,16.6 M12,5.4 V7.2"
private const val LOCK_FILL = "M7.2,11 H16.8 V19 H7.2 Z"
private const val LOCK_STROKE = "M7.2,11 H16.8 V19 H7.2 Z M9,11 V8.6 A3,3 0 0,1 15,8.6 V11"
private const val PLAY_FILL = "M9,7.2 L17.2,12 L9,16.8 Z"
private const val PLAY_STROKE = PLAY_FILL
