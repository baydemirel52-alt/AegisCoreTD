# Aegis Core TD — Neon Citadel (Saf Kotlin Android Tower Defense)

Sıfırdan saf **Kotlin + Android Hardware Canvas + Gerçek Zamanlı PCM Ses Sentezleyici** ile yazılmış, dışarıdan hiçbir ağır oyun motoru veya grafik paketi gerektirmeyen, tek elle dikey (portrait) oynanan taktiksel Roguelike Tower Defense oyunu.

## Özellikler
- **5 Benzersiz Kule (3'er Yükseltme Seviyesi + 4 Hedefleme Modu):** Darbe, Topçu, Buzul, Tesla (zincirleme yıldırım), Keskin (zırh delici lazer).
- **7 Düşman Sınıfı + EMP Atan Boss:** İzci, Piyade, Zırhlı, Kalkanlı, Bölünen, Şifacı ve Omega Titan Boss.
- **Roguelike Kart Sistemi:** Her 3 dalgada bir 12 farklı kalıcı güçlendirme kartından 3'ü karşına gelir.
- **2 Aktif Taktik Yetenek:** Haritada istediğin noktaya **Yörünge Meteoru** ve tüm haritayı dondurup kalkanları kıran **EMP Dondurma**.
- **3 El Yapımı Taktik Harita + Sonsuz Mod (Endless) + Yıldız/Kayıt Sistemi + Siber Kütüphane (Codex).**
- **Gerçek Zamanlı Sentezlenmiş Ses & Dokunsal Titreşim:** Harici `.mp3` dosyası gerektirmeden `AudioTrack` ile anlık lazer, patlama, yıldırım ve arayüz sesleri.

## GitHub Actions ile APK Derleme
1. Bu ZIP içindeki tüm dosyaları yeni bir GitHub deposunun (repo) ana dizinine yükle (`.github/workflows/build.yml` dahil).
2. GitHub'da **Actions** sekmesine gir; **Build Aegis Core TD APK** otomatik çalışır (veya `Run workflow` ile manuel tetikle).
3. Derleme bitince en alttaki **Artifacts** kısmından `AegisCoreTD-debug-apk` dosyasını indir, ZIP'ten çıkar ve `app-debug.apk` dosyasını telefonuna kur.
