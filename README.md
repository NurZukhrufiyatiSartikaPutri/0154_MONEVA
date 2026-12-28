# 0154_MONEVA

Aplikasi Android untuk **MONEVA (Money Evaluation & Virtual Account Manager) v1.0** — pengelola dan pemantau keuangan pribadi dari berbagai sumber uang (rekening bank, e-wallet, dan uang tunai). Repositori ini adalah sisi **mobile client** (Kotlin + Jetpack Compose MVVM) dari proyek Tugas Akhir mata kuliah Pemrograman Aplikasi Mobile, Program Studi Teknologi Informasi, Universitas Muhammadiyah Yogyakarta.

- **Penulis:** Nur Zukhrufiyati Sartika Putri
- **Dokumen acuan:** SRS MONEVA v0.6 (SRS-MONEVA-v0.6, 5 Desember 2026)
- **Repositori backend:** `0154_API_MONEVA` (Express.js + PostgreSQL + Sequelize + JWT)

> MONEVA hanyalah alat pencatat dan pemantau. Aplikasi tidak memindahkan, menerima, atau menyimpan uang sungguhan.

## 1. Teknologi & Arsitektur

| Komponen | Pilihan |
|---|---|
| Bahasa & UI | Kotlin, Jetpack Compose (Material Design 3) |
| Arsitektur | MVVM (`Compose UI` → `ViewModel + StateFlow` → `Repository` → `Retrofit`) |
| Navigasi | Navigation Compose (Bottom Navigation 5 menu) |
| Jaringan | Retrofit 2 + OkHttp 4 + Gson |
| Penyimpanan sesi | Preferences DataStore (JWT + info akun) |
| Min / Compile SDK | API 26 (Android 8.0) / API 37 |

Alur data mengikuti pola MVVM: `Compose Screen` → `ViewModel (StateFlow)` → `Repository` → `Retrofit + OkHttp` → `REST API (0154_API_MONEVA)` → `PostgreSQL`.

```
app/src/main/java/com/example/moneva/
├── MainActivity.kt               # Entry point Compose & tema MONEVA
├── MonevaApplication.kt          # Inisialisasi AppContainer
├── core/
│   ├── di/                       # Dependency injection manual (AppContainer)
│   ├── network/                  # RetrofitClient, AuthInterceptor, UnauthorizedInterceptor (401), SessionEventBus, DataRefreshBus, ApiErrorParser
│   ├── session/                  # SessionManager berbasis Preferences DataStore
│   └── util/                     # CurrencyFormatter (Rp1.500.000), DateFormatter (id-ID)
├── data/
│   ├── remote/                   # MonevaApiService + DTO
│   └── repository/               # Auth, Dashboard, Source, Category, Transaction, Transfer, Budget, Report, Savings Repository
└── ui/
    ├── theme/                    # Color, Type, Theme Material 3 MONEVA
    ├── components/               # BottomNavBar, CommonStates, FinanceDialogs (overdraft, budgetAlert, picker)
    ├── navigation/               # Routes, MonevaNavHost (global handler 401)
    ├── splash/                   # SplashScreen & SplashViewModel
    ├── auth/                     # LoginScreen, RegisterScreen & ViewModel
    ├── dashboard/                # DashboardScreen & DashboardViewModel
    ├── sources/                  # SourcesScreen & SourcesViewModel (daftar aktif/arsip, CRUD)
    ├── categories/               # CategoriesScreen & CategoriesViewModel (CRUD + pindah kategori)
    ├── transactions/             # TransactionsTabScreen, TransactionFormScreen & ViewModel
    ├── transfers/                # TransferFormScreen & ViewModel (riwayat + biaya admin)
    ├── budgets/                  # BudgetsScreen & BudgetsViewModel (progress bar + status peringatan)
    ├── reports/                  # ReportsScreen, ReportCharts (Pie & Bar Chart Canvas) & ViewModel
    ├── savings/                  # SavingsGoalsScreen, SavingsGoalDetailScreen & ViewModel
    └── profile/                  # ProfileScreen & ProfileViewModel (menu, ubah kata sandi, logout)
```

