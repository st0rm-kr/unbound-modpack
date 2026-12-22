# Pocket Bosses (`pocketbosses`) — Authoritative Architecture & Implementation Spec

> **Target Platform**: Minecraft `1.21.1` · NeoForge `21.1.268` · Java `21`  
> **Mod ID**: `pocketbosses` · **Display Name**: `Pocket Bosses` (中文：`口袋首领`)  
> **Standalone Guarantee**: ZERO hard dependencies on any third-party mod (no GeckoLib, no `unbound_*`, no compile/runtime imports from Boss mods). Single standalone `.jar` publishable to Modrinth & CurseForge and auto-integrated into the UNBOUND modpack.

---

## 1. Per-Mod Additive Activation Rule (CRITICAL)

Every built-in Boss entry MUST declare both `sourceModId` and `entityId`:
- Activation rule at startup / world sync:
  ```java
  boolean active = ("minecraft".equals(def.sourceModId()) || ModList.get().isLoaded(def.sourceModId()))
          && BuiltInRegistries.ENTITY_TYPE.containsKey(def.entityId());
  ```
- Vanilla-only players → ONLY Vanilla 4 Bosses activate (`X / 4`), ZERO errors/warnings.
- Vanilla + Cataclysm → Vanilla 4 + Cataclysm 8 activate (`X / 12`).
- Vanilla + Twilight Forest → Vanilla 4 + Twilight Forest 8 activate (`X / 12`).
- UNBOUND modpack (Vanilla + Cataclysm + BOMD + Mowzie + Block Factory) → exact 24 Bosses activate (`X / 24`).
- **Extensible 3-Layer Registry**:
  1. **Built-in Hand-Crafted Roster (32 Bosses)** across 6 mods (`minecraft`, `cataclysm`, `bosses_of_mass_destruction`, `mowziesmobs`, `block_factorys_bosses`, `twilightforest`).
  2. **Datapack JSON Overrides (`data/<ns>/pocket_bosses/*.json`)** allowing modpack authors to add/customize any Boss entry.
  3. **Optional `#c:bosses` / `#neoforge:bosses` Tag Fallback** (`autoSupportTaggedBosses = true` in config): any installed modded entity tagged as a boss that is not already in the built-in roster is dynamically registered under its own `entityId.getNamespace()` with a generic Chibi archetype + element-inferred passive & ultimate!

---

## 2. Reserved Future-Proof Pet Growth & Progression API (`dev.modmind.pocketbosses.api.*`)

v0.1 focuses on core pet loop + Q-version models + passives + `V` ultimates + revival ritual, **while strictly reserving clean, persisted, extensible interfaces for future v0.2+ pet raising (levels, gear, food, multi-skill unlocking)**:

1. **`PetProgressionData`** (Codec + NBT persisted on `PocketBossEntity` AND preserved inside `DormantBossCoreItem` & `BossPetEggItem` `DataComponents` so revival NEVER loses progress):
   - `int level` (default `1`, max `50`), `int experience` (`xp`), `int bondLevel` (default `1`), `int affection` (`0..100`)
   - `Set<ResourceLocation> unlockedSkills` (allows future level-up unlocking of extra Boss skills!)
   - `int combatKills`, `long totalDamageDealt`
   - Clean methods: `addExperience(int amount)`, `xpRequiredForNextLevel()`, `addAffection(int amount)`, `unlockSkill(ResourceLocation id)`.
2. **`IPetSkill` & `PetSkillSlot` & `SkillUnlockSpec`**:
   - `enum PetSkillSlot { PASSIVE, ULTIMATE_PRIMARY, ULTIMATE_SECONDARY, SYNERGY }`
   - `record SkillUnlockSpec(ResourceLocation skillId, PetSkillSlot slot, int requiredLevel)`
   - Every `BossDefinition` carries `List<SkillUnlockSpec> skills`. In v0.1, Passive & Primary Ultimate unlock at `requiredLevel = 1`; future Boss skills simply attach with `requiredLevel = 5 / 10 / 20` with zero breaking changes.
