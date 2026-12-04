# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Project Overview

Biomes is a BentoBox addon for Paper servers that lets players change biomes on their islands. It supports multiple game modes (BSkyBlock, AcidIsland, AOneBlock, CaveBlock, SkyGrid, Boxed) and integrates with optional addons: Bank, Level and Greenhouses.

- **Main class:** `world.bentobox.biomes.BiomesAddon` (Pladdon: `BiomesPladdon`)
- **Java version:** 25
- **Current version:** 2.4.2-SNAPSHOT (set `build.version` in `pom.xml`; the POM adds `-SNAPSHOT` itself)

## Build Commands

```bash
mvn clean package          # Build the plugin JAR (output: target/)
mvn clean compile          # Compile only
mvn verify                 # Compile + run tests + JaCoCo report
mvn test                   # Run tests
mvn test -Dtest=ClassName  # Run a single test class
```

The shaded JAR (PanelUtils included) is produced during `package`. `mvn verify` writes the coverage report to `target/site/jacoco/`. The surefire `<argLine>` must start with `@{argLine}` so the JaCoCo agent is kept; without it no coverage is recorded and Sonar shows 0%.

## Architecture

### Core Structure

```
BiomesAddon (extends BentoBox Addon)
├── BiomesAddonManager      — biome data, unlock and purchase logic, island data
├── BiomesImportManager     — import/export biome definitions from YAML templates
├── WebManager              — request handler registration for inter-addon API
├── Settings                — configuration (config.yml)
├── Commands                — BiomesCommand (player), AdminCommand (admin)
├── Listeners               — ChangeOwnerListener, JoinLeaveListener, IslandLevelListener
└── Tasks                   — UpdateQueue, BiomeUpdateTask, BiomeUpdateHelper
```

### Key Data Models (`database.objects`)

- **`BiomesObject`** — A biome definition: name, cost, unlock conditions, requirements, permissions
- **`BiomesIslandDataObject`** — Per-island state: which biomes are unlocked and purchased, usage counters
- **`BiomesBundleObject`** — Named group of biomes; `dummyBundle` is a shared static "no bundle" placeholder, so never mutate it for one panel

### Biome Update Modes

- `ISLAND` — Changes biome across the entire island
- `CHUNK` — Changes biome by chunk(s) around the player
- `RANGE` — Changes biome within a block radius

`BiomeUpdateHelper` checks requirements (`canChangeBiome()`), takes the cost and queues a `BiomeUpdateTask` on the `UpdateQueue`. Some callers (ownership change, API requests with checks off) call `updateIslandBiome()` without `canChangeBiome()`, so it must still find the island and area itself. The `use-chunk-refresh` setting refreshes chunks client-side for immediate visual updates.

### Money and threading

Costs are paid through the Bank addon (island bank) or Vault. Bank's `withdraw` returns a `CompletableFuture` that completes on BentoBox's database thread, so:

- Check items before taking money, and take items only after the money result is known.
- Run everything after a Bank result (inventory changes, events, messages, saves) on the main thread: run directly if `Bukkit.isPrimaryThread()`, otherwise `Bukkit.getScheduler().runTask(...)`.
- If the items are gone when the money arrives, give the money back.
- Handle exceptional completion; an exception inside a future is otherwise silently lost.

### GUI Panels (`panels/`)

- User panels (`user/`): `BiomesPanel`, `BuyPanel`, `AdvancedPanel`
- Admin panels (`admin/`): `AdminPanel`, `BiomeManagePanel`, `BiomeEditPanel`, `BundleManagePanel`, `BundleEditPanel`, `IslandManagePanel`, `IslandEditPanel`, `LibraryPanel`, `SettingsPanel`
- Selectors (`util/`): `BiomeSelector`, `BundleSelector`, `EnvironmentSelector`, `ItemSelector`, `PagedSelector`
- Base classes: `CommonPanel`, `CommonPagedPanel`