## 2. Cara Menjalankan

Prasyarat: Android Studio, JDK 11+, emulator Android (API 26+), dan backend **`0154_API_MONEVA`** berjalan di port `3000`.

1. Pastikan backend lokal sudah menyala (`npm run dev` di folder `backend`).
2. Buka folder `mobile` di Android Studio, lalu tunggu Gradle sync selesai.
3. Jalankan pada emulator Android. Pada build `debug`, aplikasi otomatis mengarah ke `http://10.0.2.2:3000/api/v1/` (alias `localhost` laptop dari emulator) dengan izin cleartext khusus build debug.
4. Untuk build dan unit test lewat terminal:
   ```powershell
   .\gradlew.bat assembleDebug testDebugUnitTest
   ```

## 3. Riwayat Perancangan (Pertemuan 9–13)

- **Pertemuan 9 (Jumat, 13 Nov 2026):** Penentuan topik, ruang lingkup, dan inisiasi konsep MONEVA.
- **Pertemuan 10 (Jumat, 20 Nov 2026):** Penyusunan draft awal SRS v0.1 (22 Nov) dan revisi v0.2 penambahan fitur Target Tabungan (24 Nov).
- **Pertemuan 11 (Jumat, 27 Nov 2026):** Revisi SRS v0.3 pemindahan diagram ke Appendix A & swimlane Aktor/Sistem/Database (27 Nov) serta v0.4 perapian Use Case Diagram.
- **Pertemuan 12 (Jumat, 4 Des 2026):** Revisi SRS v0.5 diagram arsitektur & Use Case (4 Des) dan v0.6 analisis struktur basis data + Relational Analysis Table/RAT (5 Des).
- **Pertemuan 13 (Jumat, 11 Des 2026 s.d. 17 Des):** Review dan finalisasi SRS v0.6, persiapan environment, dan inisialisasi awal Backend pada repositori `0154_API_MONEVA`.

## 4. Progress Mingguan (Weekly Progress)

Berikut adalah linimasa pengembangan aplikasi mobile MONEVA yang direkonstruksi secara riil berdasarkan riwayat git commit:

### 📅 Pertemuan 14 (22 Desember 2026)

- **Inisialisasi Proyek, Arsitektur MVVM & Jaringan** ( `2b3b2c4` ): Setup Gradle (`minSdk 26`, `BuildConfig.API_BASE_URL` ke `http://10.0.2.2:3000/api/v1/` pada build debug, cleartext khusus debug), tema Material 3 MONEVA, utilitas `CurrencyFormatter` (`Rp1.500.000`) dan `DateFormatter` Indonesia, `SessionManager` (Preferences DataStore), `AuthInterceptor`, `UnauthorizedInterceptor` (handler global `401` auto-logout), `SessionEventBus`, `ApiErrorParser`, komponen state global (`LoadingView`, `ErrorStateView`, `EmptyStateView`, `StatusBadge`), serta unit test `FormatterUnitTest`.
- **Autentikasi, Splash, Dashboard & Navigasi Utama** ( `e11c741` ): Implementasi layar Splash (pengecekan sesi otomatis), Login dan Registrasi dengan validasi dekat input dan pesan error per kolom dari API, Dashboard terhubung ke `GET /api/v1/dashboard` (total saldo aktif, ringkasan bulan ini, aksi cepat, daftar sumber uang, peringatan anggaran, target tabungan berjalan, dan transaksi terbaru), Bottom Navigation 5 menu (Beranda, Transaksi, Anggaran, Laporan, Profil), dialog konfirmasi logout, dan listener global `401` auto-logout.

### 📅 Pertemuan 14 (24 Desember 2026)

