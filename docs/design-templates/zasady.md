# Statystyki, PU i tworzenie postaci

Tu są liczby wspólne dla ras i umiejętności. Jeśli zostawicie pole puste, zostanie obecna wartość.

## Tylko trzy statystyki

Gra nie ma innych statystyk. Rasa, specjalizacja, atrybut i umiejętność mogą zmieniać tylko:

| Statystyka | Nazwa w grze | Co ustalacie |
|---|---|---|
| Strength | Siła | Baza rasy, premie, kary |
| Agility | Zręczność | Baza rasy, premie, kary |
| Intelligence | Inteligencja | Baza rasy, premie, kary |

Bazowe statystyki rasy to liczby całkowite od `-100` do `100`.

Obecne bazy:

| ID rasy | Siła | Zręczność | Inteligencja |
|---|---:|---:|---:|
| human | 15 | 5 | 10 |
| dwarf | 15 | 5 | 10 |
| high_elf | 5 | 10 | 15 |
| wood_elf | 5 | 15 | 10 |
| drow | 5 | 15 | 10 |

### Docelowe bazy

| ID rasy | Siła | Zręczność | Inteligencja |
|---|---:|---:|---:|
| [UZUPEŁNIĆ] | | | |
| [UZUPEŁNIĆ] | | | |
| [UZUPEŁNIĆ] | | | |

## PU

PU to pula punktów na specjalizacje, dodatnie atrybuty rasy i umiejętności.

| Zasada | Obecna wartość | Wartość docelowa |
|---|---|---|
| Startowe PU nowej postaci | 35 | [UZUPEŁNIĆ] |
| Limit oczekujących próśb o umiejętność | 10 | [UZUPEŁNIĆ] |
| Domyślny max poziom przy tworzeniu | 3 | [UZUPEŁNIĆ] |
| Domyślny max poziom w grze | 5 | [UZUPEŁNIĆ] |
| Domyślne auto-zatwierdzenie do poziomu | 3 | [UZUPEŁNIĆ] |

Koszt poziomu N:

`koszt_bazowy + koszt_za_poziom * (N - 1)`

Przykład: baza `1`, za poziom `1`. Poziom 1 kosztuje 1. Wejście na poziom 3 od zera kosztuje 1+2+3 = 6.

Premia statystyki na poziomie N:

`premia_na_poziom * N`

Przykład: `sila_na_poziom` 2 na poziomie 3 daje +6 Siły.

## Jak liczy się suma statystyk

1. Baza z rasy.
2. Wszystkie ujemne atrybuty rasy. Są obowiązkowe i kosztują 0 PU.
3. Wybrana specjalizacja. Postać może mieć tylko jedną.
4. Kupione dodatnie atrybuty rasy.
5. Zatwierdzone umiejętności, skalowane poziomem.

## Dostęp do umiejętności

Każda umiejętność ma własne zasady. Domyślnie działa tak jak dziś: dostępna dla wszystkich, przy tworzeniu do poziomu 3, auto do poziomu 3, od 4 wymaga MG.

| Pole | Znaczenie |
|---|---|
| `dostep` / `access` | Kto widzi umiejętność i czy zawsze trzeba prosić MG |
| `auto_do_poziomu` / `auto_approve_up_to` | Do tego poziomu umiejętność wchodzi od razu |
| `max_przy_tworzeniu` / `creation_max_level` | Najwyższy poziom przy tworzeniu postaci. `0` = niedostępna przy tworzeniu |
| `max_poziom` / `max_level` | Najwyższy poziom w ogóle, od 1 do 5 |

Wartości `dostep`:

| Wartość | Znaczenie |
|---|---|
| `open` | Wszyscy. Auto do `auto_do_poziomu`, wyżej prośba do MG |
| `request` | Wszyscy widzą, ale każdy poziom wymaga zgody MG |
| `whitelist` | Tylko gracze z listy. Każdy poziom wymaga zgody MG |
| `blacklist` | Wszyscy poza listą |
| `hidden` | Niewidoczna dla graczy. Nadaje tylko administracja |

Przykłady decyzji:

| Chcecie | Ustawcie |
|---|---|
| Zwykła umiejętność, auto do 3, od 4 prośba | `open`, auto `3`, tworzenie `3`, max `5` |
| Zawsze tylko na prośbę | `request` |
| Auto tylko poziom 1, od 2 prośba | `open`, auto `1` |
| Auto aż do 5, bez MG | `open`, auto `5` |
| Nie do wzięcia przy tworzeniu postaci | `max_przy_tworzeniu` = `0` |
| Tylko poziom 1-2 w całej grze | `max_poziom` = `2` |
| Umiejętność fabularna tylko od MG | `hidden` albo `request` |

## Czego gra nie sprawdza

To są zasady dla MG. Wpiszcie je w opis albo wymagania. Gra ich nie egzekwuje.

- Kategorie obrażeń
- Zasady broni
- Szkoły magii
- Wzrost i wygląd
- Wymagania typu "przeżył dwa razy obrażenia IV kategorii"
