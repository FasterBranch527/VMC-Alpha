# Requirements Document

## Introduction

VMC Alpha is a fresh Minecraft Fabric mod that establishes the foundation for a future virtual-computer mod. This first iteration ports only the static foundation extracted from two predecessor projects (VirtualMC and new-vm-computers): the item registry and the placement system for computer peripherals (monitors, keyboard, mouse, mouse pad, PC case). All interactive virtual-machine behaviour (QEMU/VirtualBox integration, screen streaming, PC-building GUI, ordering tablet networking) is explicitly out of scope for this spec and will be added later on top of this base.

The deliverable is a buildable Fabric mod that, once installed, lets a player obtain peripheral items from a creative tab, right-click them in the world to place a corresponding entity at a raycast-determined position, and sneak-right-click that entity to recover the item.

## Glossary

- **VMC_Alpha**: The mod being built by this spec. Mod ID `vmcalpha`.
- **Mod_Loader**: Fabric Loader, the runtime that loads VMC_Alpha into Minecraft.
- **Item_Registry**: The component of VMC_Alpha that registers all `net.minecraft.item.Item` instances with the Minecraft registry on mod initialization.
- **Entity_Registry**: The component of VMC_Alpha that registers all `net.minecraft.entity.EntityType` instances with the Minecraft registry on mod initialization.
- **Item_Group**: A creative-inventory tab as defined by the Fabric Item Group API.
- **Peripheral_Item**: A registered item whose right-click action spawns a corresponding Peripheral_Entity in the world. Members: `flatscreen`, `crt_screen`, `walltv`, `keyboard`, `mouse`, `mouse_pad`, `pc_case`, `pc_case_sidepanel`.
- **Component_Item**: A registered item that has no placement behaviour and exists only as an inventory item in this scope. Members: motherboard, motherboard64, RAM modules (64M, 256M, 1G, 2G, 4G), CPU2, CPU4, CPU6, GPU, hard drive.
- **Cosmetic_Item**: A registered item with no placement and no gameplay effect, used by the base mod for visual completeness. Members: `pc_case_no_panel`, `pc_case_only_panel`, `pc_case_glass_panel`, `tablet`, `package`.
- **Placeable_Item**: Union of Peripheral_Items. The class that implements right-click placement.
- **Peripheral_Entity**: An entity registered by VMC_Alpha that represents a placed peripheral. Members: `keyboard`, `mouse`, `mouse_pad`, `crt_screen`, `flatscreen`, `walltv`, `pc`.
- **Owner_UUID**: The string form of the `java.util.UUID` of the player who placed a Peripheral_Entity, stored on that entity.
- **LookAt_Vector**: A `net.minecraft.util.math.Vec3d` stored on a Peripheral_Entity, recording the position the placing player was looking at when the entity was created. Used by future rendering code to orient the entity.
- **Raycast_Distance**: The maximum distance, in blocks, used by the placement raycast. Value: 5.0.

## Requirements

### Requirement 1: Mod Bootstrap

**User Story:** As a player, I want VMC Alpha to load cleanly into a Fabric Minecraft client and dedicated server, so that the mod's items and entities become available in-game.

#### Acceptance Criteria

1. THE VMC_Alpha SHALL declare mod ID `vmcalpha` in its `fabric.mod.json`.
2. THE VMC_Alpha SHALL target Minecraft 1.20.1.
3. THE VMC_Alpha SHALL require Java 17.
4. THE VMC_Alpha SHALL declare a dependency on Fabric API.
5. WHEN the Mod_Loader invokes the mod's `ModInitializer.onInitialize` entrypoint, THE VMC_Alpha SHALL register all items defined in Requirement 3 before the method returns.
6. WHEN the Mod_Loader invokes the mod's `ModInitializer.onInitialize` entrypoint, THE VMC_Alpha SHALL register all entity types defined in Requirement 5 before the method returns.
7. WHEN the Mod_Loader invokes the mod's `ModInitializer.onInitialize` entrypoint, THE VMC_Alpha SHALL register all item groups defined in Requirement 2 before the method returns.
8. IF mod initialization fails for any reason other than user-supplied configuration error, THEN THE VMC_Alpha SHALL attempt to log a descriptive error message via the SLF4J logger named `vmcalpha` and SHALL propagate the original exception.
9. IF the logging attempt in criterion 8 itself raises an exception, THEN THE VMC_Alpha SHALL suppress that secondary exception and SHALL still propagate the original initialization exception.