- **Layer Data, Jaringan & Utilitas Sumber Uang, Transaksi, Transfer** ( `066c63c` ): Perluasan `ApiResponse`, `ApiResult`, dan `ApiErrorParser` untuk parsing detail `409 INSUFFICIENT_BALANCE` dan respons paginasi; penambahan `DataRefreshBus` untuk refresh otomatis lintas layar; penambahan `parseAmount` pada `CurrencyFormatter` dan konversi tanggal `DateFormatter`; pembuatan DTO, endpoint Retrofit, dan Repository untuk `/api/v1/sources`, `/api/v1/categories`, `/api/v1/transactions`, dan `/api/v1/transfers`; serta unit test `ApiErrorParserTest` dan `FormatterUnitTest`.
- **Manajemen Sumber Uang, Transaksi & Transfer** ( `2ed568a` ): Implementasi dialog bersama (`OverdraftConfirmDialog`, `BudgetAlertDialog`, `SelectionDialog`, `DatePickerModal`); layar Sumber Uang (daftar aktif/arsip, tambah, ubah, aktifkan kembali, dan hapus/arsip `REQ-SRC-6`); tab Transaksi dengan sub-tab Transaksi (riwayat, pencarian catatan, filter tipe/sumber/kategori, paginasi, info `budgetAlert`) dan Form Transaksi dengan konfirmasi overdraft `409`; sub-tab Transfer dan Form Transfer beserta biaya admin, validasi sumber asal ≠ tujuan, konfirmasi overdraft `409`; serta integrasi navigasi dari Dashboard dan auto-refresh.

### 📅 Pertemuan 15 (25 Desember 2026)

- **Layer Data & Jaringan Kategori, Anggaran & Laporan** ( `b1c21fc` ): Perluasan `DateFormatter` (helper bulan, rentang tanggal, label tren) beserta uji unit; pembuatan DTO, endpoint Retrofit, `BudgetRepository`, `ReportRepository`, serta perluasan `CategoryRepository` (CRUD + `moveToCategoryId`) terhubung ke `DataRefreshBus`.
- **Manajemen Kategori, Anggaran & Laporan Keuangan + Grafik** ( `7ed5fda` ): Implementasi layar Manajemen Kategori (tab Pengeluaran/Pemasukan, tambah/ubah/hapus, alur pindah data `moveToCategoryId` saat `409 CATEGORY_IN_USE`), layar Anggaran (pemilih bulan, progress bar & status `Aman`/`Mendekati Batas`/`Melewati Batas`, CRUD), serta layar Laporan Keuangan (preset periode `Bulan Ini`/`7 Hari`/`6 Bulan`/`Kustom`, filter sumber uang, grafik donat `CategoryPieChart` dan grafik batang `TrendBarChart` berbasis Compose `Canvas`); serta integrasi navigasi dan menu Profil.

### 📅 Pertemuan 16 (26 Desember 2026)

- **Layer Data & Jaringan Target Tabungan, Setoran & Ubah Kata Sandi** ( `63bbc7a` ): Penambahan `ChangePasswordRequest`, endpoint `PUT /api/v1/auth/password` dan `AuthRepository.changePassword`; penambahan `SavingsDto`, seluruh endpoint Retrofit `/api/v1/savings-goals` dan `/contributions`, serta `SavingsRepository` terhubung `DataRefreshBus` di `AppContainer` (seluruh 35 endpoint SRS v0.6 terintegrasi).
- **Target Tabungan, Detail Setoran & Profil Ubah Kata Sandi** ( `ef2934c` ): Implementasi layar daftar Target Tabungan (filter status `Semua`/`Berjalan`/`Tercapai`/`Terlambat`, progress bar maks `100%`, form buat/ubah dengan `initialAmount`, hapus cascade), layar Detail Target Tabungan beserta CRUD riwayat setoran dan indikator sisa hari; layar Profil lengkap (info akun, navigasi Sumber Uang/Kategori/Target Tabungan, dialog Ubah Kata Sandi, konfirmasi logout); serta penghapusan `PlaceholderTabScreen` sehingga seluruh fitur aplikasi selesai 100%.

