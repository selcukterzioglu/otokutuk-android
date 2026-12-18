# OtoKütük — Android

Araç gider, yakıt, bakım, parça ve hasar takibi. Kotlin + Jetpack Compose, minSdk 26.

## Derleme

    export JAVA_HOME=~/android-dev/jdk
    ./gradlew :app:assembleDebug          # app/build/outputs/apk/debug/app-debug.apk
    ./gradlew :app:testDebugUnitTest

Yayın sürümü (`assembleRelease`) imzasız üretilir; dağıtmadan önce kendi anahtarınızla imzalayın.

## Yapı

| Klasör | İçerik |
|---|---|
| `data/` | Veri modeli, yerel JSON depolama, yedek/CSV |
| `domain/` | KPI, tüketim, ekspertiz ve hatırlatma hesapları |
| `ui/` | Ekranlar, alt sayfalar, grafikler, hasar haritası, temalar |
| `scan/` | CameraX + ML Kit fiş okuma |
| `station/` | OpenStreetMap haritası ve istasyon araması |
| `notify/` | Günlük hatırlatma bildirimi (WorkManager) |

## Dış servisler

Harita karoları `openstreetmap.org`, istasyon listesi Overpass API (yedek: Nominatim) üzerinden gelir.
İstasyon ararken aranan konumun koordinatı bu sunuculara gönderilir. Bunlar ücretsiz, gönüllü
işletilen servislerdir; çok kullanıcılı bir yayın için ücretli bir harita/yer servisine geçilmelidir.
Fiş okuma cihazda çalışır.

Lucide ikonları (ISC) ve Inter yazı tipi (OFL) kullanılmıştır.
