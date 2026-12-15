# YULI-BAR — Progres & Handoff

## Status
- Repo: https://github.com/yulieafis-beep/yuli-bar
- Branch: main
- Modul: Xposed (LSPosed) — hook `PhoneStatusBarView` di `com.android.systemui`
- ROM target: Infinity 4.2 (Android 17)
- Build: manual (`aapt2` → `javac` → `d8` → `apksigner`) via Termux, hasil di `manual-build/YULI-BAR.apk`

## Fitur yang sudah jalan
- 2 baris / 1 baris status bar custom (tinggi 46dp default)
- Jam: style font, ukuran, posisi, 12/24 jam, detik, tanggal
- Baterai: OneUI/iOS15/Origami/Smiley/Inverter/FaintUI/Heart/Circle Phill/Circle/Circle Dot/Potret/iOS16; charging hijau, low merah, kuning 21–60%, pulse low, suhu, fast charge color
- Sinyal: bars, dots, iOS, aquarium, daun, dec, deep, dora, equal, faintui, forlorn, gradicon, huawei, inside, nothingdot, odin, pills, plumpy, rel, roman, round, scroll, sea, stack, wannui, wavy, zigzag, dll (beberapa dihapus)
- Notifikasi: posisi, padding, skala, filter package, max count
- Speed meter, VPN, VoLTE, Net Speed custom
- Carrier label custom (teks, ukuran, posisi)
- Tema terang/gelap + aksen wallpaper
- Tampilan: background bar (solid/gradient), opacity, corner radius, margin pill, border, shadow, auto-hide fullscreen
- Eksperimen: animasi jam berdetak, sinyal pulse, mode hemat
- Grid menu utama: retro/neumorphism (12 kategori)

## Sedang dikerjakan / Tahap 2
- Hook `YuliBarModule.java` untuk: gradient bg, border/shadow, margin pill, battery tier color, pulse low, suhu, fast charge, WiFi style, filter notif, clock date, profile preset, auto-hide, QS accent.

## Roadmap port ke SystemUI (dijeda)
Lihat `docs/CHECKPOINT_PORT_SYSTEMUI.md`.

## Cara lanjut
1. `cd ~/yuli-bar`
2. Patch sesuai instruksi terakhir
3. Verifikasi: `javac ...` ke `~/yuli_check`
4. Build manual + install
5. `su -c "am force-stop com.android.systemui"`
