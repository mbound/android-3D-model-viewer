# Architecture navigation preview 0.1

This development branch pins the customized engine. The original viewer can remain installed because this build uses a different application ID.

## Build
Use JDK 21, Android SDK 36, Build Tools 35.0.0, NDK 27.0.12077973 and CMake 3.22.1.
```sh
git clone --branch architecture/navigation-v0.1 --recurse-submodules https://github.com/mbound/android-3D-model-viewer.git
cd android-3D-model-viewer
./gradlew :engine:testDebugUnitTest :app:assembleDebug
```
APK: app/build/outputs/apk/debug/app-debug.apk (debug-signed, not production release).

## Navigation
- Orbit: drag one finger to orbit; two fingers pan; pinch to zoom; twist to roll about the viewing axis.
- Orthographic/isometric: one finger changes discrete views; two fingers pan, pinch or roll. A discrete view change resets roll intentionally.
- Combined two-finger gestures are supported. Lifting a finger ends the two-finger gesture without initiating an accidental orbit.
- Walk/first-person retains a level horizon and existing walk/fly controls. New elevation, configurable world-axis rotation and model-unit settings are not implemented in this preview.

## Device acceptance checklist
- Open a model and pan across the viewport; release both fingers and confirm the pose stays unchanged.
- Pan, then orbit and zoom; verify the new pivot does not jump back.
- Test pan with an object selected.
- Twist both ways through 90 degrees; check that a 179/-179-degree seam does not create a full revolution.
- Test two-finger combined pan/pinch/twist and both finger release orders.
- Repeat in portrait and landscape, orthographic and isometric, using metre and millimetre exports.
- Verify first-person, scene load, reset, object selection and model import remain functional.
- Test APK installation alongside the original viewer.

These are acceptance tests, not claims that they have already passed on a physical Android device.

## Component visibility preview 0.2
Open Components / layers from the viewer toolbar or overflow menu. Tap a group or component to toggle it; long-press to isolate; use Show all to clear the user filter. Search matches imported names and parent-node paths. A group row controls the entire group, even when search filters its displayed members. Visibility changes are session-local, leave source geometry untouched, and do not reframe the camera. Native CAD layers only appear as separate entries when the importer/export preserves corresponding mesh or node boundaries. A merged single mesh cannot be subdivided here. Parent-bound meshes respect parent visibility. Debug builds may have different signing keys between CI runs; uninstall the previous custom preview if Android rejects an update.

## Architectural layer preview 0.3
The outermost named LAYER_* ancestor owns all renderable descendant meshes, even across nested subgroups or when the layer node itself has geometry. The default list shows layer/group rows; Show individual components expands the mesh rows. Search matches the original GLB path and the readable name. Tap a layer row to toggle all members; long press to isolate. Partial visibility is indicated by the visible/total count. Duplicate layer names on distinct nodes remain independent. No change to the engine or camera implementation is required. Layer tests are included in the app unit tests.