### Requirement 2: Item Group Registration

**User Story:** As a player in creative mode, I want VMC Alpha's items grouped into clearly labelled creative tabs, so that I can find peripherals, components, and other items separately.

#### Acceptance Criteria

1. THE VMC_Alpha SHALL register an Item_Group with identifier `vmcalpha:parts` whose display name uses translation key `itemGroup.vmcalpha.parts` and whose icon is the motherboard item.
2. THE VMC_Alpha SHALL register an Item_Group with identifier `vmcalpha:peripherals` whose display name uses translation key `itemGroup.vmcalpha.peripherals` and whose icon is the flatscreen item.
3. THE VMC_Alpha SHALL register an Item_Group with identifier `vmcalpha:others` whose display name uses translation key `itemGroup.vmcalpha.others` and whose icon is the package item.
4. THE VMC_Alpha SHALL place every Component_Item into the `vmcalpha:parts` Item_Group.
5. THE VMC_Alpha SHALL place every Peripheral_Item into the `vmcalpha:peripherals` Item_Group.
6. THE VMC_Alpha SHALL place every Cosmetic_Item into the `vmcalpha:others` Item_Group.
7. THE VMC_Alpha SHALL provide an English translation for every Item_Group display name in the `en_us.json` language file.

### Requirement 3: Item Registration

**User Story:** As a mod developer building on top of VMC Alpha, I want every peripheral, component, and cosmetic item registered with stable identifiers, so that future features (ordering, crafting, virtual-machine logic) can reference them.

#### Acceptance Criteria

1. THE VMC_Alpha SHALL register the following Peripheral_Items, each with `maxCount` 1: `flatscreen`, `crt_screen`, `walltv`, `keyboard`, `mouse`, `mouse_pad`, `pc_case`, `pc_case_sidepanel`.
2. THE VMC_Alpha SHALL register the following Component_Items, each with `maxCount` 64: `motherboard`, `motherboard64`, `ram_64m`, `ram_256m`, `ram_1g`, `ram_2g`, `ram_4g`, `cpu2`, `cpu4`, `cpu6`, `gpu`, `harddrive`.
3. THE VMC_Alpha SHALL register the following Cosmetic_Items, each with `maxCount` 1: `pc_case_no_panel`, `pc_case_only_panel`, `pc_case_glass_panel`, `tablet`, `package`.
4. THE VMC_Alpha SHALL register every item under namespace `vmcalpha` using the path values listed above.
5. THE VMC_Alpha SHALL provide an English translation key `item.vmcalpha.<path>` for every registered item in the `en_us.json` language file.
6. THE VMC_Alpha SHALL provide a model JSON file at `assets/vmcalpha/models/item/<path>.json` for every registered item.
7. THE VMC_Alpha SHALL provide a texture PNG at `assets/vmcalpha/textures/item/<path>.png` for every registered item.

### Requirement 4: Component and Cosmetic Item Behaviour

**User Story:** As a player, I want component and cosmetic items to behave as plain inventory items in this base release, so that the mod ships in a stable state before virtual-computer features are added.

#### Acceptance Criteria

1. WHEN a player right-clicks while holding a Component_Item, THE VMC_Alpha SHALL perform no action other than the vanilla default for plain items.
2. WHEN a player right-clicks while holding a Cosmetic_Item, THE VMC_Alpha SHALL perform no action other than the vanilla default for plain items.
3. THE VMC_Alpha SHALL not attach a custom tooltip, custom name, custom rarity, or custom `use` action to any Component_Item or Cosmetic_Item, so that the items are indistinguishable from vanilla items in interaction behaviour.

