# Penilaian kelayakan aplikasi desktop

## Pembaruan 18 November 2026

Tindak lanjut yang paling baru ada di [DESKTOP_CON_FIXES.md](DESKTOP_CON_FIXES.md).
Gate Windows terbaru mencatat **551 tes (59 shared, 34 sharedUi, 458 desktop), nol
failure/error, 8 skipped**. MSI berhasil dibangun; portable ZIP berisi `BitChord.exe`
dan runtime JVM, diverifikasi dari isi arsip. Secret Last.fm
tidak lagi disisipkan ke paket atau ditulis oleh workflow CI; gate baru memeriksa
konfigurasi launcher. Update checker sekarang memilih DMG macOS sesuai arsitektur,
dan ada tes untuk kedua varian. Fitur ini belum dijalankan pada runtime macOS.

Jika secret CI pernah tersedia pada rilis publik sebelumnya, verifikasi riwayat
konfigurasi dan rotasi secret di Last.fm sebelum menganggap secret lama aman. Status
produk tetap developer preview Windows: installer belum dipasang, alur restore UI
belum dijalankan penuh, CI lintas OS dan sesi audio/unduhan panjang belum diverifikasi.

14 November 2026. Scope: working tree BitChord-PC-Next pada baseline HEAD `8f03de8`,
termasuk perubahan yang belum dikomit. Pembaruan ini menindaklanjuti temuan K00–K04
pada audit sebelumnya; bukan penilaian binary rilis lama.

## Keputusan

**Developer preview; belum direkomendasikan sebagai aplikasi harian utama atau rilis stabil.**
Perbaikan source untuk lima temuan sudah diterapkan. Gate lengkap dengan JDK 21
serta packaging Windows berhasil. Startup, navigasi Settings dan skenario kehilangan
fokus sudah diuji pada paket terbaru. Validasi runtime audio dan pemulihan melalui UI
secara penuh tetap diperlukan sebelum menaikkan status rilis.

## Perbaikan berdasarkan temuan

| Temuan awal | Perubahan | Verifikasi |
|---|---|---|
| K00 — tes radio memanggil API yang dihapus | Tes memakai `playableStations` per shelf. Predikat hidden-station dapat diinjeksi, sehingga tes tidak tergantung pengaturan pengguna. Kasus shelf kosong tetap diuji. | 433 tes desktop lulus pada graph Gradle asli; tidak ada tes yang dihapus untuk melewati K00. |
| K01 — chunk lama dan baru tercampur | Tiga slot copy-on-write, manifest aktif/previous, checksum SHA-256 dan staging sebelum publikasi. Reader dapat memakai generasi sebelumnya jika generasi aktif tidak utuh. Lock JVM dan file lock membatasi operasi yang bersamaan. | 11 tes ketahanan data lulus pada gate lengkap, termasuk write terputus, checksum, concurrency thread, restart dan lock instance. |
| K02 — flush gagal dibuang | Kegagalan sync/flush diteruskan. Mutasi gagal memicu pesan penyimpanan global. Scalar boolean/int/float memakai jalur penyimpanan yang sama supaya restore tidak meninggalkan manifest usang. | Fault injection flush lulus pada gate lengkap. Ini tidak menjamin setiap perubahan UI di memori otomatis di-rollback. |
| K03 — export dalam menit yang sama menimpa backup | Nama unik, file sementara satu direktori, fd.sync dan atomic rename. Format 2 mengekspor nilai logis, dengan filter credential dan data perangkat. Parser menerima backup lama yang chunk-nya lengkap. Ada preview restore dan undo journal. | Round-trip/export berulang, validasi backup, 25 posisi gangguan flush selama restore dan rollback lulus. Pemilih file UI terbuka dan dapat dibatalkan; preview/apply melalui UI belum selesai diverifikasi. |
| K04 — shortcut kehilangan fokus setelah palette ditutup | Handler shortcut dipasang di preview key event Window, dengan lifecycle registrasi/disposal; root FocusRequester tetap menjadi fallback setelah palette ditutup. Ini juga mencakup klik Settings yang membuang fokus row lama. | Pada paket final: klik General lalu Ctrl+comma kembali ke Settings; Ctrl+K → Escape → Ctrl+F membuka Search dengan input berfokus, tanpa klik pemulihan. |