3. **`PetEquipmentSlot` & `PetEquipmentInventory` & `PetStatModifier`**:
   - `enum PetEquipmentSlot { HEAD_CHARM, WEAPON_CORE, AURA_RELIC }`
   - Clean 3-slot `SimpleContainer` / `ItemStack` map persisted on `PocketBossEntity` and carried inside `DormantBossCoreItem`.
   - `IPetEquipmentItem` interface returning `PetStatModifier(bonusMaxHp, bonusAttack, bonusArmor, cooldownMultiplier)` so future pet gear items plug right in!
4. **`IPetFoodRegistry` & `PetFoodSpec`**:
   - Registry mapping `Item` or `TagKey<Item>` -> `PetFoodSpec(healAmount, bonusXp, affectionGain, durationTicks, optionalEffect)`.
   - Default v0.1 entries: cooked meats, golden apple, enchanted golden apple, chorus fruit, blaze powder, packed ice (matching Boss elements) so feeding already heals & grants XP/affection cleanly!
5. **`PetStatCalculator`**:
   - Single authoritative calculator combining `BossBaseStats + LevelCurve + PetEquipmentInventory modifiers + Config multipliers` -> effective MaxHP, AttackDamage, Armor, MoveSpeed, UltimateCooldown.

---

## 3. Core Gameplay Loop (v0.1 Acceptance Scope)

### 3.1 First-Kill Guaranteed Pet Egg Drop
- Per-player `PlayerCodexData` (`NeoForge AttachmentType` with `copyOnDeath()`): tracks `unlockedBosses`, `firstKillEggGranted`, `killCounts`, `preferredPrimaryBoss`, `cosmeticsOnly`.
- On `LivingDeathEvent` of any active Boss:
  - Identify killer + all players within `48` blocks who damaged the Boss (tracked via `LivingIncomingDamageEvent`).
  - Unlock Codex entry + grant custom Toast/Advancement for participating players.
  - If killer (or participating player) has NOT received this Boss's first-kill egg yet: **100% guaranteed drop of `pocketbosses:boss_pet_egg`** (with `BossPetDataComponent` storing `bossId`, tint colors, etc.)!
  - Subsequent kills: configurable drop chance (`repeatKillEggDropChance = 0.15` in `pocketbosses-common.toml`).

### 3.2 Loyal Independent Tamed Entity (`PocketBossEntity extends TamableAnimal`)
- Using (`useOn`) `BossPetEggItem` on any block spawns & tames `PocketBossEntity` **loyal to whoever used the egg** (so eggs can be gifted/traded!).
- **Right-click (owner, empty hand or non-food)**: Toggles **Sit (原地蹲下)** / **Follow (跟随)** with sitting pose, heart/elemental particles, pitch-shifted cute Boss sound, and actionbar message (`迷你焰魔 已原地蹲下` / `迷你焰魔 开始跟随你`).
- **Right-click (owner, with pet food)**: Feeds pet via `IPetFoodRegistry` (heals HP, adds XP & affection, plays happy particles/sound).
- **Shift + Right-click (owner)**: Sets this pet as owner's **Active Primary Pet** (prioritized for `V` ultimate & passive) and shows a concise status line (Lv, HP, kills, passive, `V` skill).
- **Combat & Movement AI**:
  - `SitWhenOrderedToGoal`, `MeleeAttackGoal`, `FollowOwnerGoal` (teleports smoothly when >14 blocks away while following), `OwnerHurtByTargetGoal`, `OwnerHurtTargetGoal`, `FloatGoal`, `LookAtPlayerGoal`, `RandomLookAroundGoal`.
  - Hovering/flying Boss archetypes (Ender Dragon, Wither, Elder Guardian, Ignis, Harbinger, Leviathan, Scylla, Night Lich, Gauntlet, Obsidilith, Infernal Dragon, Ur-Ghast, Snow Queen) smoothly hover slightly off ground & have no fall damage; grounded archetypes hop/trot cleanly with gentle step height.
  - Never attacks owner, teammates (same team/scoreboard), or other tamed pets; never griefs blocks; never fights while sitting!