### 📅 Evaluasi & Penyempurnaan UI/UX (28 Desember 2026)

- **Penyempurnaan UI/UX & Perbaikan Minor Evaluasi Kelas** ( `51df47c` ): Perbaikan padding ganda pada nested `Scaffold`/`TopAppBar` di 6 sub-layar (`consumeWindowInsets` dan `WindowInsets(0)`), penambahan komponen `InlineErrorBanner` untuk error saat refresh, fitur tarik untuk menyegarkan (`PullToRefreshBox`) di Dashboard, Transaksi, Transfer, Anggaran, dan Laporan; 4 tombol aksi cepat Dashboard (Transaksi, Transfer, Sumber, Tabungan) dan kartu ringkasan yang dapat diklik; filter periode tanggal (`Semua Tanggal`/`7 Hari`/`Bulan Ini`/`Kustom`) serta perbaikan overflow nama sumber panjang pada Transfer; tombol `Kembali ke Bulan Ini` dan penanda kategori dianggarkan pada Anggaran; tampilan error validasi & format tanggal lokal pada Laporan serta perapian label grafik donat dan keterangan grafik tren; dan dukungan `verticalScroll` pada seluruh dialog form.

### 📅 Pertemuan 16 — Finalisasi & Verifikasi Akhir (28 Desember 2026)

- **Perluasan Unit Test & Finalisasi Dokumentasi** ( `aa9886c` ): Penambahan pengujian `ApiErrorParserTest` (detail `409 CATEGORY_IN_USE`, `401 INVALID_CREDENTIALS`, fallback JSON rusak/kosong) dan `FormatterUnitTest` (`formatInputNumber`, format bulan `YYYY-MM-01`, label tren, dan konversi tanggal ISO ke epoch millis). Build debug (`assembleDebug`) sukses tanpa error maupun warning compiler, dengan **11/11** unit test lulus.

## 5. Ringkasan Cakupan Fitur SRS v0.6 (AD01–AD33)

| Area Fitur | Alur Utama | Status |
|---|---|---|
| Autentikasi & Sesi | Splash cek sesi, Login, Registrasi, auto-logout global `401` (AD01–AD03) | Selesai |
| Dashboard | Total saldo aktif, ringkasan bulan ini, 4 aksi cepat, peringatan anggaran, target berjalan, transaksi terbaru | Selesai |
| Sumber Uang | Daftar aktif/arsip, tambah/ubah, hapus permanen atau arsip otomatis `REQ-SRC-6` (AD05–AD08) | Selesai |
| Kategori | Tab Pengeluaran/Pemasukan, CRUD, pindah data `moveToCategoryId` saat `409 CATEGORY_IN_USE` (AD09–AD11) | Selesai |
| Transaksi | Riwayat, filter tipe/sumber/kategori/periode tanggal, pencarian, paginasi, overdraft `409`, `budgetAlert` (AD12–AD16) | Selesai |
| Transfer | Riwayat & CRUD transfer atomik + biaya admin, validasi asal ≠ tujuan, overdraft `409` (AD17–AD21) | Selesai |
| Anggaran | Pemilih bulan + kembali ke bulan ini, progress bar `Aman`/`Mendekati Batas`/`Melewati Batas`, CRUD (AD22–AD24) | Selesai |
| Laporan & Grafik | Preset periode & kustom, filter sumber uang, grafik donat & batang Compose `Canvas` (AD25–AD28) | Selesai |
| Target Tabungan & Setoran | Filter status `Berjalan`/`Tercapai`/`Terlambat`, `initialAmount`, detail & CRUD setoran, hapus cascade (AD29–AD33) | Selesai |
| Profil & Ubah Kata Sandi | Info akun, akses cepat modul pengelolaan, dialog Ubah Kata Sandi (`PUT /auth/password`), konfirmasi logout (AD04) | Selesai |