Delapan tes storage awal, lalu seluruh 11 tes ketahanan data final, lulus di filesystem Windows di luar sandbox. Percobaan
sandbox menolak atomic move file temporer; ini dibedakan dari hasil pengujian
filesystem sebenarnya. Uji fake backing store memakai data terisolasi, bukan
registry pengaturan produksi pengguna.

## Backup dan pemulihan desktop

Settings → General menyediakan **Back up settings** dan **Restore settings**.
Export mencakup preferensi portabel, playlist, favorit dan history yang disimpan
pada node pengaturan desktop. Credential, konfigurasi source yang dapat mengandung
credential, queue, inventaris unduhan, folder musik, perangkat output dan identifier
presence tidak disertakan. File audio dan database listening statistics yang terpisah
bukan bagian backup ini. Referensi file lokal di dalam metadata playlist/history dapat
terbawa, tetapi file audio yang dirujuk tidak disalin.

Restore membaca maksimal 32 MiB, memeriksa identitas aplikasi, versi format, key dan
tipe string setiap nilai. Backup lama dengan chunk berlubang ditolak. Filter tetap
diterapkan ketika membaca backup lama; credential tidak diimpor walaupun ada di file.

Pemilih file hanya membaca untuk preview. **Restore and close** menyimpan permintaan
pemulihan dan menutup aplikasi. Saat aplikasi dibuka kembali, restore dijalankan
sebelum layanan/player membaca pengaturan. Snapshot lama ditulis sebagai undo journal
sebelum perubahan multi-key. Kegagalan penerapan mencoba rollback; journal yang masih
tersisa dipulihkan sebelum percobaan berikutnya. Kegagalan recovery menghentikan
startup dengan pesan, alih-alih melanjutkan dengan data parsial.

Satu process lock di `~/.bitchord/desktop-instance.lock` mencegah instance baru memakai
pengaturan secara bersamaan. Instance kedua memberi petunjuk membuka aplikasi dari
tray. Lock dilepas saat process berakhir; keberadaan file lock sendiri bukan bukti
aplikasi masih berjalan. Versi lama yang tidak memakai lock ini tidak boleh dijalankan
bersamaan dengan versi baru selama migrasi/restore.

Manifest baru membaca format lama dan memigrasikannya ketika ditulis. Ini bukan
jaminan kompatibilitas downgrade ke binary lama. Buat export sebelum berpindah versi.

## Bukti build dan pengujian

- JDK 21 portable Microsoft yang checksum-nya sudah diverifikasi dipakai per proses;
  instalasi Java sistem tidak diganti.
- Audit sebelumnya membuktikan 59 tes shared, 34 tes sharedUi dan 42 tes helper
  terisolasi lulus. Tes desktop saat itu gagal dikompilasi akibat K00.
- Pada perbaikan sekarang, kompilasi produksi desktop terbaru lulus. Percobaan
  pertama sempat membaca Main yang berubah ketika daftar source compiler sudah
  diambil; build berikutnya memakai source lengkap. Hambatan cache compileTestKotlin
  di OneDrive dibersihkan hanya pada direktori build, kemudian gate dijalankan ulang.
- Gate final `verifyDesktopTarget :shared:jvmTest :sharedUi:jvmTest :desktopApp:test
  :desktopApp:createDistributable` selesai **BUILD SUCCESSFUL**: 43 task actionable,
  8 executed dan 35 up-to-date, dalam 1 menit 57 detik setelah perbaikan shortcut terakhir.
  Build bersih output desktop di folder lokal sebelumnya juga sukses dalam 11 menit 51 detik.