### 3.3 Passive Abilities & `V` Key Boss Ultimates
- **Passive Tick**: Runs only for the owner's single active following primary pet within 16 blocks (unless `cosmeticsOnly == true` in Codex).
- **Keybind `V` (`key.pocketbosses.cast_ultimate`)**:
  - Sends `CastUltimatePayload` to server -> finds owner's active following `PocketBossEntity` (preferring primary pet, falling back to nearest following pet within 24 blocks).
  - Checks per-pet cooldown (20–30s, scaled by `PetStatCalculator` & config) -> triggers pet's `castAnimationTicks` + executes Boss's authentic signature ultimate aimed along owner's look ray (NO terrain destruction by default; `allowUltimateTerrainDamage = false` in config!).
  - Client HUD renders a sleek compact bottom-right mini-widget ONLY while the player has a following Pocket Boss: displays pet name, HP bar, `V` skill name & circular/bar cooldown timer!

### 3.4 Knockout, pickup and revival

At zero HP, `PocketBossEntity.die` drops one **Knocked-Out Boss** (`pocketbosses:dormant_boss_core`). Its `PetSnapshotComponent` carries the boss ID, owner UUID, custom name, progression, equipment, remaining cooldown, sitting flag, tint and pet UUID. Q drops, fire damage, expiration and the void follow ordinary item rules. A lost item takes its snapshot with it.

The server places an actual pet at the supporting surface with the player's yaw. The item is spent only after the entity joins the level. The entity synchronizes and saves `State` and `ReviveTicks` alongside `PocketBoss`. Missing state in existing saves defaults to awake.

| State | Server behavior | Presentation |
| --- | --- | --- |
| `ALIVE` (0) | Normal following, combat, feeding and cooldown. | Normal pose, configured glow and HUD eligibility. |
| `DOWNED` (1) | Owner Shift + right-click returns the complete snapshot to inventory or drops it at their feet. Right-click with the catalyst starts revival. Other clicks show a hint. | The rig lies still against the ground, with dim eyes and a small smoke puff every 20 ticks. |
| `REVIVING` (2) | One catalyst has been spent. Only loaded ticks count down from 70. Repeated clicks cannot spend another item or pack the pet. | A gold beacon beam stays at the placement point. The model rises 1.25 blocks, rotates upright and spins once. Eyes resume after 45% when enabled. Rising chimes and spiral particles track the countdown. |

Both recovery states suspend movement, gravity, targeting, AI, cooldown and ordinary damage. Generic kill and void damage still apply. `Network.following` excludes these pets from HUD, passive and V selection. `Skills.use` also rejects direct calls.

The default catalyst is `minecraft:golden_apple`, configurable through `revivalCatalyst`. On tick 70 the same entity wakes at full HP with sitting cleared, gravity and AI restored, and the saved cooldown intact. A golden burst, hearts and an actionbar message mark completion. Levitation and the short landing are visual offsets. The server never teleports the body to animate it.

---

## 4. 32 Hand-Crafted Q-Version Chibi 3D Models & Textures

