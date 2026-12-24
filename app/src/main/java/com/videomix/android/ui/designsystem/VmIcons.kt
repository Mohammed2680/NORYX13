package com.videomix.android.ui.designsystem

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.CallSplit
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.MergeType
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.automirrored.rounded.RotateRight
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.MovieCreation
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddCircleOutline
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.BlurOn
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Colorize
import androidx.compose.material.icons.rounded.Compress
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.CropRotate
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.Flip
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Landscape
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.MovieCreation
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.OpenWith
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.CloseFullscreen
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.FitScreen
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.UnfoldLess
import androidx.compose.material.icons.rounded.UnfoldMore
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Subtitles
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material.icons.rounded.ViewWeek
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.EmojiEmotions
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.FontDownload
import androidx.compose.material.icons.rounded.FormatLineSpacing
import androidx.compose.material.icons.rounded.HorizontalRule
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material.icons.rounded.Timeline
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material.icons.rounded.ZoomOut
import androidx.compose.ui.graphics.vector.ImageVector
import com.videomix.android.domain.EditorPanel
import com.videomix.android.domain.ToolKind

/**
 * Unified Icon System for VideoMix using Material Rounded / AutoMirrored Rounded exclusively.
 */
object VmIcons {
    // Navigation & Direction
    val Back: ImageVector = Icons.AutoMirrored.Rounded.ArrowBack
    val Forward: ImageVector = Icons.AutoMirrored.Rounded.ArrowForward
    val ChevronEnd: ImageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight
    val Undo: ImageVector = Icons.AutoMirrored.Rounded.Undo
    val Redo: ImageVector = Icons.AutoMirrored.Rounded.Redo
    val MoveUp: ImageVector = Icons.Rounded.ArrowUpward
    val MoveDown: ImageVector = Icons.Rounded.ArrowDownward
    val Drag: ImageVector = Icons.Rounded.OpenWith
    val StepBack: ImageVector = Icons.Rounded.SkipPrevious
    val StepForward: ImageVector = Icons.Rounded.SkipNext

    // Actions
    val Add: ImageVector = Icons.Rounded.Add
    val AddCircle: ImageVector = Icons.Rounded.AddCircleOutline
    val Close: ImageVector = Icons.Rounded.Close
    val Cancel: ImageVector = Icons.Rounded.Cancel
    val Check: ImageVector = Icons.Rounded.Check
    val Block: ImageVector = Icons.Rounded.Block
    val Edit: ImageVector = Icons.Rounded.Edit
    val Copy: ImageVector = Icons.Rounded.ContentCopy
    val Delete: ImageVector = Icons.Rounded.DeleteOutline
    val Save: ImageVector = Icons.Rounded.Save
    val Export: ImageVector = Icons.Rounded.Download
    val Upload: ImageVector = Icons.Rounded.FileUpload
    val Share: ImageVector = Icons.Rounded.Share
    val More: ImageVector = Icons.Rounded.MoreVert
    val Customize: ImageVector = Icons.Rounded.Tune
    val Tools: ImageVector = Icons.Rounded.Tune
    val ToolsOutlined: ImageVector = Icons.Outlined.Tune
    val ToolsFilled: ImageVector = Icons.Rounded.Tune
    val Swap: ImageVector = Icons.Rounded.SwapHoriz
    val Split: ImageVector = Icons.AutoMirrored.Rounded.CallSplit
    val Replay: ImageVector = Icons.Rounded.Replay
    val History: ImageVector = Icons.Rounded.History
    val Freeze: ImageVector = Icons.Rounded.PhotoCamera
    val Rotate: ImageVector = Icons.AutoMirrored.Rounded.RotateRight
    val Flip: ImageVector = Icons.Rounded.Flip
    val ZoomIn: ImageVector = Icons.Rounded.ZoomIn
    val ZoomOut: ImageVector = Icons.Rounded.ZoomOut
    val Cut: ImageVector = Icons.Rounded.ContentCut
    val Crop: ImageVector = Icons.Rounded.CropRotate

