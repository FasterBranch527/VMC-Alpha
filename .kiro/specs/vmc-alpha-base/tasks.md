# Implementation Plan: VMC Alpha Base

Convert the feature design into a series of prompts for a code-generation LLM that will implement each step with incremental progress. Make sure that each prompt builds on the previous prompts, and ends with wiring things together. There should be no hanging or orphaned code that isn't integrated into a previous step. Focus ONLY on tasks that involve writing, modifying, or testing code.

## Overview

Build the static foundation of the VMC Alpha Fabric mod for Minecraft 1.20.1 / Java 17 in a strict bottom-up order: Gradle/Loom scaffold first, then the mod entrypoints and SLF4J logger, then the static catalogues (items, entities, item groups), then the `PeripheralEntity` superclass and its concrete subclasses, then the `PlacementRaycaster`, then the `PlaceableItem` that wires placement together, then bundled assets (lang, model JSONs, texture stubs), then property-based tests for every correctness property in `design.md` (jqwik, `tries = 100`, per-property tag comment), then example/smoke/integration tests, then licensing and credits.

Property tests use jqwik annotated with `tries = 100` and each property test carries the comment `// Feature: vmc-alpha-base, Property N: <statement>` directly above the `@Property` annotation, mirroring the design's tag format.

## Tasks

- [x] 1. Set up Gradle/Loom build scaffold
  - [x] 1.1 Create Fabric Loom Gradle build files
    - Create root `build.gradle` applying `fabric-loom` 1.4+ with `sourceCompatibility = targetCompatibility = JavaVersion.VERSION_17`
    - Declare dependencies: `minecraft "com.mojang:minecraft:1.20.1"`, yarn mappings, `fabric-loader`, `fabric-api`
    - Declare test dependencies: `junit-jupiter`, `net.jqwik:jqwik` (testImplementation), Mockito (testImplementation)
    - Configure `useJUnitPlatform()` in the `test` task
    - Create `settings.gradle`, `gradle.properties` (declaring `mod_version`, `minecraft_version=1.20.1`, `loader_version`, `fabric_version`, `yarn_mappings`)
    - Create `gradle/wrapper/gradle-wrapper.properties` for a reproducible Gradle wrapper
    - _Requirements: 10.1, 10.2, 10.3, 10.4, 10.5_

  - [x] 1.2 Create fabric.mod.json metadata
    - Place at `src/main/resources/fabric.mod.json`
    - Declare `id: "vmcalpha"`, `name`, `version` (from gradle.properties), `description`
    - Declare `license: "GPL-3.0-only"`
    - Declare `depends`: `minecraft: "1.20.1"`, `java: ">=17"`, `fabricloader: ">=0.14.0"`, `fabric-api: "*"`
    - Declare entrypoints: `main: ["com.vmcalpha.VmcAlpha"]`, `client: ["com.vmcalpha.VmcAlphaClient"]`
    - _Requirements: 1.1, 1.2, 1.3, 1.4, 9.2_

- [ ] 2. Implement mod entrypoints and logger
  - [ ] 2.1 Implement VmcAlpha ModInitializer with SLF4J logger and try/catch
    - Create `src/main/java/com/vmcalpha/VmcAlpha.java` as `final class implements ModInitializer`
    - Define `public static final String MOD_ID = "vmcalpha"` and `public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID)`
    - In `onInitialize`, call `ModItems.register()`, `ModEntities.register()`, `ModItemGroups.register()`, `ModItemGroups.populate()` in that order
    - Wrap the body in an outer try/catch capturing `Throwable original`; in the catch, attempt `LOGGER.error("VMC Alpha failed to initialize", original)` inside an inner try/catch that suppresses any secondary throwable; rethrow the original
    - _Requirements: 1.5, 1.6, 1.7, 1.8, 1.9_

  - [x] 2.2 Implement VmcAlphaClient ClientModInitializer stub
    - Create `src/main/java/com/vmcalpha/VmcAlphaClient.java` with an empty `onInitializeClient` body
    - Leave a TODO comment indicating that entity-renderer registrations are added in task 7.4
    - _Requirements: 1.1_

  - [ ] 2.3 Write example tests for ModInit failure handling
    - Create `src/test/java/com/vmcalpha/boot/ModInitFailureTest.java`
    - Use Mockito to substitute a `ModItems.register()` that throws a deterministic `RuntimeException`; assert that `VmcAlpha.onInitialize` rethrows the exact same exception instance
    - Substitute the SLF4J logger with one whose `error` throws; assert the original exception is still rethrown and the secondary is suppressed
    - _Requirements: 1.8, 1.9_

