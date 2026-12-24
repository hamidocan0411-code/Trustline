# İş Radarı – PC Alıcısı (ilk prototip)

Bu klasör, Trustline ana uygulamasından bağımsız bir Chrome/Edge Manifest V3 uzantısıdır.

## Kurulum
1. Chrome veya Edge'de chrome://extensions ya da edge://extensions aç.
2. Geliştirici modunu aç.
3. Paketlenmemiş öğe yükle seçeneğiyle bu klasörü seç.
4. WhatsApp Web'i aç, QR kodunu kendi telefonunla okut ve sohbet/grupları görüntüle.
5. Uzantı simgesinden filtreleri ayarla. Bilgisayar ve WhatsApp Web açık kalmalıdır.

## Güvenlik ve sınırlar
- Uzantı hiçbir mesaj göndermez, alıntılamaz, yanıtlamaz veya işi kabul etmez.
- Yalnızca WhatsApp Web sayfasında DOM'a yüklenmiş mesaj metinlerini tarar.
- WhatsApp Web arayüzü değişirse seçiciler bozulabilir; bu nedenle ilk sürüm deneysel prototiptir.
- Fiyat/anahtar kelime filtreleri başlangıç seviyesindedir. İlçe, mesafe, TL/km, konum ve iPhone push senkronizasyonu henüz tamamlanmadı.
- Mesaj içeriği tarayıcının yerel depolamasında tutulur; bu prototip Firebase'e veri göndermez.
- Bildirim tıklamasıyla sohbeti açma ve tam mesaj bağlantısı sonraki sürümdedir; tek mesaja atlama garantisi yoktur.

## Test
Önce deneme grubunda farklı ilanlarla (fiyatlı/fiyatsız, hariç kelimeli, yinelenen) kontrol et. Gerçek iş akışında kullanmadan önce yakalama doğruluğunu test et.
