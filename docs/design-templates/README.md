# Szablony dla zespołów projektowych

Wypełnijcie arkusze i odeślijcie gotowe dane. Jedna rasa to jeden plik. Umiejętności można oddać w tabeli `umiejetnosci.csv`.

Nie dopisujcie własnych pól. Gra czyta tylko pola opisane tutaj.

## Co wypełnić

| Plik | Do czego służy |
|---|---|
| `zasady.md` | Trzy statystyki, PU i zasady tworzenia postaci |
| `rasa.md` | Pusty arkusz jednej rasy: specjalizacje i atrybuty |
| `umiejetnosc.md` | Pusty arkusz jednej umiejętności |
| `umiejetnosci.csv` | Pełna aktualna lista umiejętności do poprawy |
| `ekwipunek.md` | Sloty ekwipunku i słowa kluczowe w lore |
| `LISTA.md` | Pełna lista tego, co już jest w grze, plus warianty do decyzji |
| `przyklady/` | Wypełnione przykłady ras i umiejętności |

Puste i przykładowe JSON-y są w `json/` oraz `przyklady/`. To ten sam format, który ładuje gra.

## Zasady ID

- Tylko małe litery, cyfry, myślnik i podkreślenie
- Maksymalnie 64 znaki
- ID musi być unikalne
- Przykłady: `human`, `wood_elf`, `offensive_bow`, `bitewny_szal`

## Nazwy i kolory

Nazwa może zaczynać się od kodu koloru Minecraft:

- `&0` czarny, `&1` granat, `&2` ciemnozielony, `&3` ciemny turkus
- `&4` ciemnoczerwony, `&5` fiolet, `&6` złoty, `&7` szary
- `&8` ciemnoszary, `&9` niebieski, `&a` zielony, `&b` turkus
- `&c` czerwony, `&d` róż, `&e` żółty, `&f` biały

Piszcie kolor jako `&` i kod, na przykład `&bElf Wysoki`. Nie wklejajcie znaku `§`.

Nazwy i opisy oddajcie po polsku.

## Limity długości

- Nazwa: 64 znaki razem z kodem koloru
- Opis rasy: 512 znaków
- Cechy wyglądu łącznie: 512 znaków
- Cechy wyróżniające łącznie: 512 znaków
- Szablon modelu gracza: 128 znaków, można zostawić puste

## Jak oddać pracę

1. Skopiujcie potrzebny arkusz.
2. Zastąpcie każde `[UZUPEŁNIĆ]`.
3. Jeśli wpis już istnieje, zostawcie jego ID.
4. Oddajcie jeden plik na rasę oraz uzupełnioną tabelę umiejętności.
5. Przy umiejętnościach zawsze wypełnijcie pola dostępu: `dostep`, `auto_do_poziomu`, `max_przy_tworzeniu`, `max_poziom`.