- [ ] 3. Implement item catalogue (ModItems)
  - [x] 3.1 Define static catalogue tables and helper accessors
    - Create `src/main/java/com/vmcalpha/registry/ModItems.java` as a `final` class
    - Declare `public static final Item` fields for every item path in the design's Item Catalogue (8 peripherals, 12 components, 5 cosmetics)
    - Peripheral fields are temporarily constructed as `new Item(new FabricItemSettings().maxCount(1))` placeholders; task 9.2 re-types them to `PlaceableItem` once `PlaceableItem` and `ModEntities` exist
    - Component items use `new Item(new FabricItemSettings().maxCount(64))`
    - Cosmetic items use `new Item(new FabricItemSettings().maxCount(1))`
    - Expose `public static List<Item> peripherals()`, `components()`, `cosmetics()` returning unmodifiable lists in catalogue order
    - Implement `register()` that calls `Registry.register(Registries.ITEM, new Identifier("vmcalpha", path), item)` for every entry
    - _Requirements: 1.5, 3.1, 3.2, 3.3, 3.4_

  - [ ] 3.2 Write property test for item catalogue registration
    - Create `src/test/java/com/vmcalpha/catalogue/ItemCatalogueRegistrationTest.java`
    - // Feature: vmc-alpha-base, Property 1: Item-catalogue registration
    - **Property 1: Item-catalogue registration**
    - **Validates: Requirements 1.5, 3.1, 3.2, 3.3, 3.4**
    - jqwik `@Property(tries = 100)` parameterised over the static catalogue entries
    - For any catalogue entry, after `ModItems.register()` runs, assert `Registries.ITEM` contains an item under `Identifier("vmcalpha", entry.path)` whose `getMaxCount()` equals `entry.maxCount`
    - _Requirements: 1.5, 3.1, 3.2, 3.3, 3.4_

  - [ ] 3.3 Write property test for component/cosmetic plainness
    - Create `src/test/java/com/vmcalpha/item/ComponentCosmeticPlainnessTest.java`
    - // Feature: vmc-alpha-base, Property 5: Component and cosmetic items have no custom behaviour
    - **Property 5: Component and cosmetic items have no custom behaviour**
    - **Validates: Requirements 4.1, 4.2, 4.3**
    - jqwik `@Property(tries = 100)` parameterised over `ModItems.components()` ∪ `ModItems.cosmetics()`
    - Assert `item.getClass() == net.minecraft.item.Item.class`
    - _Requirements: 4.1, 4.2, 4.3_