    // Playback & Media
    val Play: ImageVector = Icons.Rounded.PlayArrow
    val PlayCircle: ImageVector = Icons.Rounded.PlayCircle
    val Pause: ImageVector = Icons.Rounded.Pause
    val Stop: ImageVector = Icons.Rounded.Stop
    val Mic: ImageVector = Icons.Rounded.Mic
    val VoiceFx: ImageVector = Icons.Rounded.RecordVoiceOver
    val Speed: ImageVector = Icons.Rounded.Speed
    val Movie: ImageVector = Icons.Rounded.Movie
    val Studio: ImageVector = Icons.Rounded.MovieCreation
    val StudioOutlined: ImageVector = Icons.Outlined.MovieCreation
    val StudioFilled: ImageVector = Icons.Rounded.MovieCreation
    val VideoLibrary: ImageVector = Icons.Rounded.VideoLibrary
    val Image: ImageVector = Icons.Rounded.Image
    val Subtitles: ImageVector = Icons.Rounded.Subtitles
    val AudioWave: ImageVector = Icons.Rounded.GraphicEq
    val AudioFile: ImageVector = Icons.Rounded.AudioFile
    val MusicNote: ImageVector = Icons.Rounded.MusicNote
    val VolumeOn: ImageVector = Icons.AutoMirrored.Rounded.VolumeUp
    val VolumeOff: ImageVector = Icons.AutoMirrored.Rounded.VolumeOff
    val Folder: ImageVector = Icons.Rounded.FolderOpen
    val CreateNewFolder: ImageVector = Icons.Rounded.CreateNewFolder
    val Search: ImageVector = Icons.Rounded.Search
    val ProjectsOutlined: ImageVector = Icons.Outlined.Folder
    val ProjectsFilled: ImageVector = Icons.Rounded.Folder
    val Layers: ImageVector = Icons.Rounded.Layers
    val Brush: ImageVector = Icons.Rounded.Brush
    val Eraser: ImageVector = Icons.Rounded.CleaningServices
    val Line: ImageVector = Icons.Rounded.HorizontalRule
    val Sticker: ImageVector = Icons.Rounded.EmojiEmotions
    val MagicFx: ImageVector = Icons.Rounded.AutoFixHigh
    val Lock: ImageVector = Icons.Rounded.Lock
    val Unlock: ImageVector = Icons.Rounded.LockOpen
    val Visible: ImageVector = Icons.Rounded.Visibility
    val Hidden: ImageVector = Icons.Rounded.VisibilityOff
    val Font: ImageVector = Icons.Rounded.FontDownload
    val LineSpacing: ImageVector = Icons.Rounded.FormatLineSpacing
    val Crown: ImageVector = Icons.Rounded.WorkspacePremium
    val Flame: ImageVector = Icons.Rounded.LocalFireDepartment

    // Status & Feedback
    val Info: ImageVector = Icons.Rounded.Info
    val Success: ImageVector = Icons.Rounded.CheckCircle
    val Warning: ImageVector = Icons.Rounded.WarningAmber
    val Error: ImageVector = Icons.Rounded.ErrorOutline
    val Privacy: ImageVector = Icons.Rounded.VerifiedUser

    // Settings & Theme
    val Settings: ImageVector = Icons.Rounded.Settings
    val ExpandPreview: ImageVector = Icons.Rounded.OpenInFull
    val CollapsePreview: ImageVector = Icons.Rounded.CloseFullscreen
    val ExpandMore: ImageVector = Icons.Rounded.ExpandMore
    val ExpandLess: ImageVector = Icons.Rounded.ExpandLess
    val ExpandTimeline: ImageVector = Icons.Rounded.UnfoldMore
    val CollapseTimeline: ImageVector = Icons.Rounded.UnfoldLess
    val FitScreen: ImageVector = Icons.Rounded.FitScreen
    val ScreenRotation: ImageVector = Icons.Rounded.ScreenRotation
    val Language: ImageVector = Icons.Rounded.Language
    val ThemeSystem: ImageVector = Icons.Rounded.Smartphone
    val ThemeLight: ImageVector = Icons.Rounded.LightMode
    val ThemeDark: ImageVector = Icons.Rounded.DarkMode

