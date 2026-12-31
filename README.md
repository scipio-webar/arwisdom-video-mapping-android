# ARWISDOM Video Mapping (Android)

Native Android projection mapping authoring app built with **Kotlin**, **Jetpack Compose**, **OpenGL ES 3.0**, and **AndroidX Media3 ExoPlayer**—handling up to **Full HD (1080p) `.mp4` and `.avi`** videos with zero-copy GPU texture warping.

## Key Features
- **HD Video Playback (`.mp4` & `.avi`)**: Powered by AndroidX Media3 ExoPlayer (`Mp4Extractor` + `AviExtractor`) outputting directly to OpenGL ES `GL_TEXTURE_EXTERNAL_OES` via `SurfaceTexture`, capped cleanly at 1920×1080 @ 60fps for smooth multi-surface mapping.
- **Exact Perspective-Correct Warping**: Real-time 3×3 inverse homography in GLSL for **Quad** and **Circle/Ellipse** surfaces, plus **2×2 to 4×4 Mesh Grid** warping for curved surfaces, **Triangles**, and ear-clipped **Blackout Mask** polygons.
- **Built-in GPU Shaders**: Includes *Calibration Grid*, *Facade Beams*, and *Liquid Aurora* procedural shaders out of the box.
- **Live Touch Authoring**: Drag corners to warp, drag surfaces to move, magnetic vertex/edge snapping, precision nudge pad, edge feathering (Top/Right/Bottom/Left), Normal/Additive blending, UV flip/rotate, brightness/contrast, and JSON project save/load.
- **HDMI / USB-C Projector Output**: Automatically detects connected external displays via `DisplayManager.DISPLAY_CATEGORY_PRESENTATION` and projects clean, chrome-free mapped output on the projector while you warp live on your Android phone/tablet.

## Build
```bash
./gradlew testDebugUnitTest assembleDebug
```
The compiled debug APK is generated at `app/build/outputs/apk/debug/app-debug.apk`.