- [ ] 4. Implement entity catalogue (ModEntities)
  - [ ] 4.1 Implement ModEntities with all seven peripheral entity types
    - Create `src/main/java/com/vmcalpha/registry/ModEntities.java` as a `final` class
    - Declare `public static final EntityType<? extends PeripheralEntity>` fields for `KEYBOARD`, `MOUSE`, `MOUSE_PAD`, `CRT_SCREEN`, `FLATSCREEN`, `WALLTV`, `PC`
    - Build each via `FabricEntityTypeBuilder.create(SpawnGroup.MISC, Subclass::new).dimensions(EntityDimensions.fixed(width, height)).trackRangeBlocks(60).trackedUpdateRate(2).build()`
    - Use the dimensions from the design's Entity Catalogue table verbatim
    - Implement `register()` calling `Registry.register(Registries.ENTITY_TYPE, new Identifier("vmcalpha", path), TYPE)` for each
    - Depends on the concrete entity subclasses created in task 7
    - _Requirements: 1.6, 5.1, 5.2, 5.3, 5.4, 5.5, 5.6, 5.7_

  - [ ] 4.2 Write property test for entity catalogue registration
    - Create `src/test/java/com/vmcalpha/catalogue/EntityCatalogueRegistrationTest.java`
    - // Feature: vmc-alpha-base, Property 2: Entity-catalogue registration
    - **Property 2: Entity-catalogue registration**
    - **Validates: Requirements 1.6, 5.1, 5.2, 5.3, 5.4, 5.5, 5.6, 5.7**
    - jqwik `@Property(tries = 100)` parameterised over the static entity catalogue
    - For any entry, assert `Registries.ENTITY_TYPE` contains an `EntityType` under `Identifier("vmcalpha", entry.path)` whose dimensions equal `entry.expectedDimensions`, whose track range equals `60`, and whose update rate equals `2`
    - _Requirements: 1.6, 5.1, 5.2, 5.3, 5.4, 5.5, 5.6, 5.7_

- [ ] 5. Implement item-group catalogue (ModItemGroups)
  - [ ] 5.1 Implement ModItemGroups with three creative tabs and populate()
    - Create `src/main/java/com/vmcalpha/registry/ModItemGroups.java` as a `final` class
    - Declare `public static final RegistryKey<ItemGroup>` fields `PARTS`, `PERIPHERALS`, `OTHERS` under identifiers `vmcalpha:parts`, `vmcalpha:peripherals`, `vmcalpha:others`
    - In `register()`, register each group via `Registry.register(Registries.ITEM_GROUP, key.getValue(), FabricItemGroup.builder().displayName(Text.translatable("itemGroup.vmcalpha.<name>")).icon(() -> new ItemStack(<icon>)).build())` with icons `MOTHERBOARD`, `FLATSCREEN`, `PACKAGE`
    - In `populate()`, register `ItemGroupEvents.modifyEntriesEvent(PARTS)` to add `ModItems.components()`, `PERIPHERALS` to add `ModItems.peripherals()`, and `OTHERS` to add `ModItems.cosmetics()`
    - _Requirements: 1.7, 2.1, 2.2, 2.3, 2.4, 2.5, 2.6_

  - [ ] 5.2 Write property test for item-group catalogue and membership
    - Create `src/test/java/com/vmcalpha/catalogue/ItemGroupCatalogueTest.java`
    - // Feature: vmc-alpha-base, Property 3: Item-group catalogue and membership
    - **Property 3: Item-group catalogue and membership**
    - **Validates: Requirements 1.7, 2.1, 2.2, 2.3, 2.4, 2.5, 2.6**
    - jqwik `@Property(tries = 100)` parameterised over the static group catalogue
    - For any group, assert it is registered with the expected display-name key and icon item, and that its display stacks contain exactly the items assigned to that group
    - _Requirements: 1.7, 2.1, 2.2, 2.3, 2.4, 2.5, 2.6_