Reference the 6 approved concept sheets in `docs/concept_art/`:
- `01_vanilla.jpg`: Ender Dragon, Wither, Warden, Elder Guardian
- `02_cataclysm_a.jpg`: Ignis, Netherite Monstrosity, Ender Guardian, The Harbinger
- `03_cataclysm_b.jpg`: The Leviathan, Ancient Remnant, Maledictus, Scylla
- `04_bomd.jpg`: Night Lich, Nether Gauntlet, Obsidilith, Void Blossom
- `05_mowzie_yeti.jpg`: Frostmaw, Ferrous Wroughtnaut, Umvuthi, Skor the Yeti
- `06_blockfactory.jpg`: Helvar (Underworld Knight), Ashlord (Infernal Dragon), Sirok (Sandworm), Nerakyss (Kraken)
- **+ Twilight Forest 8** in the exact same Q-version blocky Chibi style: Naga (`twilightforest:naga`), Twilight Lich (`twilightforest:lich`), Minoshroom (`twilightforest:minoshroom`), Hydra (`twilightforest:hydra`), Knight Phantom (`twilightforest:knight_phantom`), Ur-Ghast (`twilightforest:ur_ghast`), Alpha Yeti (`twilightforest:alpha_yeti`), Snow Queen (`twilightforest:snow_queen`).

### Rendering Quality Bar (STRICT ACCEPTANCE CRITERIA!)
- **NO ugly 1-cube/2-cube placeholders!**
- Build rich, articulated Q-version `ModelPart` archetypes matching the concept art (oversized cute blocky head + expressive eyes + distinct horns/crowns/wings/shields/weapons/fins/tentacles/petals/coils — **minimum 10–24 sub-cubes per archetype**, with dedicated per-Boss structural attachments so every single Boss is unmistakably recognizable by silhouette!).
- Generate crisp `64×64` pixel-art base textures (`textures/entity/boss/<id>.png`) AND matching `64×64` emissive glow textures (`textures/entity/boss/<id>_emissive.png`) rendered via `RenderType.eyes(...)` so eyes, runes, Warden heart, Harbinger red visor, Ignis flame sword, and lava cracks **genuinely glow in the dark**!
- Clear, adorable **Sitting Posture** (`entity.isOrderedToSit()`): grounded pets sit down with legs tucked forward & lowered body (just like Chibi Ashlord & Chibi Frostmaw in the concept art!), floating pets settle gently lower with calm bobbing.
- Smooth walking bounce, wing flapping, tail/tentacle wagging, melee attack swing, and `V` ultimate cast animation!

---

## 5. Codex UI, Advancements, Localization & Test Commands

- **`PocketBossCodexScreen`** (opened via keybind `O` or `pocketbosses:boss_codex` item):
  - Displays ONLY dynamically activated Bosses for installed mods (`X / N`), filterable by source Mod tab!
  - Left card grid with live rotating 3D Chibi model preview (locked Bosses rendered as dark silhouette with source mod & unlock hint).
  - Right detail panel: Boss name, kill count, Passive ability, `V` Ultimate ability, future Progression/Level/Gear preview strip, "Set Primary Pet" button, and "Cosmetics Only" toggle.
- **Advancements**: Dedicated `pocketbosses` advancement root + per-boss / milestone triggers.
- **Full `en_us.json` & `zh_cn.json`** covering all 32 Bosses, eggs, knocked-out companions, revival prompts, codex UI, HUD, chat messages, tooltips, and keybinds.
- **OP Commands (`/pocketbosses ...`)**:
  - `/pocketbosses active` — prints all dynamically activated Bosses & count
  - `/pocketbosses egg <bossId>` — gives the specified Boss Pet Egg
  - `/pocketbosses core <bossId>` — gives a Knocked-Out Boss owned by the caller for ground placement
  - `/pocketbosses unlock_all` — unlocks all currently active Bosses in Codex
  - `/pocketbosses reset_cd` — resets `V` ultimate cooldown
- **JUnit Tests**: Verify per-mod activation filtering, `PetProgressionData` / `PetEquipmentInventory` / `PetSnapshotComponent` round-trip serialization, `PetStatCalculator`, animation timing, ground contact for all 32 rigs, and all 32 Boss definitions & skills.
- **GameTests** cover Q drops, fire and void loss, blocked placement, pickup permissions, full inventory, inactive skills and exact snapshot recovery after a mid-revival entity save and reload.
