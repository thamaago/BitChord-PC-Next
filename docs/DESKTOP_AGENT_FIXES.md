# Desktop agent audit fixes

13 November 2026. Working-tree follow-up to the Penguji, Arsitek and Desainer UI/UX
source audit. These changes have not been published as a release.

The subsequent [readiness assessment](DESKTOP_READINESS.md) supersedes the build
environment limitations recorded here and documents additional persistence risks.

| Finding | Implementation | Verification |
|---|---|---|
| D01 — whole-file M4A allocation | Production assembly indexes MP4 metadata through RandomAccessFile and copies media with a 64 KiB buffer. Metadata reads are capped at 16 MiB per box; sidx references are bounded by the format's 16-bit count. Unsupported layouts are streamed unchanged. Cancellation is checked during indexing/copying and before final publication. | Byte parity with the previous small-file indexer, explicit sample durations/64-bit decode time, existing-index fallback, cancellation, and a 96 MiB sparse payload under a 64 MiB test heap passed. |
| D02 — completed partial file stuck on HTTP 416 | A 416 finalizes the part only when the strong ETag and advertised total exactly match its stored identity/size. Otherwise metadata is retired and one clean request is made without Range. | Loopback tests passed for a complete part, changed ETag and mismatching total, in addition to the earlier resume tests. |
| D03 — stale download records block another download | Worker preparation checks the recorded file at the point of use. Missing records are removed through the inventory owner and stale local fields are cleared before transfer. Active files and unrelated local music are skipped. The UI refreshes the inventory on window focus and its download button no longer discards clicks based only on cached status. | Real temporary-file deletion, failed inventory persistence, repaired retry metadata, cancellation during file checking, and existing scheduler/queue tests passed. Focus-driven UI refresh remains a manual check. |
| D04 — pointer-only mini-player seek | The mini-player strip uses the shared adjustable range interaction, a playback-position label and focus feedback. Keyboard/accessibility callbacks use the latest seek callback; live/nonseekable media does not become an adjustable control. | Source review; interactive keyboard and screen-reader checks pending. |
| D05 — download errors hidden outside Now Playing | An always-mounted window overlay collects messages and clears them after display. It exposes a polite accessibility live region and does not depend on the full player sheet. | Source review; failed-delete UI scenario pending. |
| D06 — URL characters break developer BAT | JVM properties are written to a UTF-8 Java argument file with Java-level quoting. The BAT passes the argument-file path to Java, so property values are never parsed by cmd.exe. | The actual production launcher-building snippet and argument-quoting function were compiled into a smoke harness. Its generated BAT successfully launched a small JVM verifier from a directory containing spaces and preserved multi-parameter URLs, percent signs, quotes, backslashes and spaces. This was not a launch of BitChord itself. |
| D07 — custom portable launcher needed system Java and could retain build credentials | The release portable ZIP no longer uses the custom launcher. It packages the Compose app image and its bundled Java runtime; shared Last.fm build credentials are no longer injected into launch args. | The ZIP build verifies `BitChord.exe`, runtime DLLs and launch config. The app image itself has a prior GUI smoke; the latest ZIP has not yet been launched after extraction. Release CI also scans launcher config for Last.fm credentials. |

## Tests actually run

**42 isolated desktop tests passed**, using Kotlin 2.3.20, Java 17, coroutines 1.10.2,
JUnit 4.13.2 and the available kotlin-test 2.0.21 adapters. Test execution used
`-Xmx64m`. Actual scheduler, library, HTTP transfer, MP4 assembler/indexer, model,
credential and export/error helper sources were compiled. Minimal DesktopStream and
DesktopAddonStream declarations replaced the unrelated source-resolver dependency
graph in this isolated harness. No remote music provider was contacted.

The existing queue tests now inject a suspended fake transfer into the scheduler;
they no longer enqueue production downloads or touch the user's download directory.
The queue summary helper was moved out of Compose UI so these tests use its actual
implementation without UI dependencies.

The portable smoke test used the launcher-generating source extracted from
`desktopApp/build.gradle.kts`, generated a BAT/argument file, and executed the BAT
with a small verification main class and test values. It does not establish that a
complete Gradle packaging task or a native installer succeeds.

The complete Gradle gate remains unverified: the last attempt stopped at unavailable
Kotlin plugin resolution, and the checked local runtime is Java 17 while the desktop
application requires JDK 21. Compose UI, real audio playback, screen-reader behavior,
installer launch and real-provider manifest playback still require platform testing.

## Before release

Run the complete desktop gate and packaging with JDK 21 and resolved dependencies.
Then verify mini-player seek through keyboard and accessibility actions, error display
while Now Playing is closed, externally moved/deleted downloads without restarting,
and playback/seek in the generated M4A files on supported players. Rebuild the developer
portable archive twice with different test credentials to confirm Gradle invalidation.
