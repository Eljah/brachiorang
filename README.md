# BrachiOrang
**A household quest beneath the shell of a hollow world.** Java + LibGDX, Maven.

A family of orangutans lives in the ruins of an older civilization, in an imaginary
mountain district inspired by post-Soviet Georgia. Gravity points toward the sun
inside the planet and light comes from below. Residents hang from rails, ceilings,
and cable cars. No violence or combat: the challenge is maintaining ordinary life.

## Play
- Web / Quest WebXR: https://eljah.github.io/brachiorang/ (GitHub Pages).
- Desktop: `mvn clean package`, then
  `java -jar desktop/target/brachiorang-desktop-0.1.0-SNAPSHOT.jar`.
- Desktop artifact: `desktop/target/brachiorang-desktop-0.1.0-SNAPSHOT.jar`.
- Android: `mvn -Pandroid package` with JDK 17, Android SDK 34 / build-tools 34.0.0,
  zip/unzip installed. Debug APK: `android/target/BrachiOrang-debug.apk`.
- Quest 2 native (experimental): `mvn -Pquest -pl android -am clean package` with Android SDK 34 and NDK 27.2.12479018. Sideload `android/target/BrachiOrang-Quest2-debug.apk` using ADB.
- Web: `mvn -Pweb package`; serve `web/target/site` with an HTTP server, HTTPS for XR.
- iOS: macOS with Xcode and signing credentials, `mvn -Pios install` then from
  `ios`: `mvn robovm:iphone-sim` or `mvn robovm:create-ipa`.
- Generate actual CC0 character assets first: `bash tools/fetch-models.sh` (Blender 4.x).
  Without these assets, the game uses procedural articulated characters.

## Controls
| Action | Desktop / mobile tap | WebXR (Quest touch controllers) |
|---|---|---|
| Reach / grip left and right | Q / E | hold left/right index trigger or side grip |
| Release both | Space | release both hand buttons |
| Walk on a floor | W / tap WALK | gentle rhythmic head-height change |
| Left/right foot item | Z / X | X (left) / A (right) |
| Look | arrows / drag | head pose |
| Board nearby transport | T | grip the vehicle handles |
| Camera | V | stereo head pose |
| Restart | R | thumbstick click |

Gold means a nearby grip or active task marker, mint means attached. In XR, a bright orange (left) or blue (right) marker identifies the precise candidate for that hand; the HUD shows the tracked grip button and attachment state. Hold the index trigger or side squeeze while approaching; keep the rear grip held while extending the free hand. Its virtual wrist follows the change in separation between the two controllers, and the torso moves to the midpoint of the virtual wrists (1.4 m below, with floor clearance). Once the front hand catches, release the rear; both wrists remain fixed while both buttons are held. This is a geometric solver, not a delayed pulling spring. Spawn support stays until the first physical grip catches. If either controller goes out of optical view, the visible controller still contributes its motion to the span; the missing controller's last pose stays fixed in tracking space and its button input is processed if available. The virtual wrist remains visible whenever it lies in the eye frustum. It cannot catch a new grip until tracked again. On recovery the span converges smoothly to the calibrated two-hand separation. The head is calibrated at first contact, follows the body midpoint, and the HUD gives each wrist's projection direction (e.g. LOOK DOWN or BEHIND). Orange/blue wrist markers identify free hands. Quest WebXR pulses the controller on attachment when haptics are available. Foot cargo
is independent. The tutorial gates the ten missions: feed and rock baby, laundry,
firewood, pension and landline bill, apricots, pomegranate juice, distant bread via
cablecar, water and railing repair. Every task uses a pickup and delivery location; feeding, paying the bill, heating, juicing and repair additionally require repeated foot interactions. The baby responds to rocking, the stove heats and cools, and other chores alter household state.
The training room has a floor; the outside gaps do not. Falling into the light ends
the attempt (respawn at the last checkpoint).

## Build and scope
`core` contains one shared physics, mission and LibGDX rendering implementation.
`desktop` uses LWJGL3; `web` uses GWT with a narrow JS bridge for WebXR, not a
separate JavaScript game. Android uses the Android backend and SDK packaging invoked
by Maven. iOS uses RoboVM. The experimental native Quest APK uses the Khronos OpenXR Android loader and a small JNI/C platform bridge for session management, stereo rendering and Touch controllers. Its game logic and rendering are the same Java/LibGDX core as WebXR. The normal Android APK is flat only. Native OpenXR requires verification on a real headset; iOS requires macOS/Xcode and device signing for installation.

This is a first playable vertical slice rather than a finished art production.
The world simulation uses a local spherical chart, mapped into the actual inside of a globe at render time, with the star at its center and distant settlements on the shell. One district is playable; the full planet is not traversable. The CC0 meshes have 18-bone auto rigs with two-segment skeletal IK for the third-person player and infant clinging pose; first-person views use articulated arm and leg proxies to keep the camera unobstructed. Dark clothing is a separate material region, not a tailored garment. Skin weights still need artist validation. Environment and furnishings use stylized worn concrete geometry. Cablecar, rail trolley and floorless lift have moving grips. Non-XR hanging physics is a compliant mass/arm constraint approximation; XR uses the independent fixed-anchor wrist-midpoint solver. Neither is a complete rigid-body skeleton. Missions use stateful interactions rather than detailed object physics.

### Reproducible XR rehearsal without a headset
Open [XR rehearsal](https://eljah.github.io/brachiorang/?xrtest=1) (normal),
[free hand temporarily occluded](https://eljah.github.io/brachiorang/?xrtest=1&occlusion=free)
or [rear hand temporarily occluded](https://eljah.github.io/brachiorang/?xrtest=1&occlusion=rear).
The actual LibGDX scene and XR eye matrix render a repeating, continuous
two-controller sequence; the right wrist catches, both arms spread, the left
catches, the right releases and moves forward. The scene uses an approximate
90-degree vertical field of view, not the user's measured Quest optics.
Up/Down adjust simulated head pitch, R restarts. Add `&pitch=80` to
observe how a forward palm can leave the view of a player looking up.
The same trace is used in the Maven regression tests. Desktop launcher:
`--xrtest`.

Downloads: https://eljah.github.io/brachiorang/downloads/ . GitHub Actions builds and checks desktop, WebGL, Android, native Quest and iOS Java compilation; the macOS workflow separately attempts an unsigned IPA.

See [game design](docs/DESIGN.md), [asset provenance](core/assets/models/README.md)
and [Actions](https://github.com/Eljah/brachiorang/actions) for builds and their status.

### Browser compatibility
The Pages URL opens the actual game. WebGL 2 or WebGL 1 is selected automatically. If graphics acceleration is unavailable, a Canvas2D side-view renderer takes over using the same Java World, missions, transport and controls. The compatibility link also forces this mode; VR remains available only in the WebGL build.
