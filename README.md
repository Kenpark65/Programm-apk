# AppVPN

Native Android-App mit integrierter WireGuard-Tunnelbibliothek und dunklem, türkisfarbenem Dashboard (Designreferenz: bereitgestelltes PC-Dashboard).

## Build über GitHub Actions
Jeder Push auf `main` startet **Build AppVPN APK**. Nach erfolgreichem Build: GitHub → Actions → Build AppVPN APK → neuesten Lauf öffnen → Artifact **AppVPN-debug** herunterladen.

## Einrichtung
1. APK installieren.
2. WireGuard-.conf importieren.
3. Apps auswählen.
4. AppVPN in Android-Einstellungen den Nutzungszugriff erteilen.
5. Automatik starten und Androids VPN-Abfrage bestätigen.

## Hinweise
- Die App benötigt Nutzungszugriff, um die Vordergrund-App zu erkennen.
- Die Überwachung läuft als Vordergrunddienst mit permanenter Benachrichtigung.
- Android-Hersteller können Hintergrunddienste durch Energiesparregeln einschränken.
- Die WireGuard-Konfiguration enthält einen privaten Schlüssel und bleibt lokal auf dem Gerät. Nicht teilen.
- Dieses Projekt ist ein Entwicklungsbuild. Vor Produktivnutzung auf realen Geräten testen; Hintergrund-/Wechselverhalten kann je nach Android-Version variieren.
