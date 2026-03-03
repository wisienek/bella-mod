# Curios Slot Rollout

## Server-side authority

Use Curios datapack data as the source of truth for slot layout and counts.

- Runtime override pack: `server/world/datapacks/bella_curios_slots`
- Player slot mapping: `data/curios/entities/player.json`
- Slot definitions: `data/curios/slots/*.json`

Apply changes in this datapack and run `/reload` on the server.

## Client-side notes

Client config is UI-only and does not control slot counts.

- Client file: `client/config/curios-client.toml`
- Keep `renderCurios` and `enableButton` enabled for visibility.
- Use button offsets only for layout tweaks.

## Optional fallback

`server/config/curios-common.toml` can contain slot overrides, but datapack data should stay the primary configuration path for multiplayer consistency.
