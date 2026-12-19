# VideoMix — KineMaster-Class Mobile Video & Audio Studio

A native Android video and audio editing studio built with **Kotlin**, **Jetpack Compose**, **Material 3**, **OpenGL ES 2.0**, and **Media3 Transformer**, featuring full Arabic (RTL) and English (LTR) support and 100% on-device local processing.

## Key Capabilities

### KineMaster-Inspired Studio Workflow
- **Create Project → Auto Media Gallery Import**: Tapping **Start editing** opens `NewProjectSheet` with **7 exact aspect ratios** (`16:9`, `9:16`, `1:1`, `4:3`, `3:4`, `4:5`, `2.25:1`), **Image Display Mode** (`Auto` fit vs `Fill` crop with miniature visual preview), **Default Image Duration** (`4.5s`), **Default Transition Duration** (`1.5s`), device-probed resolution (`480p`–`4K`), FPS (`24/30/60`), codec (`H.264`/`H.265` with `HW`/`SW` status), and canvas background color. Tapping **Create Project** opens the editing studio and **immediately launches the zero-permission Android Photo Picker** (`PickMultipleVisualMedia(ImageAndVideo)`) to import one or multiple videos and images directly onto the timeline (cancelling stays on the configured empty project).
- **Dynamic Aspect-Ratio Canvas Preview**: The preview stage (`EditorPreviewCard`) dynamically resizes and centers the actual project canvas to the exact chosen aspect ratio without distortion, applies `Auto` (`FIT`) or `Fill` (`CROP`), previews `imagePaddingFraction` and `exposure`, and keeps the multi-track timeline horizontal regardless of canvas orientation.
- **2-Tier, 8-Category Bottom Editing Toolbar (`EditorBottomToolbar`)**: Always accessible inside `FullEditorScreen` (with compact **Save** and **Export** buttons moved to the Top App Bar):
  1. **Clips** — Add Video/Images, Add Image, Trim, Split, Cut, Duplicate, Rotate, Flip, Freeze Frame, Reverse, Replace Media, Delete, Speed & Speed Ramping, Crop & Aspect Ratio.
  2. **Audio** — Multi-track Audio Mixer, Pitch/Frequency (`-12..+12 st`), 5-Band Biquad EQ + 6 Presets, Voice Changer, Noise Reduction, Auto Ducking, Fades, Volume, Mute, Voiceover Recording (`RECORD_AUDIO`), Extract Audio.
  3. **Text** — Title & Fonts (all 7 bundled Arabic/English `.ttf` fonts), Font Color, **Text Background Color**, **Text Shadow toggle**, Outline Width, Letter Spacing, Alignment & Arabic RTL, **Entrance + Exit Animations + Easing Curves**, plus Subtitles & `.srt` Import/Export.
  4. **Animate** — Keyframes (`X`, `Y`, `Scale`, `Rotation`, `Opacity`), Zoom In/Out (`Ken Burns`), Pan Left/Right, Bounce Pop, Camera Shake, Slow Spin, Title Entrance/Exit & Easing.
  5. **Chroma** — Dedicated **Chroma Key** tab with Green/Blue/Cyan/Magenta presets, custom swatches, **Eyedropper pixel sampling**, Similarity, Edge Smoothing, Spill Suppression, static Background Image picker, and solid background color replacement.
  6. **Color** — Filter Presets, Brightness, **Exposure (EV)**, Contrast, Saturation, Temperature, Tint, Highlights, Shadows, and Clarity (matrix contrast crispening).
  7. **Effects** — Transitions Library (9 transitions + per-boundary overrides + duration), Visual & Motion Effects (11 effects), and Blur (Off / Full Frame / Blurred Canvas / Draggable Privacy Region).
  8. **Overlays** — Vector Stickers, Image/Logo PIP overlay with position/scale/opacity/time window, Display Mode (`Auto`/`Fill`), **Frame Padding**, Default Image Duration, and Canvas Background color.
- **Separate Save & Export Dialogs + Background Foreground Service Export**: `SaveProjectDialog` saves drafts instantaneously without rendering; `ExportConfigDialog` configures resolution/FPS/codec/bitrate/estimated size & duration and triggers `VideoExportService` (`mediaProcessing|dataSync`, runtime `POST_NOTIFICATIONS` on API 33+) with persistent progress notification, Cancel action, and in-app `ExportStatusBanner`/`ExportStatusSheet`.

### Real Media3 / OpenGL ES / PCM Rendering Pipeline
- **GPU Chroma Key (Green / Blue Screen)**: OpenGL ES 2.0 `CbCr` chrominance keying shader (`ChromaKeyAndOpacityEffect`) with Eyedropper sampling, Similarity, Smoothness, Spill Suppression (`uSpill`), and static background image (`GL_TEXTURE_2D`) or solid canvas color.
- **GPU Keyframe & Motion Effects (`Ken Burns`)**: Smoothstep-interpolated transform keyframes (`X`, `Y`, `Scale`, `Rotation`, `Opacity`) + `MotionPreset` + `imagePaddingFraction` via `MatrixTransformation`.
- **7 Bundled Arabic & English Fonts + Entrance/Exit Animations**: `Tajawal` (Regular/Medium/Bold/ExtraBold), `Cairo` (Regular), `Amiri` (Regular/Bold), RTL shaping (`FIRSTSTRONG_RTL`), Unicode codepoint-safe `TYPEWRITER`, entrance & exit animations, and easing curves (`LINEAR`, `EASE_IN_OUT`, `EASE_OUT_BACK`).
- **Advanced Audio Studio**: Pitch shift (`SonicAudioProcessor`), **5-Band Biquad PCM EQ** (`60Hz`, `230Hz`, `910Hz`, `3.6kHz`, `14kHz`) with 6 presets, multi-track mixer, `LeadingSilenceAudioProcessor`, `SoftNoiseGateAudioProcessor`, `AudioDuckingProcessor`, voiceover recorder, Voice Changer, and fades.
- **On-Device Video Reversal (`VideoReverser`)**: Real reverse-order frame decoding via `MediaMetadataRetriever` and H.264 encoding via `MediaCodec` + `MediaMuxer`.

## Technical Limitations & Verification Notes
- **Build vs. physical device testing**: Compiles cleanly via Gradle (`compile_applet`). Because this cloud container has no Android emulator or ADB access, **real-device runtime testing** across physical Android devices, codecs, notifications, gallery picker providers, and OpenGL drivers has not been performed.
- **Export Pause / Resume**: Media3 `Transformer` does not expose a native mid-encode pause/resume API, so VideoMix provides **Cancel** and **Retry**.
- **Chroma Key & Overlays compositing**: Supports static background image/color replacement and timed static PIP images. Multi-stream *moving video-behind-video* overlays/compositing are **not implemented**.
- **Animated Stickers**: Static crisp vector stickers (`star`, `heart`, `sparkle`, `bolt`) are implemented; Lottie/GIF animated stickers are **not implemented**.
- **Clarity / Sharpness**: Uses subtle contrast-matrix crispening rather than a multi-tap OpenGL convolution sharpening kernel.
- **Reverse clip scope**: Video-only reversed clips capped at `20 s`, max `960 px`, `18 FPS`.
- **Speed ramps**: Export applies each preset's average speed factor uniformly per clip rather than variable frame-by-frame time-warping.
- **Noise reduction**: Uses an adaptive PCM soft noise gate rather than ML/neural voice isolation.