### Requirement 5: Entity Type Registration

**User Story:** As a player, I want each peripheral type to be backed by its own entity with a correctly sized hitbox, so that placed peripherals occupy the expected space and do not overlap with each other.

#### Acceptance Criteria

1. THE VMC_Alpha SHALL register an EntityType with identifier `vmcalpha:keyboard`, `SpawnGroup.MISC`, hitbox width 0.5, hitbox height 0.0625, `trackRangeBlocks` 60, and `trackedUpdateRate` 2.
2. THE VMC_Alpha SHALL register an EntityType with identifier `vmcalpha:mouse`, `SpawnGroup.MISC`, hitbox width 0.25, hitbox height 0.0625, `trackRangeBlocks` 60, and `trackedUpdateRate` 2.
3. THE VMC_Alpha SHALL register an EntityType with identifier `vmcalpha:mouse_pad`, `SpawnGroup.MISC`, hitbox width 1.0, hitbox height 0.0625, `trackRangeBlocks` 60, and `trackedUpdateRate` 2.
4. THE VMC_Alpha SHALL register an EntityType with identifier `vmcalpha:crt_screen`, `SpawnGroup.MISC`, hitbox width 0.8, hitbox height 0.8, `trackRangeBlocks` 60, and `trackedUpdateRate` 2.
5. THE VMC_Alpha SHALL register an EntityType with identifier `vmcalpha:flatscreen`, `SpawnGroup.MISC`, hitbox width 0.8, hitbox height 0.8, `trackRangeBlocks` 60, and `trackedUpdateRate` 2.
6. THE VMC_Alpha SHALL register an EntityType with identifier `vmcalpha:walltv`, `SpawnGroup.MISC`, hitbox width 1.0, hitbox height 1.2, `trackRangeBlocks` 60, and `trackedUpdateRate` 2.
7. THE VMC_Alpha SHALL register an EntityType with identifier `vmcalpha:pc`, `SpawnGroup.MISC`, hitbox width 0.375, hitbox height 0.6875, `trackRangeBlocks` 60, and `trackedUpdateRate` 2.

### Requirement 6: Peripheral Entity Common Behaviour

**User Story:** As a player, I want placed peripherals to remain in the world stably, be hittable by my crosshair, and persist across world reloads, so that the world I build stays intact.

#### Acceptance Criteria

1. THE VMC_Alpha SHALL implement every Peripheral_Entity such that `isCollidable()` returns `true`.
2. THE VMC_Alpha SHALL implement every Peripheral_Entity such that `canHit()` returns `true`.
3. THE VMC_Alpha SHALL implement every Peripheral_Entity such that the entity is immune to fall damage and other generic damage sources, except as required by Requirement 7.
4. THE VMC_Alpha SHALL store on every Peripheral_Entity a LookAt_Vector via the entity's `DataTracker` using three `TrackedData<Float>` slots named `lookAtX`, `lookAtY`, `lookAtZ`.
5. THE VMC_Alpha SHALL store on every Peripheral_Entity an Owner_UUID via the entity's `DataTracker` using one `TrackedData<String>` slot named `owner`.
6. WHEN a Peripheral_Entity's NBT is written, THE VMC_Alpha SHALL include keys `LookAtX` (float), `LookAtY` (float), `LookAtZ` (float), and `Owner` (string).
7. WHEN a Peripheral_Entity's NBT is read, THE VMC_Alpha SHALL populate the four `DataTracker` slots from the keys listed in criterion 6.
8. FOR every Peripheral_Entity, the round trip `entity → writeNbt → readNbt` SHALL produce an entity whose LookAt_Vector and Owner_UUID equal the original values.

### Requirement 7: Placement on Right-Click

**User Story:** As a player, I want to right-click a peripheral item in the air or against a block to place the matching entity in front of me, so that I can build a computer setup.

#### Acceptance Criteria

