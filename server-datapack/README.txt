BellaMod Curios – datapack do serwera

Instalacja:
  A) Jako .zip: spakuj zawartość tego folderu (pack.mcmeta + data/) do .zip. Wklej zip do
     <świat>/datapacks/, np. world/datapacks/bellamod-curios.zip
  B) Jako folder: skopiuj ten folder jako world/datapacks/bellamod-curios/

Config (ważne): Jeśli serwer/klient ma w config/curios-common.toml wpis slots = [...], to ten
config nadpisuje datapack. W każdej definicji slota musi być:
  validators=curios:tag,bellamod:lore_slot,bellamod:curio_nbt
Skopiuj config z pliku curios-common.toml.example do config/curios-common.toml na serwerze
(lub ustaw taką linię slots ręcznie). Potem restart serwera.

Potem: uruchom serwer lub /reload. Wymagane: BellaMod + Curios.

Zawartość: sloty Curios, tagi itemów, entity player, przykład configu.
