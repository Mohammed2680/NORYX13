# VideoMix — Pro Mobile Video & Audio Studio

A native Android video and audio editing studio built with **Kotlin**, **Jetpack Compose**, **Material 3**, and **Media3 Transformer**, designed with full Arabic (RTL) and English (LTR) support and 100% on-device local processing.

## Key Features

### Synchronized Multi-Track Studio Editor
- **Synchronized timeline** with shared horizontal scroll, clickable time ruler (`tap-to-seek`), proportional clip widths, zoom controls (`0.6×–3.0×`), trim handles, **split at playhead**, **duplicate clip**, reorder, and **freeze frame** capture (still PNG clip via Media3 `setImageDurationMs`).
- **Independent visual tracks**: Video track (with golden **keyframe diamond markers**, `RAMP` badges, and per-boundary transition connectors), Text & Captions track (tap block to jump), PIP Image Overlay track, and **draggable Audio Track lanes** displaying real extracted PCM waveforms (`MediaExtractor` + `MediaCodec`), mute toggles, and horizontal offset dragging.
- **Frame-by-frame preview transport** (`-1s`, `-1f`, Play/Pause, `+1f`, `+1s`, live scrubber, speed badge) with **live keyframe transform preview** (`graphicsLayer`).

### Advanced Audio Studio
- **Independent multi-track mixer**: Add multiple external audio files (`OpenDocument`) and recorded AAC voiceovers (`MediaRecorder` with runtime `RECORD_AUDIO` permission); per-track volume, speed, fade-in/out, mute, offset readout, and delete.
- **3-Band Biquad EQ**: Real PCM 16-bit biquad filtering at `120 Hz` (Low shelf), `1 kHz` (Mid peak), and `8 kHz` (High shelf), `-12..+12 dB`.
- **Noise Reduction**: Adaptive PCM **soft noise gate** (`SoftNoiseGateAudioProcessor`) to attenuate quiet background hiss on original audio and voiceovers.
- **Auto Audio Ducking**: Smooth gain reduction (`AudioDuckingProcessor`) on music tracks during voiceover time windows.
- **Voice Changer & Master Fades**: Pitch/tone presets powered by `SonicAudioProcessor` and custom PCM `FadeAudioProcessor`.

### Keyframes, Speed Ramping, Effects & Subtitles
- **GPU Keyframe Animations**: Per-clip position (`X`/`Y`), scale, and rotation keyframes with smoothstep easing rendered in preview and on export via `MatrixTransformation`.
- **Speed Ramp Presets**: `Uniform`, `Montage`, `Hero Slow-Mo`, `Bullet`, and `Jump Cut`.
- **Color & Visual Effects**: Color presets and sliders (Brightness, Contrast, Saturation, Temperature, Tint, Highlights, Shadows); Blur modes (`Full frame`, `Blurred canvas`, draggable `Selected region`); Effects (`Glitch`, `VHS`, `Film Grain`, `Vignette`, `Glow`, `Shake`, `Zoom`, `RGB Split`, `Pixelate`, `Mirror`, `Fade`).
- **Overlays & SRT Subtitles**: Styled text (`Pill`, `Outline`, `Lower Third`, `Minimal`), bundled fonts (`Tajawal`, `Cairo`, `Amiri`), stickers, **PIP image overlay** via zero-permission `PickVisualMedia`, **animated captions** (`None`, `Fade in`, `Slide up`, `Pop`), and **`.srt` subtitle import & export** (`OpenDocument` / `CreateDocument`).

### Export Engine & Capability Probing
- Real `MediaCodecList` probing for `H.264` / `H.265` encoder names, **`HW` / `SW` hardware-acceleration status**, max resolution (`480p`, `720p`, `1080p`, `2K`, `4K`), and max FPS (`24`, `30`, `60 FPS`).
- Quality presets (`Master`, `High`, `Balanced`, `Compact`), custom bitrate slider (`1–35 Mbps`), live estimated file size, export progress, and cancellation/cleanup.

### Quick Tools & Hub
- **Video & Audio Tools**: Trim, Split, Merge, Speed (`0.25×–4.0×`), Crop & Rotate/Flip, Compress, Extract Audio (`.m4a` AAC), Mute, Replace Audio, Voice Changer.
- **3-Tab Hub**: **Studio**, **Tools**, and **Projects** (active draft auto-save/resume, archived draft history with duplicate/delete, recent exports with play/share/rename/delete).

## Technical Limitations & Verification Notes
- **Build vs. device testing**: This project compiles cleanly via Gradle (`compile_applet`), but has **not** been tested on a physical Android device or emulator inside this cloud build container.
- **Audio track offset on export**: Track `offsetMs` positions audio bars visually and drives ducking windows, and trims the tail duration; leading silence-padding for mid-timeline starts is not yet implemented inside Media3 export sequences.
- **Speed ramps**: Export applies each preset's average speed factor (`speedRamp.averageFactor()`) uniformly per clip rather than variable frame-by-frame time-warping.
- **Noise reduction**: Uses a real PCM adaptive soft noise gate (hiss attenuation), not neural/ML voice isolation.
- **Intentionally omitted features**: Reverse video playback, optical video stabilization, and green screen/chroma key are omitted rather than simulated.