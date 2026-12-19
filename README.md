# SwipeClean (Android)

Aplikasi gallery cleaner Android bergaya minimalis (Kotlin + Jetpack Compose) untuk menyortir foto dan video dari galeri per bulan:
- **Swipe Left**: Masukkan ke antrian **Sampah**
- **Swipe Right**: **Simpan** (ditandai sudah direview agar tidak muncul lagi)
- **Per Bulan**: Otomatis mengelompokkan foto & video `MediaStore` berdasarkan bulan (`Desember 2026`, `November 2026`, dst.) + filter `Semua | Foto | Video`
- **Video Preview**: Pemutar video langsung di dalam kartu (Media3 ExoPlayer + Coil Video thumbnail)
- **Safe Delete**: Menggunakan `MediaStore.createTrashRequest()` (Android 11+) untuk konfirmasi OS resmi sebelum dipindahkan ke Sampah sistem.

## Cara Build & Run
1. Buka folder `filter-bp` di **Android Studio** (Ladybug / terbaru, dengan JDK 17+ dan Android SDK 35).
2. Biarkan Android Studio melakukan Gradle sync.
3. Jalankan di emulator atau HP Android (`minSdk 29` / Android 10+).
