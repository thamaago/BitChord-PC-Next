# Reliability changes

8 November 2026. Follow-up to the source review of commit
`8f03de8f75ae00f0f29c07218be61f8b84375cd7`. These are working-tree changes;
they have not been published as a release.

**Desktop scope update — 13 November 2026.** This fork now configures only the
desktop application and shared JVM modules. Android changes and tests below describe
earlier work in the retained `app/` source tree; they are outside the active build and
release gate. Current desktop scope is documented in [DESKTOP_TARGET.md](DESKTOP_TARGET.md).
The seven-finding desktop agent follow-up and its latest checks are documented in
[DESKTOP_AGENT_FIXES.md](DESKTOP_AGENT_FIXES.md).
The later [desktop readiness assessment](DESKTOP_READINESS.md) records actual JDK 21
build results, desktop persistence/backup recovery fixes and remaining runtime validation limits.

## What changed

| Review item | Change | Verification |
|---|---|---|
| R01 — membership revocation | Leave closes the socket; frames check current membership and connection ownership. Control actions also reject removed members. Membership is checked again after a WebSocket upgrade. | Backend regression tests passed. |
| R02 — invalid restore | App/schema/payload fields must be present. Months, duplicate buckets and preference values are validated before writes. Listening data is staged before swapping directories; write failures propagate. A settings failure triggers rollback of both stores. | Parser regression tests added; Android execution pending. |
| R03 — stale download snapshots | Android state updates, snapshot capture and preference writes share the same lock. | Source review; Android concurrency test still needed. |
| R04 — filename collisions | Both clients add a SHA-256 identity suffix to filenames. Android filesystem transfers get private temporary files. | Android naming regression updated; full platform transfer test pending. |
| R05/R09 — desktop worker lifecycle | Each transfer has its own Job. Scheduler state and worker retirement share one lock; callbacks check attempt ownership. | Three isolated scheduler tests passed. |
| R06 — reconnect marked offline | Disconnect only marks the member offline if it detached the current socket; attach/status updates share the party lock. | Backend reconnect regression passed. |
| R07 — Android cancel/retry | A cancelled ID remains reserved until its worker joins. Job attachment is lazy; cleanup checks Job identity. A retry during cancellation is ignored until the previous attempt finishes. | Source review; Android worker/service execution pending. |
| R08 — unsafe resume | Resume requires the same URL, headers, quality, format and strong ETag. Requests use If-Range; replies must match the requested range and validator. Known final lengths are checked. Same-track attempts are serialized. | Three isolated local HTTP tests passed. |
| R10 — offline hash collisions | Each HLS/DASH attempt gets a new private directory with SHA-256 identity and a unique attempt suffix. Starting or failing a retry does not remove an earlier package. | Isolated filesystem regression passed, including JVM-colliding IDs. |
| R11 — cross-build dependencies | sharedUi honors `bitchord.target` when choosing the Windows Compose version, matching desktopApp. | Source review; resolved dependency graph and packaged Windows smoke test pending. |
| R12 — null negative cache | Video lookup caches an explicit Optional.empty instead of inserting null into ConcurrentHashMap. | Source review; repository/network integration test pending. |
| R13 — shared UI checks | Check and release workflows explicitly run `:sharedUi:jvmTest`. | Workflow/build-script review; full Gradle gate pending. |
| R14 — plaintext credential fallback | Windows uses DPAPI; Linux uses Secret Service. Google cookies and Last.fm/ListenBrainz credentials migrate out of plaintext preferences when read. If the vault cannot store a credential, it stays in memory for this launch. | Source review; OS-vault migration tests pending. |

## Comparative-review follow-up

The following changes address the twelve findings from the subsequent comparative
review. Verification below distinguishes isolated regression tests from platform tests.

