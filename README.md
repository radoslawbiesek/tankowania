# Tankowania

Prosty dziennik tankowań na iPhone'a. Działa bez serwera i bez konta: wszystko zapisuje w pliku
CSV na telefonie, a kopię w folderze wskazanym przez użytkownika, np. w iCloud Drive.

Kotlin Multiplatform + Compose Multiplatform. Wersja desktopowa służy tylko do pracy i testów.

## Praca na komputerze

Wymagany JDK 21.

```bash
./gradlew :composeApp:run                        # uruchom
./gradlew :composeApp:desktopTest                # testy
./gradlew :composeApp:compileKotlinIosArm64      # sprawdź kod iOS, działa też na Linuksie
```

Dane wersji desktopowej leżą w `~/.local/share/tankowania` (zmienisz to przez `TANKOWANIA_DIR`).

## Wydanie

Tag `vX.Y.Z` buduje niepodpisany IPA i publikuje go w Releases razem z `source.json`.
Adres źródła do dodania w SideStore:

```
https://github.com/radoslawbiesek/tankowania/releases/latest/download/source.json
```

Nie usuwaj aplikacji z telefonu, żeby ją zaktualizować, bo usuniesz też lokalne dane.