1. WHEN a player right-clicks while holding a Peripheral_Item in the main hand on the server side, THE VMC_Alpha SHALL perform a raycast from the player's eye position along the player's look vector for a distance equal to Raycast_Distance with fluid handling mode `NONE` and shape type `OUTLINE`.
2. WHEN the raycast in criterion 1 returns hit type `MISS`, THE VMC_Alpha SHALL not spawn an entity and SHALL not consume the item.
3. WHEN the raycast in criterion 1 returns hit type `BLOCK` or `ENTITY`, THE VMC_Alpha SHALL spawn the Peripheral_Entity corresponding to the held item at the raycast hit position.
4. WHEN spawning a Peripheral_Entity under criterion 3, THE VMC_Alpha SHALL set the entity's LookAt_Vector to the position the player was looking at and set the Owner_UUID to the placing player's UUID string.
5. WHEN a Peripheral_Entity is spawned under criterion 3 and the placing player is not in creative mode, THE VMC_Alpha SHALL decrement the held item stack by 1.
6. WHERE the placing player is in creative mode, THE VMC_Alpha SHALL leave the held item stack count unchanged after spawning a Peripheral_Entity.
7. WHEN a player right-clicks while holding a Peripheral_Item on the client side, THE VMC_Alpha SHALL return `ActionResult.SUCCESS` so that the swing animation plays.
8. IF a player right-clicks a Peripheral_Item while holding it in the off-hand, THEN THE VMC_Alpha SHALL not spawn an entity and SHALL return `ActionResult.PASS`.

### Requirement 8: Pickup on Sneak-Right-Click

**User Story:** As a player, I want to recover a placed peripheral by sneaking and right-clicking it, so that I can move my setup without losing items.

#### Acceptance Criteria

1. WHEN a player right-clicks a Peripheral_Entity while sneaking on the server side, THE VMC_Alpha SHALL remove the entity from the world.
2. WHEN a Peripheral_Entity is removed under criterion 1, THE VMC_Alpha SHALL drop one item stack of the corresponding Peripheral_Item at the entity's position.
3. WHEN a player right-clicks a Peripheral_Entity without sneaking, THE VMC_Alpha SHALL not remove the entity and SHALL return `ActionResult.PASS`.

### Requirement 9: Asset Provenance and Licensing

**User Story:** As an open-source contributor, I want VMC Alpha's licensing and asset origin to be explicit, so that downstream redistribution is legally clean.

#### Acceptance Criteria

1. THE VMC_Alpha SHALL include a `LICENSE` file at the project root containing the GNU General Public License version 3.
2. THE VMC_Alpha SHALL declare `license: "GPL-3.0-only"` in `fabric.mod.json`.
3. WHERE assets (textures, models, language strings) are reused from VirtualMC or new-vm-computers, THE VMC_Alpha SHALL preserve attribution to the upstream authors in a `CREDITS.md` file at the project root.
4. THE VMC_Alpha SHALL not bundle assets from sources whose licenses are incompatible with GPL-3.0-only.

### Requirement 10: Build Configuration

**User Story:** As a developer, I want a single Gradle command to produce an installable mod JAR, so that I can iterate quickly.

#### Acceptance Criteria

1. THE VMC_Alpha SHALL provide a Gradle build script that uses Fabric Loom 1.4 or later compatible with Minecraft 1.20.1.
2. WHEN `gradle build` is executed in the project root and all sources compile and tests pass, THE VMC_Alpha SHALL produce a runnable mod JAR in `build/libs/`.
5. IF `gradle build` cannot produce the JAR due to a compilation, dependency-resolution, or test failure, THEN THE VMC_Alpha SHALL terminate the build with a non-zero exit code and an error message identifying the failing task.
3. WHEN `gradle runClient` is executed in the project root, THE VMC_Alpha SHALL launch a Minecraft 1.20.1 client with the mod loaded.
4. WHEN `gradle runServer` is executed in the project root, THE VMC_Alpha SHALL launch a Minecraft 1.20.1 dedicated server with the mod loaded.
