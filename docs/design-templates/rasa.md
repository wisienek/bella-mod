# Arkusz rasy

Skopiujcie ten plik raz na każdą rasę. Wypełnijcie każde `[UZUPEŁNIĆ]`. Kolejne specjalizacje i atrybuty dopiszcie przez skopiowanie bloku.

Postać wybiera najwyżej jedną specjalizację. Dodatnie atrybuty są opcjonalne i kosztują PU. Ujemne atrybuty dostaje każda postać tej rasy i kosztują 0 PU.

Warianty rasy:

- `BASE`: samodzielna rasa, na przykład Człowiek albo Krasnolud
- `SUB_RACE`: podrasa jednej rasy bazowej
- `MIXED`: rasa mieszana z dwóch ras

Pełne wypełnione przykłady są w `przyklady/`.

---

## 1. Tożsamość

| Pole | Wartość |
|---|---|
| ID | [UZUPEŁNIĆ] |
| Nazwa | [UZUPEŁNIĆ] |
| Kod koloru | [UZUPEŁNIĆ] albo `&f` |
| Typ rasy | [UZUPEŁNIĆ] `BASE` / `SUB_RACE` / `MIXED` |
| ID rasy nadrzędnej | [UZUPEŁNIĆ] tylko przy `SUB_RACE` |
| ID rasy rodzica 1 | [UZUPEŁNIĆ] tylko przy `MIXED` |
| ID rasy rodzica 2 | [UZUPEŁNIĆ] tylko przy `MIXED` |
| Szablon modelu gracza | [UZUPEŁNIĆ] albo puste |

Opis, maksymalnie 512 znaków:

```
[UZUPEŁNIĆ]
```

## 2. Ciało i opis

| Pole | Wartość |
|---|---|
| Bazowa siła | [UZUPEŁNIĆ] od `-100` do `100` |
| Bazowa zręczność | [UZUPEŁNIĆ] od `-100` do `100` |
| Bazowa inteligencja | [UZUPEŁNIĆ] od `-100` do `100` |
| Średnia długość życia w latach | [UZUPEŁNIĆ] albo `-1` dla nieśmiertelnych |
| Wzrost min w cm | [UZUPEŁNIĆ] od `50` do `500` |
| Wzrost max w cm | [UZUPEŁNIĆ] od `50` do `500` |

Cechy wyglądu, jedna na linię. Łącznie max 512 znaków.

```
[UZUPEŁNIĆ]
[UZUPEŁNIĆ]
[UZUPEŁNIĆ]
```

Cechy wyróżniające, jedna na linię. Łącznie max 512 znaków.

```
[UZUPEŁNIĆ]
[UZUPEŁNIĆ]
[UZUPEŁNIĆ]
```

## 3. Specjalizacje

Postać może wybrać jedną. Skopiujcie blok dla każdej specjalizacji.

### Specjalizacja A

| Pole | Wartość |
|---|---|
| ID | [UZUPEŁNIĆ] |
| Nazwa | [UZUPEŁNIĆ] |
| Koszt PU | [UZUPEŁNIĆ] |
| Premia siły | [UZUPEŁNIĆ] |
| Premia zręczności | [UZUPEŁNIĆ] |
| Premia inteligencji | [UZUPEŁNIĆ] |

Opis:

```
[UZUPEŁNIĆ]
```

Umiejętności specjalizacji, jedna na linię. To tekst zasad, nie ID umiejętności z katalogu.

```
[UZUPEŁNIĆ]
[UZUPEŁNIĆ]
```

Ograniczenia, jedno na linię.

```
[UZUPEŁNIĆ]
[UZUPEŁNIĆ]
```

### Specjalizacja B

| Pole | Wartość |
|---|---|
| ID | [UZUPEŁNIĆ] |
| Nazwa | [UZUPEŁNIĆ] |
| Koszt PU | [UZUPEŁNIĆ] |
| Premia siły | [UZUPEŁNIĆ] |
| Premia zręczności | [UZUPEŁNIĆ] |
| Premia inteligencji | [UZUPEŁNIĆ] |

Opis:

```
[UZUPEŁNIĆ]
```

Umiejętności specjalizacji, jedna na linię.

```
[UZUPEŁNIĆ]
[UZUPEŁNIĆ]
```

Ograniczenia, jedno na linię.

```
[UZUPEŁNIĆ]
[UZUPEŁNIĆ]
```

## 4. Atrybuty dodatnie

Opcjonalne. Gracz kupuje je za PU. Skopiujcie blok dla każdego atrybutu.

### Atrybut dodatni A

| Pole | Wartość |
|---|---|
| ID | [UZUPEŁNIĆ] |
| Nazwa | [UZUPEŁNIĆ] |
| Genetyczny | [UZUPEŁNIĆ] `tak` / `nie` |
| Koszt PU | [UZUPEŁNIĆ] |
| Premia siły | [UZUPEŁNIĆ] |
| Premia zręczności | [UZUPEŁNIĆ] |
| Premia inteligencji | [UZUPEŁNIĆ] |

Opis:

```
[UZUPEŁNIĆ]
```

Wymagania, jedno na linię. Puste, jeśli brak. To notatka dla MG.

```
[UZUPEŁNIĆ]
```

### Atrybut dodatni B

| Pole | Wartość |
|---|---|
| ID | [UZUPEŁNIĆ] |
| Nazwa | [UZUPEŁNIĆ] |
| Genetyczny | [UZUPEŁNIĆ] `tak` / `nie` |
| Koszt PU | [UZUPEŁNIĆ] |
| Premia siły | [UZUPEŁNIĆ] |
| Premia zręczności | [UZUPEŁNIĆ] |
| Premia inteligencji | [UZUPEŁNIĆ] |

Opis:

```
[UZUPEŁNIĆ]
```

Wymagania, jedno na linię.

```
[UZUPEŁNIĆ]
```

## 5. Atrybuty ujemne

Obowiązkowe dla każdej postaci tej rasy. Koszt PU zawsze 0. Skopiujcie blok dla każdego atrybutu.

### Atrybut ujemny A

| Pole | Wartość |
|---|---|
| ID | [UZUPEŁNIĆ] |
| Nazwa | [UZUPEŁNIĆ] |
| Genetyczny | [UZUPEŁNIĆ] `tak` / `nie` |
| Premia siły | [UZUPEŁNIĆ] kara jako liczba ujemna |
| Premia zręczności | [UZUPEŁNIĆ] |
| Premia inteligencji | [UZUPEŁNIĆ] |

Opis:

```
[UZUPEŁNIĆ]
```

Wymagania, jedno na linię. Zwykle puste.

```
```

### Atrybut ujemny B

| Pole | Wartość |
|---|---|
| ID | [UZUPEŁNIĆ] |
| Nazwa | [UZUPEŁNIĆ] |
| Genetyczny | [UZUPEŁNIĆ] `tak` / `nie` |
| Premia siły | [UZUPEŁNIĆ] |
| Premia zręczności | [UZUPEŁNIĆ] |
| Premia inteligencji | [UZUPEŁNIĆ] |

Opis:

```
[UZUPEŁNIĆ]
```

Wymagania, jedno na linię.

```
```

## 6. Notatki dla MG

Wszystko, co nie wchodzi do pól gry:

```
[UZUPEŁNIĆ]
```
