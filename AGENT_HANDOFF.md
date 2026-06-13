# D3V2Glyph — Handoff Context

## Goal
Replace the current preview-only D3V2Glyph app with a faithful D3 V2 port that uses the real decompiled CodeEntries objects and recovered assets (sprites + sounds).

## Current State (as of handoff)
- **Preview runtime** (`D3V2PreviewRuntime`) — synthetic walker, DV2 header, button indicators, pulse bar. Not stateful.
- **Renderer** (`ExactD3V2Renderer`) — 160×160 phone rendering with 32×16 content area. Uses V1 sprite families (`spr_agu`, `spr_grey`, `spr_metalgrey`, etc.) and V1-like menu/status/map.
- **State** (`D3V2State`) — `D3V2V1State` with V1 partner roster (8 chars) and evolution chains.
- **Sprite library** (`D3V2SpriteLibrary`) — loads PNGs from `assets/sprites/<name>/` with frame numbering.
- **MainActivity** — placeholder button controls (A/B/C), Auto Walk, Sound, Step Multiplier, Walk 490.
- **strings.xml** — describes V1-style menu/status flow.
- **AndroidManifest** — toy service with Nothing Glyph binding.

## D3 V2 Source of Truth
Recovered assets in `C:\Users\uzuik\Documents\VRmakes\Projects\decomp digivice1\`

### Sprites
`d3_v2_android_named_sprites/Sprites/` — 200+ folders:
- **Base chars**: `spr_agu`, `spr_gabu`, `spr_vee`, `spr_veggiemon`, `spr_worm`, `spr_vee_color`, `spr_vegiemon`
- **Evo stages**: `spr_grey`, `spr_metalgrey`, `spr_garuru`, `spr_weregaruru`, `spr_birdra`, `spr_garuda`, etc.
- **Battle**: `spr_battle_alert_d3v2`, `spr_battle_menu_d3v2`, `spr_battle_push_d3v2`, `spr_battle_card`, `spr_attack_d3v2`, `spr_attack_d3v2_small`
- **UI**: `spr_menu_d3v2`, `spr_menu_stats`, `spr_menu_stats_d3v2`, `spr_status_d3v2`, `spr_hp_bar_d3v2`, `spr_map__d3v2`, `spr_map_change`, `spr_map_cover`
- **Evo**: `spr_evo_filter`, `spr_evo_filter_d3v2`, `spr_evo_sequence_d3v2`, `spr_ready_go_d3v2`, `spr_end_d3v2`
- **Other**: `spr_start`, `spr_start_pop`, `spr_happy`, `spr_defeat`, `spr_card_d3v2`

### Sounds
`d3_v2_android_named_sounds/Sounds/` — 100+ WAV files:
- `sound_select.wav`, `sound_cancel.wav`, `sound_encounter.wav`
- `evolve_*.wav` (evolution sounds)
- `battlemusic_*.wav` (battle music)
- `bgm_*.wav` (background music)
- `obj_*.wav` (object sounds)

### CodeEntries (D3 V2 game logic)
Located in decompiled code as `gml_Object_*_d3_v2_*`:
- **Main flow**: `obj_main_d3_v2` (state machine with BOOT, SELECT, IDLE, MENU, BATTLE, MAP, STATUS, SLOT, CARD, RESCUE screens)
- **Char display**: `obj_show_chars_d3_v2_*`
- **Egg display**: `obj_show_eggs_d3_v2_*`
- **Evolution**: `obj_show_evo_d3_v2_*`
- **Battle**: `obj_battle_d3_v2_*` (state machine with ALERT, MENU, PUSH, EVO, READY_GO, EVO_SEQUENCE, DEVOLVE, SWAP, MINE_ATTACK, ENEMY_ATTACK, FINISH, RESULT phases)
- **Save/Load**: `fun_save_load_d3_v1`
- **Communication**: `fun_dmcomm`
- **Toggle/Advance**: `fun_toggle_and_advance`

## Phases (in order)

### Phase 1: git init + AGENT_HANDOFF.md ✅
- [x] `git init` in D3V2Glyph
- [x] Create this file

### Phase 2: Import real assets
- [ ] Import sprites from `d3_v2_android_named_sprites/Sprites/` to `app/src/main/assets/sprites/`
- [ ] Import sounds from `d3_v2_android_named_sounds/Sounds/` to `app/src/main/assets/`
- [ ] Verify import with file counts

### Phase 3: Study CodeEntries
- [ ] Read key CodeEntries objects
- [ ] Map D3 V2 flow (main, char, menu, battle, save/load)
- [ ] Document state model (V1 vs V2 differences)

### Phase 4: Replace D3V2PreviewRuntime
- [ ] Build real stateful runtime from CodeEntries
- [ ] Wire up state machine transitions
- [ ] Support all screens: BOOT, SELECT, IDLE, MENU, BATTLE, MAP, STATUS, SLOT, CARD, RESCUE

### Phase 5: Rewrite ExactD3V2Renderer
- [ ] Use imported sprites (not synthetic)
- [ ] Fix sprite names for D3 V2 (not V1)
- [ ] Implement all screen renderers

### Phase 6: Fix strings.xml and controls
- [ ] Update strings to reflect D3 V2 behavior
- [ ] Wire up MainActivity buttons properly
- [ ] Update status text

### Phase 7: Rebuild and push APK
- [ ] `./gradlew assembleDebug`
- [ ] Verify signing
- [ ] Push to `\\192.168.0.10\data\incoming\`

## Key Decisions
- **V1 vs V2**: Current app assumes V1 sprite families. D3 V2 uses different sprite names and layout. Must switch.
- **Sprite naming**: D3 V2 uses `spr_vee`, `spr_veggiemon`, `spr_vegiemon` (not V1's `spr_biyo`, etc.)
- **Sound integration**: D3 V2 uses named sounds, not synthesized. Import and wire up.
- **CodeEntries flow**: The state machine is in `obj_main_d3_v2` — this is the single source of truth for screen transitions.

## Files to Touch
| File | Action |
|------|--------|
| `D3V2PreviewRuntime.kt` | Replace with real stateful runtime |
| `ExactD3V2Renderer.kt` | Rewrite for D3 V2 screens |
| `D3V2State.kt` | Update to D3 V2 state model |
| `D3V2SpriteLibrary.kt` | Update asset paths |
| `MainActivity.kt` | Wire up controls |
| `strings.xml` | Update labels |
| `AndroidManifest.xml` | Verify service config |

## Open Questions
- What is the exact layout of D3 V2 screens vs V1?
- How does the Nothing Glyph ToyService protocol work?
- What are the exact sound names for each event?
- How does save/load work in D3 V2?