The user panels are BentoBox templated panels with layouts in `src/main/resources/panels/*.yml`. In those files the button key is `actions:` (BentoBox's `TemplateReader` ignores `action:`).

Text input goes through `ConversationUtils`, which uses BentoBox's Prompts API (dialogs, or chat when dialogs are off). Pass the current value so edit dialogs open pre-filled.

### Events (`events/`)

`BiomePreChangeEvent` (cancellable; cancelling stops the change before anything is paid), `BiomeChangedEvent`, `BiomePurchasedEvent`, `BiomeUnlockedEvent`.

### Request Handlers (`handlers/`)

Inter-addon API through BentoBox's request system: `BiomeDataRequestHandler`, `BiomeListRequestHandler`, `ChangeBiomeRequestHandler` (returns a boolean `status` and a text `reason`).

## Key Dependencies

| Dependency | Version | Role |
|-----------|---------|------|
| BentoBox | 3.25.0+ | Core framework (required) |
| Paper | 26.3 | Minecraft server API (required) |
| Bank | 1.4.0+ | Island bank economy (optional) |
| Level | 2.5.0+ | Island level unlock conditions (optional) |
| Greenhouses | 1.9.2+ | Biome effects (optional) |
| Vault | 1.7+ | Economy (optional) |
| PanelUtils | 1.2.0 | GUI utilities (shaded) |

## Configuration Files

- `config.yml` — Main settings (update mode, cooldowns, `reset-biomes`, feature flags)
- `biomesTemplate.yml` plus `biomesTemplate_<locale>.yml` — default biome definitions; the translated templates must keep the same IDs, bundles and values as the English one (`BiomesImportManagerTest` checks this)
- `panels/*.yml` — GUI panel layouts
- `locales/` — Translations (23 languages)

The addon is installed by placing the JAR in `plugins/BentoBox/addons/`. BentoBox and Biomes never overwrite existing locale or panel files on a server: changed text in `locales/` needs `plugins/BentoBox/locales/Biomes/` regenerated, and changed panel layouts need `plugins/BentoBox/addons/Biomes/panels/` regenerated. Say so in the release notes.

## Text Formatting

All user-facing text uses MiniMessage (`<red>`, `<bold>`, ...). Legacy `&` codes have been migrated. `User.translate` fills `[gamemode]` with the addon name when no value is passed, so pass `Constants.PARAMETER_GAMEMODE` explicitly where the game mode is meant.

## Testing

JUnit 5 (with `junit-jupiter-params`) + Mockito 5 + MockBukkit (`mockbukkit-v26.3`). Most tests extend `CommonTestSetup`; panel tests use `PanelTestSupport` and load the real panel templates. About 930 tests, roughly 80% line coverage.

- MockBukkit's `ItemFactory` throws `UnimplementedOperationException`, which JUnit reports as skipped rather than failed. Stub `Bukkit.getItemFactory()` to throw `IllegalArgumentException` so BentoBox's `ItemParser` falls back to its own parser, and check reports for skipped tests.
- `CommonTestSetup` statically mocks `Bukkit`; stub `Bukkit.isPrimaryThread()` to `true` in tests of code that hops to the main thread.
- A bug-fix test should fail without the fix.

## CI/CD and Releases

GitHub Actions (`.github/workflows/build.yml`) runs on pushes to `develop`/`master` and on PRs: `mvn -B verify` plus SonarQube Cloud analysis. The quality gate needs coverage and an A reliability rating on new code.

Jenkins at https://ci.codemc.io/job/BentoBoxWorld/job/Biomes builds pushes and deploys to `repo.codemc.io`. Version suffixes: `-SNAPSHOT-LOCAL` (local), `-SNAPSHOT-b{N}` (CI), none on `master` (release).

Release flow: release PR `develop` → `master` titled "Release x.y.z", draft GitHub release, merge, attach the Jenkins jar built from the merged `master`, publish. Publishing posts to Discord and pushes the jar to Modrinth, CurseForge and Hangar. Stacked PRs are merged into their base branch, not `develop`, so check that their changes reached `develop` before a release PR.
