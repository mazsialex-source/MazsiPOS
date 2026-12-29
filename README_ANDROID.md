# MazsiPOS Android kliens v0.2

Android WebView alkalmazás a MazsiPOS helyi hálózati szerveréhez.

## APK build
A GitHub Actions automatikusan lefordítja a debug APK-t minden main ágra kerülő commitnál, vagy kézzel az Actions fülről indítható.
Az elkészült APK az Actions futás Artifact részéből tölthető le.

## Használat
Indítsd el a MazsiPOS Node.js szervert a PC-n. A telefon és a PC legyen ugyanazon a Wi-Fi-hálózaton. Az alkalmazás első indításakor add meg a szerver címét, például http://192.168.1.25:3000.

## Biztonság
Ez prototípus, nem éles használatra készült: nincs hitelesítés, HTTPS-kényszerítés, szerepkör-ellenőrzés vagy hivatalos számlázóintegráció. Ne tedd ki közvetlenül az internetre.
