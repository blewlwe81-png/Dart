# Dart – aplikacja na Androida

Licznik wyników do darta: X01, Cricket, Dookoła tarczy, Shanghai, Killer.
Wprowadzanie punktów klawiaturą, stuknięciem w tarczę albo głosem (po polsku).
Gracze, historia i statystyki zapisują się w pamięci telefonu.

## Sposób 1: zbuduj APK na GitHubie (bez instalowania niczego)

1. Załóż konto na github.com i utwórz nowe **prywatne** repozytorium.
2. Na stronie repozytorium wybierz „uploading an existing file” i przeciągnij
   całą zawartość tego folderu (razem z ukrytym folderem `.github`).
   Zatwierdź przyciskiem „Commit changes”.
3. Wejdź w zakładkę **Actions**. Zadanie „Zbuduj APK” uruchomi się samo
   i potrwa ok. 3–5 minut.
4. Po zakończeniu otwórz to zadanie i pobierz plik **Dart-apk** z sekcji
   „Artifacts”. Wewnątrz archiwum ZIP jest plik `app-release.apk`.
5. Skopiuj APK na telefon i otwórz go. Android poprosi o zgodę na instalację
   z nieznanego źródła – zezwól dla przeglądarki lub menedżera plików.

## Sposób 2: Android Studio

1. Zainstaluj Android Studio i wybierz **Open**, wskazując ten folder.
2. Poczekaj na synchronizację Gradle.
3. Podłącz telefon (z włączonym debugowaniem USB) i kliknij **Run**,
   albo wybierz *Build > Build App Bundle(s) / APK(s) > Build APK(s)*.

## Ważne

- Aplikacja jest podpisana stałym kluczem `app/dart-keystore.jks`.
  Dzięki temu nowe wersje instalują się jako aktualizacja i **nie kasują**
  zapisanych gier. Nie usuwaj tego pliku. Repozytorium trzymaj jako prywatne.
- Przed publikacją w Google Play wygeneruj własny klucz z innym hasłem
  i zmień dane w `app/build.gradle.kts` (sekcja `signingConfigs`).
- Rozpoznawanie mowy korzysta z usługi Google w telefonie. Przy pierwszym
  użyciu mikrofonu aplikacja poprosi o zgodę.
- Odinstalowanie aplikacji usuwa zapisane dane.
- Wygląd i logika gry są w pliku `app/src/main/assets/index.html`.
  Po zmianie numeru wersji zwiększ `versionCode` w `app/build.gradle.kts`.