| Review item | Change | Verification |
|---|---|---|
| B01 — stale statistics after restore | A publication barrier serializes file replacement, rejects snapshots from an earlier restore epoch and rejects out-of-order writes. Export waits for already registered writes, including when the dirty flag is clear. | Four barrier tests passed; Android integration pending. |
| B02 — concurrent download records during settings restore | Restore edits only settings-owned keys; it never clears or rewrites device-local download records or secrets. | Source review; Android SharedPreferences concurrency test pending. |
| B03 — invalid restored settings | Known preference types are checked before publication. Playback speed must be positive and finite, and repeat mode must be supported. | Two policy tests passed; backup-parser integration tests added but not executed. |
| B04/B05 — incomplete desktop download inventory | A single inventory owner persists successful downloads before sending completion notifications. The 200-track truncation and UI collector as persistence owner are removed. Slow persistence runs outside the scheduler lock. | Inventory and scheduler tests passed, including 250 completions without a notification subscriber, failed writes and slow persistence. |
| B06 — source URLs in desktop backups | Export excludes source configurations, encrypted source chunks and module index URLs, as well as credential keys. | Export-policy regression passed. |
| B07 — old credentials returning after logout | A durable tombstone is written before vault mutation. Failed deletion or replacement cannot reload an older credential after restart. | Three injected-vault tests passed; real OS-vault tests pending. |
| B08 — identity suffixes shown as titles | Local-library scans match normalized file paths against saved metadata. Unrelated local filenames retain their existing parser behavior. | Metadata regression passed. |
| B09 — unexplained session-only sign-in | Account and scrobbling dialogs show a notice when secure storage is unavailable or a credential could only be kept in memory. | Source review; platform UI test pending. |
| B10 — inaccessible custom sliders | Seek and volume controls expose range semantics, focus and arrow/Page/Home/End keyboard actions. | Source review; keyboard and screen-reader checks pending. |
| B11 — desktop appearance preferences ignored | The shared player reads desktop reduced-animation and reduced-blur flows. Slider sheen honors reduced animation; Settings exposes the animation preference. | Source review; rendered UI check pending. |
| B12 — truncated download errors | Failed rows can expand diagnostic text; URLs and common credential fields are redacted before display. | Redaction regression passed; UI check pending. |

## Interrupted Android restore recovery

Restore now publishes a local undo journal containing the previous settings and
listening data before modifying either store. The journal is written to a temporary
file, synced and atomically renamed in the app's `noBackupFilesDir`; the containing
directory is also synced. It excludes the same credentials and device-local records
as an ordinary backup and is not included in Android Auto Backup.

Successful publication of both stores retires the journal. An ordinary write failure
attempts rollback immediately; a failed rollback retains the journal. After process
death, startup replays that undo record before settings, playback or Replay consumers
initialize. Recovery is repeatable if another interruption occurs. Statistics restore
also syncs staged bucket files and directory entries before retiring its old copy.
Import and export are serialized, and either resolves a pending rollback before
starting a new operation.

The recovery policy is **rollback**, so a restore interrupted before journal retirement
returns to the data from immediately before that restore. If recovery cannot read or
write its files, startup fails without discarding the journal rather than exposing a
partially restored configuration. Real Android process-kill, disk-full and power-loss
verification remains pending; isolated JVM tests do not establish device durability.

## Compatibility and data

Existing download records and offline package paths remain readable. New files use
identity-bearing names. A file with an old display-only name is no longer adopted just
because its artist/title match; downloading it again may create an additional copy.
Files are not renamed or deleted as a migration step.

Resume is deliberately conservative. A changed signed URL, quality, header, format,
missing metadata or missing strong ETag restarts the transfer rather than combining
bytes whose identity cannot be established. Manifest downloads still restart as a
whole package.

On Android, an explicitly empty exported backup remains valid. An unrelated `{}` or
incomplete document is rejected. Statistics and preferences remain separate stores;
the undo journal now provides restart recovery for an interrupted restore. This does
not make arbitrary concurrent settings edits or playback samples part of one database
transaction, and hardware power-loss behavior has not been verified.

