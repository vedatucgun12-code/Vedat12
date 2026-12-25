# Vedat - kurulum

Fermata (Andrey Pavlenko, GPL-3.0) tabanlıdır. Bu kod henüz derlenmedi ve denenmedi.

## Derleme (GitHub, bilgisayar gerekmez)
1. github.com'da yeni, boş bir depo açın.
2. Zip içindeki tüm dosyaları (`.github` klasörü dahil) depoya yükleyin.
3. Actions sekmesi > Build APK > Run workflow.
4. Bitince çalışmanın altındaki `arm64` paketini indirin (eski telefonlar için `arm`).
5. APK'yı kurun. Android Auto geliştirici ayarlarında "Bilinmeyen kaynaklar"ı açın.

Kendi imza anahtarınızı eklemezseniz her derleme farklı imzalanabilir; yeni sürümü kurmadan önce eskisini kaldırmanız gerekir.

## Derleme (bilgisayarda)
`./gradlew fermata:packageAutoReleaseUniversalApk -PABI=arm64-v8a`
APK: `fermata/build/outputs/apk_from_bundle/autoRelease/`

## Kullanım
- YouTube: ana menüdeki YouTube eklentisi.
- Harita, YouTube Music, Radyo, İnternet: Web tarayıcı > yer imleri.
- Telefondaki medya: klasör ekleyerek.
- Ekran ayarı: Ayarlar > Arayüz (çubuk konumu, çubuk boyutları, yazı ve simge boyutu).
- Koyu-turkuaz tema: Ayarlar > Arayüz > Tema > Vedat.

Video ve web sayfalarını yalnızca araç park halindeyken kullanın.
