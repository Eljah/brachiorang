# BrachiOrang
**A household quest beneath the shell of a hollow world.** Java + LibGDX, Maven.

A family of orangutans lives in the ruins of an older civilization, in an imaginary
mountain district inspired by post-Soviet Georgia. Gravity points toward the sun
inside the planet and light comes from below. Residents hang from rails, ceilings,
and cable cars. No violence or combat: the challenge is maintaining ordinary life.

## Play
- Web / Quest WebXR: https://eljah.github.io/brachiorang/ (after Pages deploy).
- Desktop: `mvn clean package`, then
  `java -jar desktop/target/brachiorang-desktop-0.1.0-SNAPSHOT.jar`.
- Desktop artifact: `desktop/target/brachiorang-desktop-0.1.0-SNAPSHOT.jar`.
- Android: `mvn -Pandroid package` with JDK 17, Android SDK 34 / build-tools 34.0.0,
  zip/unzip installed. Debug APK: `android/target/BrachiOrang-debug.apk`.
- Web: `mvn -Pweb package`; serve `web/target/site` with an HTTP server, HTTPS for XR.
- iOS: macOS with Xcode and signing credentials, `mvn -Pios install` then from
  `ios`: `mvn robovm:iphone-sim` or `mvn robovm:create-ipa`.
- Generate actual CC0 character assets first: `bash tools/fetch-models.sh` (Blender 4.x).
  Without these assets, the game uses procedural articulated characters.

## Controls
| Action | Desktop / mobile tap | WebXR (Quest touch controllers) |
|---|---|---|
| Reach / grip left and right | Q / E | left/right side grip, toggle |
| Release both | Space | toggle both grips off |
| Walk on a floor | W / tap WALK | gentle rhythmic head-height change |
| Left/right foot item | Z / X | left/right index trigger |
| Look | arrows / drag | head pose |
| Board nearby transport | T | grip the vehicle handles |
| Camera | V | stereo head pose |
| Restart | R | thumbstick click |

Gold means a reachable grip or active task marker, mint means attached. Foot cargo
is independent. The tutorial gates the ten missions: feed and rock baby, laundry,
firewood, pension and landline bill, apricots, pomegranate juice, distant bread via
cablecar, water and railing repair. Every task uses a pickup and delivery location.
The training room has a floor; the outside gaps do not. Falling into the light ends
the attempt (respawn at the last checkpoint).

## Build and scope
`core` contains one shared physics, mission and LibGDX rendering implementation.
`desktop` uses LWJGL3; `web` uses GWT with a narrow JS bridge for WebXR, not a
separate JavaScript game. Android uses the Android backend and SDK packaging invoked
by Maven. iOS uses RoboVM. Native Quest OpenXR APK is not implemented: the
immersive version is through Quest Browser. The normal Android APK is flat only.

This is a first playable vertical slice rather than a finished art production.
The local world is a tangent patch of a hollow sphere with radial gravity; the
entire spherical planet is not built. The character meshes have 18-bone initial
auto rigs; the player uses an analytic two-segment articulated proxy. Skin weights
still need artist validation. Environment and furnishings use stylized geometry.
The moving cablecar, rail trolley and floorless lift work as moving grips; detailed vehicles/rooms are
planned in docs rather than claimed complete. Missions use simple interaction
states, not bespoke simulations of feeding, juicing, etc.

See [game design](docs/DESIGN.md), [asset provenance](core/assets/models/README.md)
and [Actions](https://github.com/Eljah/brachiorang/actions) for builds and their status.
