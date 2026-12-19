# VideoMix

Native Android video & audio editing studio built with **Kotlin**, **Jetpack Compose**, **Material Design 3**, and **Media3 Transformer** — fully rewritten and modernized from the original imported Flutter source (`Mohammed2680/NORYX13`).

## Features
- **Full Multi-Clip Video Editor**: Up to 8 clips with filmstrip trim handles, clip reordering, splitting, speed control (`0.5×–2.0×`), canvas aspect ratio framing (`Original`, `16:9`, `9:16`, `1:1`, `4:5`), color grading & presets, blur modes (full-frame, canvas background, draggable privacy region), visual effects, per-boundary transition picker with live animated previews, background music mixing, text/vector sticker overlays (Arabic RTL & English LTR with bundled `Tajawal`, `Cairo`, and `Amiri` fonts), undo/redo history, local draft auto-save/restore, and `540p`/`720p`/`1080p` MP4 export.
- **Quick Media Tools**: Dedicated workflows for Trim, Split (with duration presets), Merge (reorderable clip list), Compress (with live size estimate & savings badge), Extract Audio (AAC `.m4a`), Mute, and Replace Audio (with gain slider).
- **Recent Work & Media Preview**: Play exported video/audio with scrubbing and speed toggles (`0.75×–2.0×`), animated waveform visual, quick Share, Rename, and Delete (with confirmation dialog).
- **Bilingual & Adaptive Studio UI**: Instant Arabic (RTL) / English (LTR) switching and System / Light / Dark themes backed by a centralized Design System (`ui/designsystem/`).
- **On-Device Privacy**: 100% local processing with zero uploads; saves exports to `Movies/VideMix` and `Music/VideMix` via Android `MediaStore` (with `FileProvider` fallback on API 24–28).

## Architecture & Design System
- **`ui/designsystem/`**: Single source of truth for extended color tokens (`LocalVmColors`), 4dp/8dp spacing (`VmSpacing`), radii (`VmRadius`), sizes & touch targets (`VmSizes`), motion curves (`VmMotion`), unified Material Rounded icon mappings (`VmIcons`), and reusable atomic/molecular components (`VmButton`, `VmChip`, `VmCard`, `VmSectionHeader`, `VmStatusBanner`, `VmTextField`, `VmValueSlider`, `VmSwitchRow`, `VmTopBar`, `VmEmptyState`, `VmLoadingCard`, `VmConfirmDialog`, `VmBottomSheet`, `VmAudioWaveform`, `VmBadge`, `VmCenteredContainer`).
- **`ui/screens/`**: Modular Compose screens (`HomeScreen`, `MediaPreviewScreen`, `ToolEditorScreen` + `tools/` subcomponents, `FullEditorScreen` + editor modules).
- **`data/`**: `MediaEngine` (Media3 Transformer + ExoPlayer metadata/thumbnail LRU cache), `MediaEffectsFactory`, `OverlayRenderer`, `MediaOutputPublisher`, and `PreferencesRepository`.
- **`domain/`**: Immutable `@Serializable` models for settings, projects, tools, clips, drafts, and transition overrides.

## Key Fixes & Notes
- Replaced retired FFmpeg plugin (`ffmpeg_kit_flutter_new_full`) with native **Media3 Transformer 1.6.1** (note: audio extraction outputs universally compatible AAC `.m4a`; real-time blur/effects use high-compatibility OpenGL matrices & canvas overlays).
- Fixed compilation and UX issues including `AlertDialog` content usage, `RangeSlider` bounds, non-composable localization calls, `AutoMirrored` RTL icons, `OverlayRenderer` script direction detection, vector sticker rendering, safe duration clamping on overlapping transitions, and `48.dp` accessible touch targets.
- Note: On Android 10+, exports use scoped `MediaStore` with `IS_PENDING`; legacy `WRITE_EXTERNAL_STORAGE` is only requested on API 24–28 (`maxSdkVersion="28"`).
- Note: No automated emulator test run was executed in the cloud build environment; compilation succeeded via `compile_applet`.