- [ ] 6. Implement PeripheralEntity superclass
  - [x] 6.1 Implement PeripheralEntity abstract class with DataTracker, NBT, and interact
    - Create `src/main/java/com/vmcalpha/entity/PeripheralEntity.java` extending `net.minecraft.entity.Entity`
    - Define four `TrackedData` slots: `LOOK_AT_X`, `LOOK_AT_Y`, `LOOK_AT_Z` (FLOAT) and `OWNER` (STRING) using `DataTracker.registerData(PeripheralEntity.class, ...)`
    - Override `initDataTracker` to start tracking with defaults `0f, 0f, 0f, ""`
    - Implement `getLookAt`/`setLookAt(Vec3d)` and `getOwner`/`setOwner(UUID)`; `getOwner()` returns `null` when the stored string is empty rather than throwing
    - Override `isCollidable() → true`, `canHit() → true`, `damage(DamageSource, float) → false`
    - Implement `writeCustomDataToNbt(NbtCompound)` writing keys `LookAtX`, `LookAtY`, `LookAtZ`, `Owner`
    - Implement `readCustomDataFromNbt(NbtCompound)` reading the four keys back into the DataTracker slots
    - Declare `public abstract Item asItem()`
    - Implement `interact(PlayerEntity, Hand)`: if `!player.isSneaking()` return `ActionResult.PASS`; on the server side, wrap `new ItemStack(asItem(), 1)` in a try/catch (log NPE via `VmcAlpha.LOGGER`), spawn an `ItemEntity` at the entity's position, then call `discard()`; return `ActionResult.SUCCESS`
    - _Requirements: 6.1, 6.2, 6.3, 6.4, 6.5, 6.6, 6.7, 6.8, 8.1, 8.2, 8.3_

  - [ ] 6.2 Write property test for entity hit/collide/damage invariants
    - Create `src/test/java/com/vmcalpha/entity/PeripheralEntityInvariantsTest.java`
    - // Feature: vmc-alpha-base, Property 6: Peripheral entity hit/collide/damage invariants
    - **Property 6: Peripheral entity hit/collide/damage invariants**
    - **Validates: Requirements 6.1, 6.2, 6.3**
    - jqwik `@Property(tries = 100)` parameterised over `(LookAt: Vec3d, Owner: UUID, source: DamageSource, amount: float)`
    - Assert `isCollidable() == true`, `canHit() == true`, `damage(source, amount) == false`, `isRemoved() == false`
    - _Requirements: 6.1, 6.2, 6.3_

  - [ ] 6.3 Write property test for NBT round-trip
    - Create `src/test/java/com/vmcalpha/entity/PeripheralEntityNbtTest.java`
    - // Feature: vmc-alpha-base, Property 7: NBT round-trip preserves LookAt and Owner
    - **Property 7: NBT round-trip preserves LookAt and Owner**
    - **Validates: Requirements 6.4, 6.5, 6.6, 6.7, 6.8**
    - jqwik `@Property(tries = 100)` with a finite-float `Vec3d` generator (`vec3d()` excluding NaN/infinity) and a `UUID` generator
    - Set values on a fresh entity, write to a fresh `NbtCompound`, read into a second fresh entity, assert `getLookAt()` and `getOwner()` equal the originals (with `double → float → double` narrowing for components)
    - _Requirements: 6.4, 6.5, 6.6, 6.7, 6.8_

  - [ ] 6.4 Write property test for sneak-right-click pickup
    - Create `src/test/java/com/vmcalpha/entity/PeripheralEntityInteractTest.java` (Property 13 portion)
    - // Feature: vmc-alpha-base, Property 13: Sneak-right-click removes the entity and drops one matching item
    - **Property 13: Sneak-right-click removes the entity and drops one matching item**
    - **Validates: Requirements 8.1, 8.2**
    - jqwik `@Property(tries = 100)` with a `peripheralKind()` generator yielding `(EntityType, Item)` triples
    - For any kind `T` with drop item `I`, server-side `interact(player, hand)` with `isSneaking == true` results in `entity.isRemoved() == true` and exactly one new `ItemEntity` carrying `ItemStack(I, 1)` at the original entity position
    - _Requirements: 8.1, 8.2_

  - [ ] 6.5 Write property test for non-sneak interact
    - Append to `src/test/java/com/vmcalpha/entity/PeripheralEntityInteractTest.java` (Property 14 portion)
    - // Feature: vmc-alpha-base, Property 14: Non-sneak interact is a no-op
    - **Property 14: Non-sneak interact is a no-op**
    - **Validates: Requirements 8.3**
    - jqwik `@Property(tries = 100)` parameterised over arbitrary entity state and any non-sneaking player
    - Assert `interact(player, hand) == ActionResult.PASS` and `entity.isRemoved() == false` afterwards
    - _Requirements: 8.3_

