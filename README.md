<p align="center">
  <img src="app/src/main/res/drawable/img_cosmos_cover.jpg" alt="Cosmos IX — Relativistic Astrophysics & 3D Observatory" width="100%" />
</p>

# Cosmos IX — Relativistic Astrophysics & 3D Observatory (Android)

**Cosmos IX** is a native Android **Kotlin + Jetpack Compose + OpenGL ES 3.0** relativistic space simulator, Kerr black hole laboratory, helical solar vortex visualizer, and live Earth-sky observatory featuring an Arabic RTL luxury observatory interface.

> Android checks build a debug APK on pull requests to main or master. Download the **CosmosIX-PR-debug** artifact from the corresponding Actions run. The main branch build uploads **CosmosIX-debug-apk**. Only manual dispatch of the release workflow publishes a GitHub Release.

---

## Key Features

### 1. Solar System (`الفضاء`)
- **High-Precision Ephemeris:** Powered by **CosineKitty Astronomy Engine (`2.1.19`)** implementing **VSOP87** planetary series, **ELP/MPP02** lunar positions, and apparent visual magnitudes.
- **Continuous Render Clock:** Simulation time integrates directly on the OpenGL render thread at full VSync frame rate with stabilized frame deltas, smooth acceleration/braking, touch fling inertia, and zero-lag target-locked camera tracking with quintic `SmootherStep` body-to-body flight.
- **Physically Inspired Planet Rendering:** Procedural and streamed textures, a GGX ocean reflection model, atmospheric Rayleigh/Mie scattering, Earth clouds & glowing city night-lights, Saturn & Uranus rings, Jupiter's Great Red Spot, 5,000-body Keplerian asteroid belt, Einstein spacetime curvature grid, and automatic sunlit 3/4 terminator hero framing.

#### Close-up maps

In **الإعدادات → فائقة**, enable **خرائط 8K عند التقريب** and pause or set 1× speed, then zoom within 3.5 body radii of the selected Earth, Moon, Mercury, Mars, Jupiter or Saturn in Space mode. The optional download uses any network, including cellular. The whole compressed JPEG (up to 24 MiB per map) is cached in Android's evictable cache. Only a camera-facing region up to 2048 × 2048 is decoded for detail. The base image stays underneath for edge blending and offline fallback. See [map credits](ATTRIBUTION.md).

The detail path requires a hardware renderer, a GL texture limit of at least 2048 and a JVM heap limit of at least 256 MiB. The quality badge counts base uploads. 8K describes the source map width. The internal framebuffer adapts to load, up to 2560 pixels on its longest edge in Ultra Space mode on eligible devices.

### 2. Helical Solar Vortex (`الحلزونية`)
- **بانوراما** frames 920 days of orbital history. **نفق** travels along the solar axis in a three-second camera move. Drag to take over, pinch to track the selected body and double-tap to restore automatic framing. Cinema mode has shot, lens, exposure, pause and capture controls.
- Trails use subpixel edge smoothing and premultiplied alpha. Gold ticks on the Sun’s path are 30 simulated days apart. Toggle **وهج خفيف** to switch off the solar halo and bloom here without changing the other scenes.
- The Sun drifts linearly along an illustrative axis. The display uses a 230 km/s speed estimate for telemetry. In the default artistic view the historical solar displacement is scaled to 48% and body sizes are exaggerated. The orbital-distance setting bypasses this extra compression. Neither view integrates the Sun’s Galactic orbit.

### 3. Kerr Black Hole Laboratory (`الثقب الأسود`)
- Fullscreen **OpenGL ES 3.0 geodesic ray-marcher** with volumetric 3D accretion torus, asymmetric Doppler beaming, lensed disk images, optional relativistic polar jets, and precessing **Star S2** rosette orbit.
- Presets for **Sagittarius A\***, **M87\***, and **Cygnus X-1**, interactive spin ($a_*$) and accretion controls, **Dive to Event Horizon** mode, and **Dual Relativistic Clocks** (local ZAMO time vs. distant coordinate time).

