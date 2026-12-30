# Nesland Island Kit

[English](README.md) · **Polski** · [Historia zmian](CHANGELOG.md) · [Wydania](RELEASING.md)

Biblioteki Android współdzielone przez Nesland i Tasker Island Integration. Pobierz kod do folderu obok wybranej aplikacji. Gradle użyje go bez publikacji w Maven.

Przytrzymanie elementu w trybie tłumaczenia wyróżnia go i otwiera menu lub edytor. Obie aplikacje korzystają z tych samych tłumaczeń kreatora, komunikatów o błędach i liczby ikon w [41 wersjach językowych](LOCALIZATION_COVERAGE.md).

| Moduł | Zastosowanie |
| --- | --- |
| island-sdk | Kontrakt dostawcy wyspy i AIDL zgodne z Essentials |
| island-sdk-compose | Obsługa widoków Compose |
| island-cards-core | Modele, walidacja, kolejność i czas wygaśnięcia elementów |
| island-cards-ui | Kreator, podgląd, języki i edycja tłumaczeń |
| island-tasker-plugin | Pola i zapytania wtyczki dla Taskera, MacroDroid i Automate |

Aplikacja odpowiada za uprawnienia, zapis i wysyłanie danych. Natywny kreator Nesland obsługuje osobny rozmiar obrazów w widoku rozwiniętym i kartach podsumowania, bez zmiany formatu dodatków Essentials. Przy aktualizacji elementu pominięcie rozmiaru zachowuje jego wartość, a wybór domyślnego rozmiaru przywraca pierwotne wymiary. Usunięcie strony nie zmienia rozmiaru obrazów na karcie. Własne tłumaczenia pozostają w tej aplikacji, w której je zapisano.

Do kompilacji użyj JDK 21, Android SDK 37.1 i polecenia `.\gradlew.bat testDebugUnitTest assembleDebug`.

Oba moduły SDK są na licencji MIT. Pozostałe moduły są na licencji GPL-3.0-only. Zobacz [licencje](LICENSING.md) i [autorów](THIRD_PARTY_NOTICES.md).

[Zgodność hostów dodatków](PROVIDER_HOSTS.md): twórcy dodatków mogą jawnie dodać obsługę podpisanego Nesland, zachowując obecną obsługę Essentials.
