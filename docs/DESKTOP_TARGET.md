# Desktop target audit

13 November 2026. Scope: this fork's working tree, including earlier uncommitted
reliability fixes. Targeting desktop does not establish release readiness.
See [DESKTOP_READINESS.md](DESKTOP_READINESS.md) for the subsequent JDK 21 build
attempts, actual module test results and remaining data-reliability findings.

## Active product and build

BitChord is a native JVM desktop application for Windows, macOS and Linux. Windows
x64 is the primary download promoted by the README. Linux packages target x86_64;
macOS packaging selects Intel or Apple Silicon natives from the build host.

The Gradle project graph contains exactly `:desktopApp`, `:shared` and `:sharedUi`.
The shared modules retain Kotlin Multiplatform's source layout but configure only
their JVM target. Android SDK environment variables and `local.properties` do not
change that graph. Android Gradle plugins, R8 and APK jobs have been removed from
the active build. CI runs the desktop test/package paths on all three operating
systems, plus the Go backend tests.

`app/` and the shared modules' `androidMain/` directories remain upstream reference
source. They are not compiled, tested or packaged as an Android app by this fork.
Desktop resource processing still reads the ONNX models from `app/src/main/assets`;
this is a build-time asset source, not an Android runtime or SDK dependency. Earlier
Android restore-journal work is retained there and is not a desktop backup feature.

## Evidence from the application

| Area | Desktop implementation | Limit |
|---|---|---|
| Entry and runtime | `desktopApp/.../Main.kt` installs DesktopPlayerHost and DesktopAppUiHost, then starts a Compose desktop application. The desktop Gradle module targets Java 21. | A complete application build has not passed locally. |
| Window | An initially 1220 × 780 dp window is resizable, with a 900 × 600 dp minimum and DPI-aware AWT sizing. Native frame/backdrop adapters handle platform behavior. | Resizing, multi-monitor movement and display scaling need runtime checks. |
| Input | DesktopApp provides keyboard shortcuts; quick search handles keyboard navigation. Shared custom sliders expose focus, range semantics and keyboard changes. | Screen-reader and full keyboard-only navigation checks are pending. |
| Background use | Window visibility and platform tray implementations support hiding and restoring the application. | Tray and exit behavior need checks on each OS. |
| Playback | Desktop adapters supply FFmpeg decoding, native audio analysis, JavaFX stream helpers and platform media integrations. | Actual audio-device switching and packaged native loading remain unverified locally. |
| Files and data | Desktop persistence uses the OS user profile; local scanning uses filesystem paths and Swing folder selection. Downloads live under the user's Music folder. | The portable release ZIP still stores data in the user profile. |
| Distribution | Compose packaging defines Windows EXE/MSI, macOS DMG/PKG and Linux DEB/RPM; the release workflow also prepares a Linux AppImage. | Installer creation and launch must be validated on their respective hosts. |

`androidx.compose` and `androidx.lifecycle` imports in shared UI are multiplatform
library APIs; their names alone do not imply an Android runtime. A source scan found
no direct `import android.` in the configured desktop/common/JVM source directories.

## Changes made in this audit

- Made the project graph deterministic instead of auto-including `:app` when an SDK
  happens to be installed.
- Removed Android targets and Android-only dependencies from the shared build scripts.
- Removed root Android plugins, the R8 override and obsolete Android Gradle properties.
- Removed Android APK checks and the signing/upload workflow. Desktop CI and release
  tests now call `verifyDesktopTarget`, which rejects Android projects/plugins.
- Updated README and DESKTOP instructions to describe the configured desktop product,
  distinguish reference source, and clarify release versus developer portable archives.

## Verification and release checks

The subsequent three-agent source audit identified seven P2 issues in downloads,
desktop interactions and developer portable packaging. Their implementations and
verification results are recorded in [DESKTOP_AGENT_FIXES.md](DESKTOP_AGENT_FIXES.md),
including 42 passing isolated desktop tests and a generated-BAT smoke test. This
follow-up supersedes the earlier isolated-test count below.

The real `settings.gradle.kts` was evaluated with ANDROID_HOME pointing to an installed
SDK. A temporary init script asserted the three-project graph and substituted empty
build scripts to isolate settings from uncached compiler plugins. Gradle `projects`
passed and listed only desktopApp, shared and sharedUi. This proves settings selection,
not full build-script configuration or compilation.

Eighteen isolated desktop regression tests passed, compiling the actual scheduler,
HTTP transfer, download inventory/metadata, credential repository and export/error
helpers with Kotlin 2.3.20, Java 17 and coroutines 1.10.2. These tests do not compile
Compose UI or validate the Java 21 desktop package.

Full offline Gradle configuration was attempted. It stopped resolving the Kotlin
Multiplatform 2.3.20 plugin from the local cache, before compilation. The checked Java
installation is version 17; the desktop build requires 21. These are unresolved local
verification limits. The new `verifyDesktopTarget` task is wired into CI but has not
executed in the complete local build.

Before release, run with JDK 21 and accessible dependency repositories:

```bash
./gradlew verifyDesktopTarget :shared:jvmTest :sharedUi:jvmTest :desktopApp:test
./gradlew :desktopApp:createDistributable
```

Then launch the packaged application and verify keyboard navigation, seek/volume,
window resizing at different DPI scales, tray restore/exit, audio output changes,
credential persistence and offline playback. Native installers should be checked on
each target OS. These checks remain necessary before claiming desktop release readiness.