Credential migration happens when the relevant credential is read, not by scanning
every inactive account. Without a supported vault, migrated credentials are available
only until the app closes. macOS currently follows that session-only path. Previously
copied plaintext backups cannot be removed by this migration. Source-configuration and
Discord credential policies are separate from this account/scrobbling change. Desktop
backup export now omits source configurations and module index URLs entirely, including
their encrypted/chunked forms; reconfigure those sources on the destination device.

The portable ZIP does not require an installer. It still uses the operating system's
user profile for preferences/cache and the user's Music folder for downloads.

## Checks actually run

- `go vet ./...` and `go test ./...` passed in `backend/` with the declared Go 1.27
  toolchain. New tests cover leaving with an open host socket, reconnect ownership,
  and rejecting control by a removed host.
- Eight focused Kotlin tests passed with actual model/scheduler/HTTP/package sources,
  compiled separately using the locally available Kotlin 2.0.21 compiler, Java 17,
  coroutines 1.9.0 and JUnit 4.13.2. This is narrower than the project's Gradle graph
  and does not validate the declared Kotlin 2.3.20/desktop Java 21 build.
- After the comparative-review fixes, **26 focused Kotlin tests passed** using Kotlin
  2.3.20, Java 17, coroutines 1.10.2 and JUnit 4.13.2. The suite compiles the actual
  scheduler, HTTP transfer, inventory, credential repository, export/redaction,
  metadata, statistics barrier and preference-policy sources. It does not compile
  Android or Compose UI sources or validate desktop Java 21 packaging.
- With restore recovery added, the suite passed **35 tests**: the previous 26 plus
  nine journal regressions using real temporary journal files and simulated store
  callbacks. These cover termination before/between/after store publication, rollback
  failure, interruption during recovery, incomplete temporary records, directory-sync
  failures and successful retirement. A thrown `Error` simulates abrupt termination;
  this is not an Android process-kill test.
- The Android directory-sync helper compiled separately against the installed API 35
  SDK jar. This checks API references only, not filesystem behavior on a device.
- The focused HTTP tests use a loopback server and temporary files, not a music
  provider or the user's Music folder.
- Full Gradle tests were attempted. Gradle 8.11.1 downloaded, but dependency resolution
  failed for Google/Maven repositories because their hosts could not be resolved.
  A follow-up offline attempt with both available caches also stopped during plugin
  resolution: Android Gradle plugin 8.10.1 and its dependencies were unavailable.
  An Android SDK was subsequently found and supplied through ANDROID_HOME; its checked
  platforms stop at 36.1, below this project's compile SDK 37. Only Java 17 was found
  on the checked paths. No Android/desktop build or device/audio/vault/UI smoke test
  is claimed to pass.

## Improvement priorities

1. **Verify restore recovery on Android.** Exercise the new undo journal with actual
   process kills between directory swaps and preference commits, disk-full failures,
   and repeated recovery attempts. Verify startup ordering and filesystem syncing on
   supported devices before treating power-loss durability as established.
2. **Test boundaries rather than only bookkeeping.** Keep deterministic fake-transfer
   tests for worker ownership and injected vault failures, add Android persistence/
   cancel tests, and exercise migration against real disposable OS-vault entries.
3. **Keep display names separate from identity.** Use the same identity rule for future
   artwork, download indexes and package storage. Do not use a 32-bit hash as a unique
   destructive-storage key.
4. **Extract orchestration gradually.** The new desktop scheduler is independently
   testable; queue, party and persistence controllers can follow the same pattern.
   Preserve PlayerHost/AppUiHost rather than replacing the whole UI architecture.
5. **Finish platform verification before a release.** Run the complete Gradle gate with
   JDK 21/Android SDK, compare Windows cross-build dependency graphs, and test DPAPI,
   Secret Service and session-only behavior on their respective operating systems.