- [ ] 7. Implement concrete peripheral entity subclasses
  - [ ] 7.1 Implement KeyboardEntity, MouseEntity, MousePadEntity
    - Create `KeyboardEntity.java`, `MouseEntity.java`, `MousePadEntity.java` under `src/main/java/com/vmcalpha/entity/`
    - Each extends `PeripheralEntity` and provides the required `(EntityType<? extends PeripheralEntity>, World)` constructor
    - Override `asItem()` to return `ModItems.KEYBOARD`, `ModItems.MOUSE`, `ModItems.MOUSE_PAD` respectively
    - _Requirements: 5.1, 5.2, 5.3, 8.2_

  - [ ] 7.2 Implement CrtScreenEntity, FlatscreenEntity, WallTvEntity
    - Create `CrtScreenEntity.java`, `FlatscreenEntity.java`, `WallTvEntity.java` following the same pattern
    - `asItem()` returns `ModItems.CRT_SCREEN`, `ModItems.FLATSCREEN`, `ModItems.WALLTV` respectively
    - _Requirements: 5.4, 5.5, 5.6, 8.2_

  - [ ] 7.3 Implement PcEntity
    - Create `PcEntity.java` extending `PeripheralEntity`
    - `asItem()` returns `ModItems.PC_CASE` (the `pc_case_sidepanel` item also spawns this entity per the design's Peripheral-Item ↔ Entity-Type mapping)
    - _Requirements: 5.7, 8.2_

  - [ ] 7.4 Wire entity renderers in VmcAlphaClient
    - In `VmcAlphaClient.onInitializeClient`, register a no-op `EmptyEntityRenderer`-style renderer for each of the seven `ModEntities` types via `EntityRendererRegistry.register(...)` so the client does not crash when a peripheral entity is sent over the wire
    - _Requirements: 1.6_

- [ ] 8. Implement PlacementRaycaster
  - [x] 8.1 Implement PlacementRaycaster pure helper
    - Create `src/main/java/com/vmcalpha/util/PlacementRaycaster.java`
    - Provide `public static HitResult raycast(LivingEntity source, double distance)` that reads `getCameraPosVec(1.0f)` and `getRotationVec(1.0f)`, builds a `RaycastContext` with `ShapeType.OUTLINE` and `FluidHandling.NONE`, and calls `source.getWorld().raycast(ctx)`
    - Provide a testable overload `public static HitResult raycast(Vec3d eye, Vec3d look, double distance, World world, Entity exclude)` documenting the non-zero look-vector precondition
    - _Requirements: 7.1_

  - [ ] 8.2 Write property test for raycast geometry
    - Create `src/test/java/com/vmcalpha/item/PlaceableItemRaycastTest.java` (Property 8 portion)
    - // Feature: vmc-alpha-base, Property 8: Placement raycast geometry
    - **Property 8: Placement raycast geometry**
    - **Validates: Requirements 7.1**
    - jqwik `@Property(tries = 100)` with `vec3d()` for eye position and a non-zero `lookVec()` generator
    - Capture the `RaycastContext` constructed by `PlacementRaycaster` and assert `start == eye`, `end == eye.add(look.normalize().multiply(5.0))`, `getShapeType() == OUTLINE`, `getFluidHandling() == NONE`
    - _Requirements: 7.1_

- [ ] 9. Implement PlaceableItem and finalize peripheral wiring
  - [ ] 9.1 Implement PlaceableItem with placement logic
    - Create `src/main/java/com/vmcalpha/item/PlaceableItem.java` extending `net.minecraft.item.Item`
    - Hold a `private final EntityType<? extends PeripheralEntity> entityType` set in the constructor
    - In `use(World, PlayerEntity, Hand)`:
      - If `hand != Hand.MAIN_HAND` return `TypedActionResult.pass(player.getStackInHand(hand))`
      - If `world.isClient` return `TypedActionResult.success(player.getStackInHand(hand))`
      - Server side: call `PlacementRaycaster.raycast(player, 5.0)`; if `MISS` return `TypedActionResult.pass(stack)`; otherwise create the entity via `entityType.create(world)`, return `pass` if create returns `null` (spawn-failure path); set position to hit pos, set `LookAt` to hit pos, set `Owner` to `player.getUuid()`, call `world.spawnEntity(entity)`, decrement the held stack by 1 unless `player.getAbilities().creativeMode`, and return `TypedActionResult.consume(stack)`
    - _Requirements: 7.1, 7.2, 7.3, 7.4, 7.5, 7.6, 7.7, 7.8_

  - [ ] 9.2 Re-wire ModItems peripherals to PlaceableItem
    - Edit `ModItems.java` and replace each peripheral placeholder with `new PlaceableItem(new FabricItemSettings().maxCount(1), ModEntities.<TYPE>)`
    - Mapping: `FLATSCREEN → ModEntities.FLATSCREEN`, `CRT_SCREEN → ModEntities.CRT_SCREEN`, `WALLTV → ModEntities.WALLTV`, `KEYBOARD → ModEntities.KEYBOARD`, `MOUSE → ModEntities.MOUSE`, `MOUSE_PAD → ModEntities.MOUSE_PAD`, `PC_CASE → ModEntities.PC`, `PC_CASE_SIDEPANEL → ModEntities.PC`
    - _Requirements: 3.1, 7.3_

  - [ ] 9.3 Write property test for missed-raycast no-op
    - Append to `src/test/java/com/vmcalpha/item/PlaceableItemRaycastTest.java` (Property 9 portion)
    - // Feature: vmc-alpha-base, Property 9: Missed raycast does not spawn or consume
    - **Property 9: Missed raycast does not spawn or consume**
    - **Validates: Requirements 7.2**
    - jqwik `@Property(tries = 100)` with the `peripheralKind()` and player-state generators; `FakeRaycastResult` configured to return `HitResult.Type.MISS`
    - Assert no entity is added to the `FakeWorld` and the held `ItemStack` count is unchanged after `use`
    - _Requirements: 7.2_

  - [ ] 9.4 Write property test for successful placement
    - Create `src/test/java/com/vmcalpha/item/PlaceableItemSpawnTest.java` (Property 10 portion)
    - // Feature: vmc-alpha-base, Property 10: Successful placement spawns the matching entity with the correct state
    - **Property 10: Successful placement spawns the matching entity with the correct state**
    - **Validates: Requirements 7.3, 7.4**
    - jqwik `@Property(tries = 100)` with `peripheralKind()`, hit-position `vec3d()`, hit type ∈ {`BLOCK`, `ENTITY`}, and a `FakePlayer`
    - Assert exactly one new entity of type `T` is spawned at `P` with `getLookAt() == P` and `getOwner() == player.getUuid()`
    - _Requirements: 7.3, 7.4_

  - [ ] 9.5 Write property test for stack-decrement creative flag
    - Append to `src/test/java/com/vmcalpha/item/PlaceableItemSpawnTest.java` (Property 11 portion)
    - // Feature: vmc-alpha-base, Property 11: Stack-decrement honours creative flag
    - **Property 11: Stack-decrement honours creative flag**
    - **Validates: Requirements 7.5, 7.6**
    - jqwik `@Property(tries = 100)` with `nonNegativeStackCount()` ∈ [1, 64] and a `creative` boolean
    - After a successful server-side placement, assert held count `== n` if creative, `== n − 1` otherwise
    - _Requirements: 7.5, 7.6_

  - [ ] 9.6 Write property test for hand and side gating
    - Append to `src/test/java/com/vmcalpha/item/PlaceableItemSpawnTest.java` (Property 12 portion)
    - // Feature: vmc-alpha-base, Property 12: Hand and side gating return the right ActionResult
    - **Property 12: Hand and side gating return the right ActionResult**
    - **Validates: Requirements 7.7, 7.8**
    - jqwik `@Property(tries = 100)` parameterised over hand ∈ {`MAIN_HAND`, `OFF_HAND`} and `world.isClient` ∈ {true, false}
    - `OFF_HAND` → `TypedActionResult.pass(stack)` and zero entities spawned
    - `MAIN_HAND` + client world → `TypedActionResult.success(stack)` and zero entities spawned
    - _Requirements: 7.7, 7.8_

- [ ] 10. Checkpoint - Ensure all tests pass
  - Ensure all tests pass, ask the user if questions arise.

- [ ] 11. Bundle assets (lang, model JSONs, texture stubs)
  - [ ] 11.1 Create en_us.json language file
    - Place at `src/main/resources/assets/vmcalpha/lang/en_us.json`
    - Add an `item.vmcalpha.<path>` key for every item in `ModItems`'s catalogue (25 entries)
    - Add `itemGroup.vmcalpha.parts`, `itemGroup.vmcalpha.peripherals`, `itemGroup.vmcalpha.others` keys
    - _Requirements: 2.7, 3.5_

  - [ ] 11.2 Create item model JSONs
    - Place one JSON at `src/main/resources/assets/vmcalpha/models/item/<path>.json` for every item path
    - Each file uses parent `item/generated` and references texture layer `vmcalpha:item/<path>`
    - _Requirements: 3.6_

  - [ ] 11.3 Create texture PNG stubs
    - Place a 16x16 placeholder PNG at `src/main/resources/assets/vmcalpha/textures/item/<path>.png` for every item path
    - _Requirements: 3.7_

  - [ ] 11.4 Write property test for translation and asset coverage
    - Create `src/test/java/com/vmcalpha/catalogue/AssetCoverageTest.java`
    - // Feature: vmc-alpha-base, Property 4: Translation and asset coverage
    - **Property 4: Translation and asset coverage**
    - **Validates: Requirements 2.7, 3.5, 3.6, 3.7**
    - jqwik `@Property(tries = 100)` parameterised over all item paths
    - For any item path: `en_us.json` (loaded as JSON from the classpath) contains key `item.vmcalpha.<path>`, classpath resource `assets/vmcalpha/models/item/<path>.json` exists, classpath resource `assets/vmcalpha/textures/item/<path>.png` exists
    - For any group identifier: `en_us.json` contains the corresponding `itemGroup.vmcalpha.<name>` key
    - _Requirements: 2.7, 3.5, 3.6, 3.7_

- [ ] 12. End-to-end conservation property
  - [ ] 12.1 Write property test for place-then-pickup conservation
    - Create `src/test/java/com/vmcalpha/item/PickupRoundTripTest.java`
    - // Feature: vmc-alpha-base, Property 15: Place-then-pickup conservation in survival
    - **Property 15: Place-then-pickup conservation in survival**
    - **Validates: Requirements 7.5, 8.1, 8.2**
    - jqwik `@Property(tries = 100)` with `peripheralKind()`, `nonNegativeStackCount()`, and a non-MISS hit result
    - Sequence: place via `PlaceableItem.use` (server, non-creative), then `interact(player, hand)` with `isSneaking == true`
    - Assert held-stack count plus dropped `ItemEntity` count of item `I` in the `FakeWorld` equals the initial `n`, and the `FakeWorld`'s count of `PeripheralEntity` instances of type `T` is unchanged from before placement
    - _Requirements: 7.5, 8.1, 8.2_

- [ ] 13. Add example, smoke, and integration tests
  - [ ] 13.1 Write smoke test for fabric.mod.json metadata
    - Create `src/test/java/com/vmcalpha/boot/FabricModJsonSmokeTest.java`
    - Parse `fabric.mod.json` from the classpath and assert: `id == "vmcalpha"`, `depends.minecraft == "1.20.1"`, `depends.java >= 17`, `depends.fabric-api` is present, `license == "GPL-3.0-only"`, entrypoints contain `com.vmcalpha.VmcAlpha` and `com.vmcalpha.VmcAlphaClient`
    - _Requirements: 1.1, 1.2, 1.3, 1.4, 9.2_

  - [x] 13.2 Write build-config smoke test
    - Create `src/test/java/com/vmcalpha/boot/BuildSmokeTest.java`
    - Read `build.gradle` and `gradle.properties` as text and assert that `fabric-loom` version is `1.4` or later and that source/target compatibility is `JavaVersion.VERSION_17`
    - _Requirements: 10.1_

  - [ ] 13.3 Write item-group fixed-tuple smoke tests
    - Create `src/test/java/com/vmcalpha/catalogue/ItemGroupSmokeTest.java`
    - Assert each of the three groups has the exact expected `(identifier, displayKey, iconItem)` tuple from the design's Item Group Catalogue
    - _Requirements: 2.1, 2.2, 2.3_

- [ ] 14. Add licensing and credits
  - [x] 14.1 Add LICENSE file at the project root
    - Create `LICENSE` at the project root containing the full GNU General Public License version 3 text
    - _Requirements: 9.1_

  - [x] 14.2 Add CREDITS.md attributing predecessor projects
    - Create `CREDITS.md` at the project root attributing VirtualMC and new-vm-computers as the upstream sources of any reused textures, models, or language strings
    - List each reused asset path next to its upstream origin
    - _Requirements: 9.3_

  - [ ] 14.3 Verify no GPL-incompatible asset is bundled
    - Inspect every file under `src/main/resources/assets/` and confirm its origin is GPL-3.0-compatible (own work, predecessor projects, or assets explicitly licensed compatibly)
    - Update `CREDITS.md` with the per-file origin/license map
    - _Requirements: 9.4_

- [ ] 15. Final checkpoint - Ensure all tests pass
  - Ensure all tests pass, ask the user if questions arise.

## Notes

- Tasks marked with `*` are optional (test-only or verification-only) and can be skipped for a faster MVP. Core implementation tasks are never marked optional.
- Every property test uses jqwik with `@Property(tries = 100)` and carries the per-property tag comment `// Feature: vmc-alpha-base, Property N: <statement>` directly above the annotation, matching the design's Testing Strategy.
- The seven peripheral entity classes are intentionally thin — Minecraft requires a distinct class per `EntityType` for client renderer registration, so each subclass exists only to provide its `asItem()` value.
- Items reference `EntityType`s and entities reference `Item`s; this cycle is broken by initialising `ModItems` peripherals with placeholder plain `Item`s in task 3.1 and re-typing them to `PlaceableItem` in task 9.2 once `ModEntities` and `PlaceableItem` exist.
- Property tests use the `FakeWorld`, `FakePlayer`, `FakeRaycastResult`, and `PeripheralEntityHarness` described in `design.md` so they can run without a live `MinecraftServer`.
- The `gradle runClient` and `gradle runServer` paths (Requirements 10.3, 10.4) are inherited from Fabric Loom and are exercised in CI rather than via local automated tests.

## Task Dependency Graph

```json
{
  "waves": [
    { "id": 0, "tasks": ["1.1", "1.2", "2.2", "3.1", "6.1", "8.1", "14.1", "14.2"] },
    { "id": 1, "tasks": ["3.2", "3.3", "5.1", "7.1", "7.2", "7.3", "8.2", "9.1", "11.1", "11.2", "11.3", "13.1", "13.2"] },
    { "id": 2, "tasks": ["4.1", "5.2", "6.2", "6.3", "11.4", "13.3", "14.3"] },
    { "id": 3, "tasks": ["2.1", "4.2", "6.4", "7.4", "9.2", "9.3"] },
    { "id": 4, "tasks": ["2.3", "6.5", "9.4", "12.1"] },
    { "id": 5, "tasks": ["9.5"] },
    { "id": 6, "tasks": ["9.6"] }
  ]
}
```
