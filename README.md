# Familienplaner

Gemeinsamer Familien-Terminkalender für Android: Termine mit Unterpunkten, Teilnehmern,
Wiederholungen und Erinnerungen. Änderungen anderer Familienmitglieder erscheinen im
Aktivitäts-Feed und als Benachrichtigung (sofort bei offener App, sonst etwa alle 15 Minuten).

## Technik
Kotlin, Jetpack Compose (Material 3), Firebase Anonymous Auth + Cloud Firestore (Gratis-Tarif),
WorkManager. Build über GitHub Actions (`.github/workflows/build.yml`).

## Firebase einrichten
1. Projekt in der Firebase-Konsole anlegen, Authentication > Anonym aktivieren.
2. Firestore-Datenbank (europe-west3) anlegen und die Regeln aus `firestore.rules` veröffentlichen.
3. Android-App mit Paketname `de.familienplaner.app` registrieren, `google-services.json` nach `app/` legen.

## Signieren
Secrets `KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD`. Der Keystore muss
immer derselbe bleiben, sonst lassen sich Updates nicht über die alte Version installieren.
