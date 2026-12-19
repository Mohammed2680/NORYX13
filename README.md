# VideoMix — KineMaster-Class Mobile Video & Audio Studio

A native Android video and audio editing studio built with **Kotlin**, **Jetpack Compose**, **Material 3**, **OpenGL ES 2.0**, and **Media3 Transformer**, featuring full Arabic (RTL) and English (LTR) support and 100% on-device local processing.

## Key Capabilities

### KineMaster-Inspired Studio Workflow
- **New Project Setup (`NewProjectSheet`)**: Configure project name, **7 exact aspect ratios** with visual frame previews (`16:9`, `9:16`, `1:1`, `4:3`, `3:4`, `4:5`, `2.25:1`), **Image Display Mode** (`Auto` fit vs `Fill` crop with miniature visual preview), **Default Image Duration** (`4.5s` default, applied to freeze frames), **Default Transition Duration** (`1.5s` default), device-probed resolution (`480p`–`4K`), FPS (`24/30/60`), codec (`H.264`/`H.265` with `HW`/`SW` status), and canvas background color.
- **Separate Save & Export Popups**:
  - **Save Project Dialog (`SaveProjectDialog`)**: Instant JSON draft saving with project name editing and zero rendering.
  - **Export Config Dialog (`ExportConfigDialog`)**: Resolution, FPS, codec (`HW`/`SW`), quality preset, custom bitrate, estimated file size, **estimated export duration**, and **Start Export** / **Cancel**.
- **Background Foreground Service Export (`VideoExportService` + `ExportManager`)**: Play-Policy-compliant foreground service (`foregroundServiceType="mediaProcessing|dataSync"`, runtime `POST_NOTIFICATIONS` on API 33+) with persistent ongoing progress notification, **Cancel** notification action, duplicate-job guard, automatic project persistence, and in-app `ExportStatusBanner` / `ExportStatusSheet` on both Home and Editor screens (with **Open / Share / Cancel / Retry / Dismiss**).
- **3-Tab Hub**: **Studio** (quick launch, active draft resume, recent exports), **Tools** (10 dedicated video/audio quick tools), and **Projects** (active draft, archived draft history with duplicate/resume/delete, exported media library).
- **Full-Screen Multi-Track Workspace**: Synchronized horizontal scroll timeline with tap-to-seek ruler, proportional video clips, golden keyframe diamonds, `RAMP` badges, transition connectors, clickable caption blocks, PIP overlay indicator lane, and draggable audio track bars with real extracted PCM waveforms (`MediaExtractor` + `MediaCodec`).

### Real Media3 / OpenGL ES / PCM Rendering Pipeline
- **GPU Chroma Key (Green / Blue Screen)**: Real-time OpenGL ES 2.0 `CbCr` chrominance keying shader (`ChromaKeyAndOpacityEffect`) with **Eyedropper pixel sampling** (tap preview frame to read real `Bitmap.getPixel`), **Similarity**, **Smoothness**, **Spill Suppression** (`uSpill`), and **Background Image replacement** (`GL_TEXTURE_2D` via zero-permission `PickVisualMedia`) or solid canvas color.
- **GPU Keyframe & Motion Effects (`Ken Burns`)**: Smoothstep-interpolated transform keyframes (`X`, `Y`, `Scale`, `Rotation`, `Opacity`) combined with `MotionPreset` (`NONE`, `KEN_BURNS_IN`, `KEN_BURNS_OUT`, `PAN_LEFT`, `PAN_RIGHT`, `BOUNCE_POP`, `CAMERA_SHAKE`, `SLOW_SPIN`) via `MatrixTransformation` on export and `graphicsLayer` on live preview.
- **7 Bundled Arabic & English Fonts + Text Animations**: Exposes all 7 bundled `.ttf` fonts (`Tajawal` Regular/Medium/Bold/ExtraBold, `Cairo` Regular, `Amiri` Regular/Bold) grouped by category, plus alignment (`Start/Center/End`), letter spacing, outline width, Arabic RTL shaping (`FIRSTSTRONG_RTL`), and 7 frame-by-frame **text entrance animations** (`NONE`, `FADE_IN`, `SLIDE_UP`, `ZOOM_IN`, `BOUNCE`, `TYPEWRITER`, `SPIN_IN`) rendered via `TimedTitleOverlay`.
- **Advanced Audio Studio**: **Frequency / Pitch shift** (`-12..+12 st` via `SonicAudioProcessor`), **5-Band Biquad PCM EQ** (`60Hz`, `230Hz`, `910Hz`, `3.6kHz`, `14kHz`) with **6 EQ Presets** (`FLAT`, `BASS_BOOST`, `VOCAL`, `PODCAST`, `TREBLE`, `CINEMA`), independent multi-track audio mixer, true mid-timeline PCM silence padding (`LeadingSilenceAudioProcessor`), **Soft Noise Gate**, **Auto Audio Ducking**, in-app AAC voiceover recorder (`RECORD_AUDIO`), Voice Changer, and master/per-track fades.
- **On-Device Video Reversal (`VideoReverser`)**: Real reverse-order frame decoding via `MediaMetadataRetriever` and H.264 encoding via `MediaCodec` Input Surface + `MediaMuxer` with deterministic monotonic timestamps and restore-to-forward.
- **Timed PIP Image Overlays & SRT Subtitles**: Zero-permission Photo Picker PIP with `[startMs, endMs]` visibility window; `.srt` import (`OpenDocument`) & export (`CreateDocument`) with entrance animations.

## Technical Limitations & Verification Notes
- **Build vs. physical device testing**: Compiles cleanly via Gradle (`compile_applet`). Because this cloud container has no Android emulator or ADB access, **real-device runtime testing** across physical Android devices, codecs, notifications, and OpenGL drivers has not been performed.
- **Export Pause / Resume**: Media3 `Transformer` does not expose a native mid-encode pause/resume API, so VideoMix honestly provides **Cancel** and **Retry** instead of a simulated Pause button.
- **Chroma Key compositing**: Replaces keyed pixels with a **static background image texture or canvas background color** (single-stream GPU shader). Multi-layer *moving video behind video* compositing is not yet supported.
- **Reverse clip scope**: Video-only reversed clips capped at `20 s`, max `960 px` dimension, and `18 FPS` to prevent OOM across Android chipsets.
- **Speed ramps**: Export applies each preset's average speed factor uniformly per clip rather than variable frame-by-frame time-warping.
- **Noise reduction**: Uses an adaptive PCM soft noise gate for hiss attenuation rather than ML/neural voice isolation.