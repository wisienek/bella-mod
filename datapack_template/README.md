# Bella Curios config datapack

Copy this folder into `world/datapacks/` to customize Curios slots and the Equipment GUI layout.

## Structure

```
datapack_template/
├── pack.mcmeta
├── README.md
└── data/
    ├── curios/
    │   ├── entities/
    │   │   └── player.json      # Which entities get which slot types and counts
    │   └── slots/
    │       └── <slot_id>.json   # One file per slot type (e.g. ring.json, belt.json)
    └── bellamod/
        └── curios_layout.json   # Equipment screen: left/right/bottom zones and order
```

## Curios (slot definitions)

- **`data/curios/entities/player.json`**  
  Assigns slot types to the player. Each entry: `"type": "<slot_id>"`, `"amount": N`.  
  Slot IDs must have a matching file under `data/curios/slots/<slot_id>.json`.

- **`data/curios/slots/<slot_id>.json`**  
  Per-slot config. Typical fields:
  - `size`: number of slots of this type (often 1)
  - `validators`: list of validator IDs (e.g. `"curios:tag"`, `"bellamod:lore_slot"`)

Add one JSON file per slot type you use in `entities/player.json` (e.g. `ring.json`, `belt.json`, `amulet.json`).

## Bella mod (Equipment GUI layout)

- **`data/bellamod/curios_layout.json`**  
  Controls where each slot type appears on the Equipment tab:
  - **`leftColumns`** / **`rightColumns`**: 2–4. Column count for left/right grids.
  - **`slots`**: map of slot ID → `{ "zone": "left"|"right"|"bottom", "order": number }`.  
    Order defines order within that zone. Bottom zone wraps at 5 slots per row; extra rows are below.

**Note:** The mod loads `curios_layout.json` from the **resource manager** (resource packs + mod jar). For a world-only datapack, the layout is used if the pack is also enabled as a resource pack, or if the mod falls back to its default layout.
