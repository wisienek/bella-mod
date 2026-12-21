# Pełna lista do przekazania zespołom

To jest aktualny stan gry plus warianty, które trzeba dopisać albo potwierdzić. Szczegóły liczb są w plikach ras i w `umiejetnosci.csv`.

## Rasy już w grze

Wszystkie obecne rasy są typu `BASE`. Nie ma jeszcze podras ani ras mieszanych jako osobnych wpisów.

| ID | Nazwa | Siła | Zręczność | Inteligencja | Życie | Wzrost |
|---|---|---:|---:|---:|---|---|
| human | Człowiek | 15 | 5 | 10 | 100 lat | 160-190 cm |
| dwarf | Krasnolud | 15 | 5 | 10 | 350 lat | 130-150 cm |
| high_elf | Elf Wysoki | 5 | 10 | 15 | nieśmiertelny | 200-230 cm |
| wood_elf | Elf Leśny | 5 | 15 | 10 | 350 lat | 180-200 cm |
| drow | Drow | 5 | 15 | 10 | 300 lat | 160-180 cm |

Pełne JSON-y tych ras są w `przyklady/rasy/`.

### Człowiek

Specjalizacje: Nurmengardczyk, Hirończyk, Nichończyk, Korisyńczyk, Skaliczanin, Shrii

Atrybuty dodatnie: Bitewny szał, Majsterkowicz, Morale, Wrodzony talent magiczny, Twardogłowy, Hartowanie, Człowiek z blizną

Atrybuty ujemne: Chorowici, Słaba regeneracja

### Krasnolud

Specjalizacje: Węglobrody, Srebrnobrody, Ognistobrody, Burobrodzi, Krasnolud głębinowy, Krasnolud Cesarski

Atrybuty dodatnie: Odporność na ogień, Kamienna skóra, Magiczny kowal, Sprinter

Atrybuty ujemne: Smocza gorączka, Krótkie nóżki

### Elf Wysoki

Specjalizacje: Ithil Gul'noa, Ithil'Megil, Mirima'Ithil

Atrybuty dodatnie: Lunarna alchemia, Elfi wzrok, Psioniczny wpływ, Księżycowa sprawność

Atrybuty ujemne: Demoniczna podatność, Niska tężyzna

### Elf Leśny

Specjalizacje: Mharien, Talan, Samno

Atrybuty dodatnie: Leśna zwinność, Zjednoczenie z naturą, Sokole oko, Silny jak dąb

Atrybuty ujemne: Słaba krzepa, Jedność z naturą

### Drow

Specjalizacje: Wyznawca Lolth, Wyznawca Vhaerauna, Wyznawca Eilistraee

Atrybuty dodatnie: Infrawizja, Termowizja, Perfekcyjny kamuflaż, Siła otchłani

Atrybuty ujemne: Delikatny wzrok, Słabowity

## Warianty ras do decyzji

Obecnie kasty i pochodzenie siedzą w specjalizacjach. Jeśli zespół chce osobne wpisy, wypełnijcie je jako nowe rasy.

| Proponowane ID | Typ | Rodzic / rodzice | Po co |
|---|---|---|---|
| [UZUPEŁNIĆ] | SUB_RACE | [UZUPEŁNIĆ] | Podrasa z własnymi statystykami, wyglądem i atrybutami |
| [UZUPEŁNIĆ] | MIXED | [UZUPEŁNIĆ] + [UZUPEŁNIĆ] | Rasa mieszana |
| [UZUPEŁNIĆ] | BASE | brak | Nowa rasa bazowa |

Przykłady formatu, niegotowe do wrzucenia bez akceptacji:

- `przyklady/podrasa-elf-ksiezycowy.json`
- `przyklady/rasa-mieszana-polelf.json`

## Umiejętności już w grze

Domyślnie każda ma: `access=open`, `max_level=5`, `creation_max_level=3`, `auto_approve_up_to=3`. Czyli dostępna dla wszystkich, przy tworzeniu do 3, od poziomu 4 wymaga MG.

Pełna tabela z opisami i premiami: `umiejetnosci.csv`.

### Ofensywne