    // Stickers & Previews
    val Star: ImageVector = Icons.Rounded.Star
    val StarOutline: ImageVector = Icons.Rounded.StarBorder
    val Sort: ImageVector = Icons.AutoMirrored.Rounded.Sort
    val Link: ImageVector = Icons.Rounded.Link
    val Curve: ImageVector = Icons.Rounded.Timeline
    val Heart: ImageVector = Icons.Rounded.Favorite
    val Sparkle: ImageVector = Icons.Rounded.AutoAwesome
    val Bolt: ImageVector = Icons.Rounded.Bolt
    val Sun: ImageVector = Icons.Rounded.WbSunny
    val Landscape: ImageVector = Icons.Rounded.Landscape
    val Palette: ImageVector = Icons.Rounded.Palette
    val Eyedropper: ImageVector = Icons.Rounded.Colorize
    val AspectRatio: ImageVector = Icons.Rounded.AspectRatio
    val Blur: ImageVector = Icons.Rounded.BlurOn
    val Text: ImageVector = Icons.Rounded.TextFields

    fun forTool(kind: ToolKind): ImageVector = when (kind) {
        ToolKind.TRIM -> Icons.Rounded.ContentCut
        ToolKind.SPLIT -> Icons.Rounded.ViewWeek
        ToolKind.MERGE -> Icons.AutoMirrored.Rounded.MergeType
        ToolKind.SPEED -> Icons.Rounded.Speed
        ToolKind.CROP_ROTATE -> Icons.Rounded.CropRotate
        ToolKind.COMPRESS -> Icons.Rounded.Compress
        ToolKind.MP3 -> Icons.Rounded.GraphicEq
        ToolKind.MUTE -> Icons.AutoMirrored.Rounded.VolumeOff
        ToolKind.REPLACE_AUDIO -> Icons.Rounded.LibraryMusic
        ToolKind.VOICE_CHANGER -> Icons.Rounded.RecordVoiceOver
    }

    fun forPanel(panel: EditorPanel): ImageVector = when (panel) {
        EditorPanel.CLIPS -> Icons.Rounded.Movie
        EditorPanel.AUDIO -> Icons.Rounded.GraphicEq
        EditorPanel.TEXT -> Icons.Rounded.TextFields
        EditorPanel.OVERLAYS -> Icons.Rounded.Layers
        EditorPanel.ANIMATION -> Icons.Rounded.ZoomIn
        EditorPanel.EFFECTS -> Icons.Rounded.AutoAwesome
        EditorPanel.CHROMA_KEY -> Icons.Rounded.Colorize
        EditorPanel.STICKERS -> Sticker
        EditorPanel.DRAWING -> Brush
        EditorPanel.TRANSITIONS -> Swap
        EditorPanel.COLOR -> Icons.Rounded.Palette
        EditorPanel.BACKGROUND -> AspectRatio
        EditorPanel.ADJUST -> Sun
        EditorPanel.ROTATE_MIRROR -> Crop
        EditorPanel.CLIP_GRAPHICS -> MagicFx
        EditorPanel.SPEED -> Speed
        EditorPanel.SPEED_CURVE -> Curve
        EditorPanel.PAN_ZOOM -> OpenInFullIcon
        EditorPanel.VIGNETTE -> Blur
        EditorPanel.VOLUME_ENVELOPE -> Curve
        EditorPanel.EQ -> AudioWave
        EditorPanel.REVERB -> Sparkle
        EditorPanel.VOICE_CHANGER -> VoiceFx
        EditorPanel.NOISE_REDUCER -> VolumeOff
        EditorPanel.CLIP_INFO -> Info
    }

    private val OpenInFullIcon: ImageVector = Icons.Rounded.OpenInFull

    fun forSticker(key: String): ImageVector = when (key) {
        "star" -> Star
        "heart" -> Heart
        "sparkle" -> Sparkle
        "bolt" -> Bolt
        "crown" -> Crown
        "flame" -> Flame
        "arrow" -> Forward
        "badge" -> Privacy
        else -> Close
    }
}
