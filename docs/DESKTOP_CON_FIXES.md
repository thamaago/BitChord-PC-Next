# Tindak lanjut kekurangan aplikasi desktop

18 November 2026. Scope: working tree pada baseline HEAD `8f03de8`. Perubahan ini
melanjutkan [penilaian kelayakan desktop](DESKTOP_READINESS.md); bukan binary rilis
GitHub yang sudah dipublikasikan.

## Perubahan

| Kekurangan | Perbaikan | Batas |
|---|---|---|
| Callback volume menunggu penyimpanan sinkron | Semua jalur volume UI/shared player/MPRIS memakai satu fungsi. Playback langsung berubah; writer background menggabungkan nilai selama 350 ms. | Latensi FPS pada mesin lambat belum diukur. Kontrol lain masih perlu profiling. |
| Nilai terbaru bisa tertinggal saat export/quit setelah debounce | Export menunggu flush sebagai barrier. Shutdown normal menguras nilai terakhir dengan batas waktu 5 detik. Penulisan berurutan mencegah nilai lama menimpa nilai baru. | Force-kill/mati listrik sebelum debounce selesai dapat kehilangan perubahan volume terakhir. |
| Recovery hanya menampilkan error lalu keluar | Tersedia Retry, Cancel pending restore, Choose backup dan Exit sebelum layanan aplikasi berjalan. Backup pengganti divalidasi dan dikonfirmasi sebelum mengganti request lama. | Startup tetap ditolak jika rollback/akses storage belum berhasil; pilihan UI tidak melewati pemeriksaan konsistensi. |
| Pembatalan restore berisiko membuang undo | Cancel menerapkan snapshot undo terlebih dahulu, membuang pending request, lalu membersihkan undo. Kegagalan rollback mempertahankan journal. | Snapshot sebelum restore hanya tersedia selama undo journal masih ada. |
| UI dan operasi backup bercampur dengan playback/navigation | `DesktopBackupActions` mengelola state preview/busy/error/confirm melalui StateFlow; operasi file dipisahkan dari komponen UI. Dialog tetap dipasang di root Settings, di luar daftar scroll. | `DesktopApp.kt` masih besar; pemisahan arsitektur belum selesai secara keseluruhan. |
| Pesan dan pemilih file membingungkan | Error memakai judul Settings operation failed; pemilih file memakai jendela aktif sebagai owner dan berjalan pada EDT. Aksi ganda dicegah selama operasi berlangsung. | Aksesibilitas Java Access Bridge/NVDA tetap perlu uji nyata. |
| Tes opt-in/platform dapat tercatat hijau tanpa menjalankan skenario | Guard memakai JUnit assumptions sehingga laporan menampilkan skipped. Check/release CI mengunggah HTML dan XML baik ketika sukses maupun gagal. | Perubahan workflow belum merupakan hasil eksekusi CI tiga OS. |
| Jalur perangkat audio belum dibuktikan | Ditambahkan smoke decoder WAV lokal → output sink aplikasi, gain nol, pause/resume/flush/close/reopen. Opt-in: BITCHORD_AUDIO_OUTPUT_SMOKE=1. | Ini bukan uji streaming, pergantian perangkat fisik atau sesi playback panjang. |
| Secret Last.fm CI dapat ikut dalam app/portable launcher | Build tidak lagi membaca Last.fm secret dari `local.properties` atau menaruhnya di JVM args; workflow check/release tidak lagi membuat file tersebut dari GitHub Secrets. Pengguna memasukkan kredensialnya sendiri di Settings; env tetap hanya jalur eksplisit untuk developer run. Gate `verifyNoPackagedCredentials` memeriksa config launcher hasil paket. | Jika secret CI sebelumnya dipakai pada paket publik, rotasi kredensial di Last.fm dan penerbitan ulang paket lama perlu dipertimbangkan. |
| Update checker tidak menawarkan paket macOS | Check memilih DMG yang cocok untuk Intel atau Apple Silicon; arsitektur yang tak didukung jatuh ke halaman rilis. | Dialog membuka download di browser; update tidak menginstal otomatis. Run CI/perangkat macOS tetap diperlukan. |
| Pemilihan backup pengganti menghapus request/journal lama sebelum request baru tersimpan | Request baru dipublikasikan atomik sambil mempertahankan undo journal. Recovery mengembalikan baseline lama lalu menerapkan backup pengganti. | Jika storage tidak bisa menulis, startup tetap berhenti dan menyediakan pilihan recovery. |
| ZIP portable lokal memakai launcher `.bat` yang mensyaratkan Java 21 di mesin pengguna | Tugas `windowsPortable` sekarang mengarsipkan app image jpackage yang membawa runtime sendiri; validasi post-build memastikan `BitChord.exe`, config, dan JVM DLL ada di ZIP. Workflow release memakai tugas Gradle yang sama. | ZIP tetap menyimpan setting/cache/downloads di profil Windows dan belum diuji launch dari komputer tanpa Java sistem. |