- Laporan XML: **59 shared + 34 sharedUi + 433 desktop = 526 tes**, nol failure/error.
  Sebelas tes ketahanan data termasuk dalam 433 tes desktop. Task shared/sharedUi memakai
  hasil up-to-date dengan source yang tidak berubah; desktop:test dieksekusi ulang.
  Tes opt-in radio/output audio dapat kembali normal tanpa memutar suara; angka ini
  tidak membuktikan playback nyata.
- Hambatan berulang OneDrive mencakup penghapusan cache/app image dan snapshot laporan CSS
  yang tidak dianggap regular file. Verifikasi akhir memakai init script lokal yang hanya
  memindahkan `desktopApp.layout.buildDirectory` ke folder artefak di luar OneDrive. Graph
  modul, dependency dan source tetap sama; konfigurasi Windows/sinkronisasi tidak diubah.
- App image memiliki EXE, JVM embedded, MainKt, storage/lock/shortcut baru, tiga DLL native,
  dua model ONNX dan yt-dlp. JAR tidak mempunyai entry duplikat. Ini bukan pengujian installer.
- Uji GUI membuka Home dan Settings, memilih General dengan mouse lalu kembali memakai
  Ctrl+comma, serta Ctrl+K → Escape → Ctrl+F. Halaman Search tampil dengan input berfokus.
  Jendela uji ditutup setelah pemeriksaan. Tidak dilakukan login, playback atau restore nyata.
- Pemilih file backup berhasil dibuka dan dibatalkan. Alat UI tidak mengekspos jendela
  modal tersebut sebagai target terpisah; fokus field belum dapat diverifikasi untuk
  melanjutkan pemilihan fixture. Preview dan konfirmasi restore penuh masih perlu uji manual.
  Unit test memverifikasi parser, filtering, schedule/startup recovery dan rollback terisolasi.
- Log final: `readiness-fixes-window-keys.log`; ringkasan: `readiness-fixes-evidence.json`,
  pada folder artefak `benchmark-review`. App image terbaru berada di
  `benchmark-review/desktop-build/compose/binaries/main/app/BitChord`, bukan output lama OneDrive.

## Batas verifikasi dan tindak lanjut

1. Uji fault injection membuktikan kontrak logika pada backing store terisolasi;
   belum merupakan simulasi mati listrik atau sertifikasi ketahanan registry/disk OS.
   Atomic rename yang tidak didukung filesystem akan dilaporkan sebagai kegagalan,
   tanpa fallback penulisan langsung yang parsial.
2. Playback nyata local/streaming, seek, crossfade/Automix, output perangkat dilepas,
   unduhan/resume dan playback offline perlu uji end-to-end. Tes radio/output audio
   yang opt-in tidak boleh dianggap dieksekusi hanya karena jumlah tes hijau.
3. Installer MSI/EXE, upgrade, tray lifecycle, sesi panjang, scaling/multi-monitor dan
   runtime Linux/macOS belum dibuktikan oleh build Windows.
4. Ekspos kontrol melalui UI Automation pada smoke sebelumnya terbatas ke window/pane.
   Java Access Bridge/NVDA dan penggunaan keyboard-only perlu pemeriksaan tersendiri.
5. Credential vault OS dan alur logout/restart nyata masih perlu diuji per platform.
   Presence memasang UUID acak per instalasi; tujuan dan pilihannya perlu jelas pada produk.
6. Ukur latensi penyimpanan pada interaksi yang sering berubah. Lock dan flush yang
   ketat meningkatkan jaminan konsistensi, tetapi belum diukur pada disk lambat.

Status rilis harus dinaikkan berdasarkan hasil runtime tersebut. Perbaikan source dan
unit test saja belum cukup untuk menyatakan aplikasi stabil secara menyeluruh.