| ID | Nazwa |
|---|---|
| offensive_sword_one_handed | Walka mieczem jednoręcznym |
| offensive_sword_two_handed | Walka mieczem dwuręcznym |
| offensive_axe | Walka toporem |
| offensive_mace | Walka maczugą |
| offensive_spear | Walka włócznią |
| offensive_dagger | Walka sztyletem |
| offensive_unarmed | Walka wręcz |
| offensive_bow | Łucznictwo |
| offensive_crossbow | Kusznictwo |

### Defensywne

| ID | Nazwa |
|---|---|
| defensive_block | Blokowanie |
| defensive_dodge | Uniki |
| defensive_shield | Mistrzostwo tarczy |
| defensive_armor_light | Pancerz lekki |
| defensive_armor_heavy | Pancerz ciężki |

### Rzemiosło

| ID | Nazwa |
|---|---|
| craft_blacksmithing | Kowalstwo |
| craft_leatherworking | Garbarstwo |
| craft_tailoring | Krawiectwo |
| craft_woodworking | Stolarstwo |
| craft_jewelry | Jubilerstwo |
| craft_cooking | Gotowanie |
| craft_alchemy | Alchemia |
| craft_enchanting | Zaklinanie |

### Nauka

| ID | Nazwa |
|---|---|
| science_medicine | Medycyna |
| science_herbalism | Zielarstwo |
| science_engineering | Inżynieria |
| science_mathematics | Matematyka |
| science_history | Historia |
| science_linguistics | Językoznawstwo |
| science_astronomy | Astronomia |

### Przystosowanie

| ID | Nazwa |
|---|---|
| adaptation_survival | Przetrwanie |
| adaptation_swimming | Pływanie |
| adaptation_tracking | Tropienie |
| adaptation_riding | Jeździectwo |
| adaptation_stealth | Skradanie |
| adaptation_climbing | Wspinaczka |
| adaptation_lockpicking | Otwieranie zamków |
| adaptation_pickpocket | Kradzież kieszonkowa |

### Magia

| ID | Nazwa |
|---|---|
| magic_destruction | Magia zniszczenia |
| magic_protection | Magia ochrony |
| magic_healing | Magia uzdrawiania |
| magic_illusion | Magia iluzji |
| magic_knowledge | Magia poznania |
| magic_alteration | Magia przemiany |
| magic_conjuration | Magia przywoływania |
| magic_rejection | Magia odrzucenia |
| magic_telekinesis | Telekineza |

Brakuje typu `racial` w obecnym katalogu. Jeśli umiejętność ma być tylko rasowa, oznaczcie typ `racial` i ustawcie dostęp.

## Warianty dostępu umiejętności do decyzji

Dla każdej umiejętności z CSV potwierdźcie albo zmieńcie kolumny `max_poziom`, `max_przy_tworzeniu`, `auto_do_poziomu`, `dostep`.

| Przykład | Plik | Kiedy używać |
|---|---|---|
| Zwykła, auto do 3 | `przyklady/umiejetnosc-otwarta.json` | Większość katalogu |
| Zawsze na prośbę | `przyklady/umiejetnosc-na-prosbe.json` | Rzadkie albo fabularne szkoły |
| Prośba już od poziomu 2 | `przyklady/umiejetnosc-prosba-od-2.json` | Szybko robi się zbyt mocna |
| Auto aż do 5 | `przyklady/umiejetnosc-auto-do-5.json` | Proste umiejętności bez MG |
| Niedostępna przy tworzeniu | `przyklady/umiejetnosc-nie-przy-tworzeniu.json` | Trzeba najpierw zagrać albo mieć nauczyciela |
| Ukryta, tylko od MG | `przyklady/umiejetnosc-ukryta.json` | Nagrody fabularne |
| Tylko wybrani gracze | `przyklady/umiejetnosc-biala-lista.json` | Umiejętność postaci albo frakcji |

## Sloty ekwipunku

Helm, Gorget, Pauldron, Bracer, Gloves, Cuirass, Tassets, Boots, Back, Belt, Ring, Amulet, Dagger, Backpack.

Szczegóły i liczby slotów: `ekwipunek.md`.

## Czego jeszcze nie ma w danych

Zespoły mogą to dopisać, jeśli ma wejść do gry:

- Podrasy i rasy mieszane jako osobne wpisy
- Umiejętności rasowe
- Umiejętności tylko na prośbę
- Umiejętności niedostępne przy tworzeniu postaci
- Pełne zasady poziomów 1-5 w podręczniku, poza krótkim opisem w grze