At lens strength 1.0 the shader integrates the [Kerr null potentials](https://arxiv.org/abs/1910.12881) in Mino time. It uses inverse radius, a direction vector and tangential angular momentum, with a finite step budget. Other lens strengths are artistic controls. Emission, Doppler shading, jets and S2 are illustrative. The clocks accumulate the [locally non-rotating observer](https://arxiv.org/abs/1505.02714) lapse at each camera position. No spacecraft velocity correction is applied. Escape speed refers to a radial launch with zero angular momentum and unit specific energy.

### 4. Live Earth Sky Observatory (`سماؤك الآن`)
- Topocentric horizon coordinates with atmospheric refraction (`Refraction.Normal`) and aberration via Astronomy Engine for 12 global & Middle Eastern cities.
- Renders real **Moon phase & illumination** oriented to the Sun, 5 naked-eye planets, 40 Hipparcos bright stars with Arabic names, 8 constellations, animated meteors, mountain/city horizon panorama, live weather cloud cover (Open-Meteo), gyroscope sky-pointing, live azimuth compass, and local sunrise/sunset times.

### Night planner and saved observations
- Open **مرصد الليلة** to plan one of seven nights in any catalog city. The timeline runs from 15:00 to 09:00 local time across daylight-saving changes. Before 09:00 the first night starts on the previous date.
- Tap or drag the altitude chart to inspect 10-minute samples for the Moon and five planets. The suggested time is the highest upcoming sample with altitude ≥10° and solar altitude ≤−6°. This is a planning heuristic. It does not predict visibility, account for buildings or estimate sky brightness. Earlier samples remain available for simulation.
- Save a sample locally, open the paused sky aligned with its azimuth and elevation, or open a calendar draft for review. No calendar permission or background reminders are requested. Pinch to vary vertical field of view from 12° to 80°. Moon and planet discs in the sky are exaggerated for legibility.
- **سماؤك الآن** synchronizes to the device clock. Cloud overlays require valid recent current weather near the displayed time. No live weather is inferred from fallback data.

### Guided voyage
- **رحلة 60 ث** plays five camera moves in the live engine. Each 12-second chapter has a caption, seek target and pause/replay controls. The camera and simulation are separate from the interactive session. Leaving the player restores the interactive camera.
- The Android checks exercise planner calculations, saved appointments, time controls and navigation. The observatory preview artifact is a native Robolectric render of the Compose planner with the GL surface disabled.

### 5. Milky Way 3D (`درب التبانة`)
- 3D volumetric barred-spiral galactic core disc, multi-arm starfield, and pulsing Solar System location beacon.

### Audio, Cinema & Performance Architecture
- **Linear HDR Range Scaling Bloom:** Works cleanly on both `RGBA16F` hardware GPUs and `RGBA8` emulated/virtualized GPUs with scaled radiance on RGBA8.
- **Adaptive Resolution Governor:** Dynamically tunes internal render scale and shader step budgets on software GPUs to prevent EGL fence stalls.
- **8D Spatial Audio Engine:** Synthesized procedural ambient soundscape reacting to camera yaw and black hole proximity.
- **Cinema Mode** includes a thirds grid and a clean surface capture button. In Space mode, pause time and orbit the planet. Cycle the vertical field of view (48°, 30°, 65°) in Space and the black hole lab. The 8K indicator appears only when the requested detail tile is on the GPU. PNG resolution follows the surface size.

---

## Tech Stack

| Layer | Technology |
| :--- | :--- |
| Language | Kotlin (`2.4.21`) |
| UI Framework | Jetpack Compose + Material 3 (RTL Arabic) |
| 3D Graphics | OpenGL ES 3.0 (`GLSurfaceView`, custom GLSL ES 3.00 shaders) |
| Ephemeris & Astronomy | `com.github.cosinekitty:astronomy:2.1.19` (via JitPack) |
| Persistence & Networking | Jetpack DataStore Preferences, OkHttp (Open-Meteo weather & textures) |
| Concurrency | Kotlin Coroutines & `StateFlow` |
| Testing | JUnit 4 + Robolectric (`4.16.1`) + Compose UI Test |
| Android SDK | `minSdk = 24`, `targetSdk = 36`, `compileSdk = 36.1`, Java 11 |

---

## Project Structure

```text
├── app/src/main/java/com/example/
│   ├── MainActivity.kt                  # Edge-to-edge activity host
│   ├── audio/SpatialAudio8DEngine.kt    # Procedural 8D spatial audio
│   ├── data/                            # Preferences, Open-Meteo weather, texture & snapshot loaders
│   ├── domain/
│   │   ├── AstrophysicsEngine.kt        # VSOP87/ELP-MPP02/NOVAS & Kerr GR engine
│   │   └── CosmosModels.kt              # Immutable UI & telemetry state models
│   ├── engine/
│   │   ├── CosmosGlRenderer.kt          # 60/120 FPS OpenGL ES 3.0 renderer
│   │   ├── CosmosGlSurfaceView.kt       # Touch/pinch/double-tap GL viewport
│   │   ├── HelicalTrailCache.kt         # Sliding-window C0-continuous helical ribbon cache
│   │   ├── HdrBloomPipeline.kt          # Dual-pass Linear HDR Bloom & ACES tonemapper
│   │   ├── GlGeometry.kt & GlUtils.kt   # Procedural VAO meshes & GL helpers
│   │   └── ShaderPrograms.kt / VortexAndSkyShaders.kt
│   ├── sensors/SkyGyroscopeController.kt
│   ├── ui/                              # Compose screens, HUD cards, drawers & theme
│   └── viewmodel/CosmosViewModel.kt     # Lifecycle-aware MVVM state controller
└── app/src/test/java/com/example/
    ├── AstrophysicsEngineTest.kt        # Ephemeris, Kerr GR & 60 FPS trail continuity tests
    └── ExampleRobolectricTest.kt        # Compose UI mode switching & repository tests
```

---

## Getting Started

### Prerequisites
- **Android Studio** (Meerkat / Narwhal or newer with AGP 9.x support)
- **JDK 21 and Gradle 9.3.1** (matching CI)
- **Android SDK 36.1** (and Android device/emulator supporting **OpenGL ES 3.0**)
- Internet access on first build to fetch Gradle dependencies (including JitPack for `astronomy:2.1.19`).

### Build & Run Locally
1. Clone the repository:
   ```bash
   git clone https://github.com/alaabd113/cawacb.git
   cd cawacb
   ```
2. Open the folder in **Android Studio** and allow Gradle sync to complete.
3. Select an Android device or emulator (API 24+, OpenGL ES 3.0) and click **Run**, or build via CLI:
   ```bash
   gradle :app:assembleDebug
   ```
   The debug build expects a local debug.keystore at the project root. See the keytool command in .github/workflows/check-android.yml.

### Run Unit & UI Tests (JVM / Robolectric — No Emulator Required)
```bash
gradle :app:testDebugUnitTest
```
Covers Kerr general relativity metrics, VSOP87 planetary radii, lunar phase/sunrise-sunset calculations, 60 FPS `HelicalTrailCache` continuity, Open-Meteo JSON parsing, and Compose mode-switching CUJs.

---

### Shader regression check
On Linux with Python 3 and Mesa EGL/GLES libraries, run `python3 tools/check_shaders.py`. This links every program used by the renderer, compares the shadow against the Schwarzschild critical angle at three step budgets, and checks spin asymmetry and disk emission. It does not measure phone performance.

## Secrets & Signing Note
- No API keys are required to build or run **Cosmos IX** (weather uses the keyless Open-Meteo public API, and all astronomy math runs locally on-device).
- `.env`, `local.properties`, `debug.keystore`, and `*.jks` release keystores are excluded via `.gitignore` so private credentials are never committed.

---

## License
Specify your preferred license (e.g., MIT or Apache 2.0) in a `LICENSE` file before public distribution.
