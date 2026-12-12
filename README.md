# AxoGPT

Minecraft Java 1.21.1 / Fabric için Türkçe konuşabilen yapay zekâ yol arkadaşı projesi.

## İlk sürüm

Bu depo Fabric mod iskeleti ve oyun içi test komutlarıyla başlatıldı:

- /axogpt — yardım
- /axogpt durum — modun yüklendiğini ve orta inatçılık ayarını gösterir
- /axogpt merhaba — test yanıtı

Önemli: Bu ilk sürüm henüz kendi kendine yürüyen, maden kazan veya eşya üreten bir bot değildir. Bunlar sonraki aşamalarda geliştirilecek ve ayrı ayrı test edilecektir.

## Gereksinimler

- Java 21
- Minecraft 1.21.1
- Fabric Loader 0.16.5 veya üzeri
- Fabric API

## Derleme

Gradle ile build görevi çalıştırılır. Çıktı build/libs/ klasöründedir.

## Kurulum

1. Fabric Loader 1.21.1 ve Fabric API kur.
2. Derlenen JAR dosyasını .minecraft/mods klasörüne koy.
3. Tek oyunculu dünyayı aç ve sohbete /axogpt yaz.

## Güvenlik

Yapay zekâ bağlantısı eklendiğinde API anahtarı kaynak koduna veya GitHub deposuna yazılmayacak; kullanıcının bilgisayarında yerel olarak saklanacak.