## Verifikasi

31 tes terfokus lulus menggunakan backing store dan fixture terisolasi. Cakupannya
meliputi burst 5.000 update, storage lambat yang tidak menghalangi submit, urutan
write, flush sebelum backup, failure feedback, close gagal, pembatalan recovery,
preview tanpa write, konfirmasi ganda, retry setelah gagal dan recovery startup dari
backup yang telah disaring credential-nya.

Gate lengkap Windows memakai JDK 21 dan berhasil (`BUILD SUCCESSFUL`), termasuk
`verifyDesktopTarget`, test modul shared/sharedUi/desktop, pembuatan distributable,
dan `packageMsi`. Laporan XML untuk gate yang sama mencatat **59 shared + 34 sharedUi
+ 458 desktop = 551 tes**, tanpa failure atau error; **8 tes desktop dilewati** karena
syarat opt-in/platform. Tes yang dilewati bukan bukti fitur tersebut lolos. Tes baru
menguji pemilihan aset updater per platform dan recovery setelah mengganti backup di
tengah restore yang terputus.

Smoke output audio lokal juga berhasil pada perangkat Windows: WAV fixture didekode
ke sink aplikasi, posisi frame perangkat bergerak, dan pause/resume/flush/close/reopen
berhasil. Gain disetel nol, jadi uji ini tidak meminta suara terdengar. Ini tidak
memverifikasi streaming radio atau sesi playback panjang.

Gate memakai nilai dummy `BITCHORD_SECRET_SENTINEL` di environment. Nilai itu tidak
ditemukan pada MSI maupun ZIP portable; `BitChord.jvmargs` juga tidak berisi properti
Last.fm. `git diff --check` bersih; dua peringatan yang tersisa hanya line ending pada
file Go yang dimodifikasi sebelumnya.

Paket MSI Windows berhasil dibuat dengan ukuran sekitar 345 MB. ZIP portable baru
dibuat dari app image; daftar entry memuat `BitChord.exe`, `runtime/bin/java.dll`,
`runtime/bin/server/jvm.dll`, `app/BitChord.cfg` dan JAR aplikasi. Launcher `.bat` dan
file JVM arguments yang memerlukan Java di PATH tidak ada. GUI smoke sebelumnya
memeriksa Home, Settings dan shortcut fokus; ZIP baru belum dijalankan setelah ekstrak.
Dialog restore belum diuji end-to-end. MSI belum diinstal;
upgrade/uninstall, pemulihan backup end-to-end melalui dialog UI, serta runtime
macOS/Linux belum dibuktikan. Perubahan workflow CI multi-OS juga belum mendapat hasil
run CI. Pengujian ini tidak memulihkan atau menghapus data produksi pengguna.

## Penilaian

Status produk tetap **layak untuk rilis developer preview Windows yang diberi label
jelas**, tetapi belum layak dipromosikan sebagai stable/general availability atau
daily driver. Sebelum status stable: verifikasi pemulihan backup end-to-end, install/
upgrade/uninstall MSI, alur streaming dan unduhan/offline, penyimpanan credential OS,
keyboard-only/pembaca layar, multi-monitor/scaling dan sesi panjang. Windows adalah
satu-satunya platform runtime yang diperiksa; hasil Linux/macOS harus dibuktikan di
runner/perangkat masing-masing. Jangan menyebut build lokal ini sebagai rilis GitHub.
