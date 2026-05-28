# Design Document

## Overview

VMC Alpha is a Fabric mod for Minecraft 1.20.1 (Java 17) that establishes a stable, asset-complete foundation for a future virtual-computer mod. The scope of this spec is deliberately narrow:

- Register a fixed catalogue of items (peripherals, components, cosmetics).
- Register entity types for placeable peripherals.
- Register three creative-tab item groups.
- Provide a generic `PeripheralEntity` superclass with persistent `LookAtVector` and `OwnerUUID`.
- Provide a generic `PlaceableItem` that, on right-click, raycasts and spawns the matching `PeripheralEntity`.
- Provide pickup-on-sneak-right-click that removes the entity and drops one item.
- Provide a Fabric Loom 1.4+ Gradle build that produces a runnable JAR and supports `runClient` / `runServer`.

All interactive behaviour (VM execution, screen streaming, GUI flows, networking) is **out of scope** and is not present in any class created by this spec.

The design favours a single, generic `PeripheralEntity` and a single, generic `PlaceableItem`, both parameterised by a per-peripheral descriptor. This keeps the seven peripheral entity classes from diverging from each other and ensures the placement / pickup / NBT round-trip rules are implemented exactly once.

### Predecessor Research

Two predecessor projects, **VirtualMC** and **new-vm-computers**, both implement a similar peripheral system. The relevant patterns extracted from them and used in this design:

- A common abstract entity superclass owns the `LookAtVector` (three `TrackedData<Float>` slots) and `OwnerUUID` (one `TrackedData<String>` slot). Subclasses differ only in their entity type / hitbox.
- A single `PlaceableItem` subclass of `Item` performs a raycast in `use(World, PlayerEntity, Hand)`, spawns the entity on the server, and returns `ActionResult.SUCCESS` on the client so the swing animation plays.
- The raycast uses `RaycastContext` with `ShapeType.OUTLINE` and `FluidHandling.NONE` and a fixed 5.0-block reach.
- Sneak-right-click on the entity removes it and drops one item; non-sneak right-click is a no-op.

References:
- Fabric API EntityType registration: `net.fabricmc.fabric.api.object.builder.v1.entity.FabricEntityTypeBuilder`.
- Fabric API ItemGroup registration: `net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup` and `ItemGroupEvents`.
- Mojang `World.raycast(RaycastContext)` and `ProjectileUtil.raycast` for the entity-aware variant.

Where this design diverges from the predecessors it is to satisfy explicit requirements in `requirements.md` (notably the off-hand exclusion in 7.8 and the creative-mode no-consume rule in 7.6).

## Architecture

### Module Layout

The mod is a single Gradle module produced by Fabric Loom. Java package root: `com.vmcalpha`.

```
com.vmcalpha
├── VmcAlpha                       // ModInitializer entrypoint
├── VmcAlphaClient                 // ClientModInitializer entrypoint (model + entity-renderer wiring)
├── registry
│   ├── ModItems                   // all Item instances + register()
│   ├── ModEntities                // all EntityType instances + register()
│   └── ModItemGroups              // three RegistryKey<ItemGroup>s + register()
├── item
│   └── PlaceableItem              // generic right-click-to-place item
├── entity
│   ├── PeripheralEntity           // abstract superclass, DataTracker + NBT
│   ├── KeyboardEntity
│   ├── MouseEntity
│   ├── MousePadEntity
│   ├── CrtScreenEntity
│   ├── FlatscreenEntity
│   ├── WallTvEntity
│   └── PcEntity
└── util
    └── PlacementRaycaster         // pure raycast helper, testable without a live World
```

### Mod Lifecycle

```mermaid
flowchart TD
    A[Fabric Loader] -->|ModInitializer.onInitialize| B[VmcAlpha.onInitialize]
    B --> C[ModItems.register]
    B --> D[ModEntities.register]
    B --> E[ModItemGroups.register]
    B --> F[ItemGroupEvents.modifyEntries]
    C --> G[Items live in registry]
    D --> H[EntityTypes live in registry]
    E --> I[ItemGroups live in registry]
    F --> J[Each item appears in its tab]
```

`onInitialize` is wrapped in a try/catch that logs via SLF4J logger `vmcalpha`, swallows any secondary logging exception, and rethrows the original exception so Fabric still aborts mod loading.

### Right-Click Placement Flow

```mermaid
sequenceDiagram
    participant P as Player
    participant I as PlaceableItem.use
    participant R as PlacementRaycaster
    participant W as ServerWorld
    participant E as PeripheralEntity

    P->>I: rightClick(hand)
    alt hand != MAIN_HAND
        I-->>P: ActionResult.PASS
    else client side
        I-->>P: ActionResult.SUCCESS (swing only)
    else server side
        I->>R: raycast(eye, look, 5.0, OUTLINE, NONE)
        alt MISS
            R-->>I: HitResult{MISS}
            I-->>P: ActionResult.PASS (no spawn, no consume)
        else BLOCK or ENTITY
            R-->>I: HitResult{pos}
            I->>W: spawnEntity(new PeripheralEntity)
            I->>E: setLookAt(hit.pos), setOwner(player.uuid)
            alt creative
                I-->>P: stack unchanged
            else survival/adventure
                I->>P: stack.decrement(1)
            end
            I-->>P: ActionResult.CONSUME
        end
    end
```

### Pickup Flow

```mermaid
sequenceDiagram
    participant P as Player
    participant E as PeripheralEntity.interact
    participant W as ServerWorld

    P->>E: rightClick(hand)
    alt !player.isSneaking
        E-->>P: ActionResult.PASS
    else server side
        E->>W: dropStack(new ItemStack(matchingItem, 1))
        E->>W: discard()
        E-->>P: ActionResult.SUCCESS
    else client side
        E-->>P: ActionResult.SUCCESS
    end
```

### Build Pipeline

`build.gradle` applies `fabric-loom` 1.4+ and declares dependencies on `minecraft 1.20.1`, `yarn` mappings, `fabric-loader`, and `fabric-api`. `sourceCompatibility` and `targetCompatibility` are `JavaVersion.VERSION_17`. The standard Loom tasks `build`, `runClient`, and `runServer` are inherited and are not overridden. `gradle build` runs `compileJava`, `processResources`, `test`, and `remapJar`; failure in any of these terminates the build with a non-zero exit code, which is Gradle's default behaviour.

## Components and Interfaces

### `VmcAlpha implements ModInitializer`

```java
public final class VmcAlpha implements ModInitializer {
    public static final String MOD_ID = "vmcalpha";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    @Override public void onInitialize() {
        try {
            ModItems.register();
            ModEntities.register();
            ModItemGroups.register();
            ModItemGroups.populate();
        } catch (Throwable original) {
            try { LOGGER.error("VMC Alpha failed to initialize", original); }
            catch (Throwable secondary) { /* suppressed per Req 1.9 */ }
            throw original;
        }
    }
}
```

### `ModItems`

A `final` class with `public static final Item` fields for every item listed in Requirement 3 and a `register()` method that calls `Registry.register(Registries.ITEM, Identifier, Item)` for each. Peripheral items are constructed as `new PlaceableItem(new FabricItemSettings().maxCount(1), peripheralDescriptor)`. Component items use `new Item(new FabricItemSettings().maxCount(64))`. Cosmetic items use `new Item(new FabricItemSettings().maxCount(1))`.

`ModItems` exposes a `List<Item> peripherals()`, `List<Item> components()`, and `List<Item> cosmetics()` so `ModItemGroups` can populate the tabs without re-listing every item.

### `ModEntities`

Holds one `EntityType<? extends PeripheralEntity>` per peripheral. Each is built with:

```java
public static final EntityType<KeyboardEntity> KEYBOARD =
    Registry.register(Registries.ENTITY_TYPE,
        new Identifier(MOD_ID, "keyboard"),
        FabricEntityTypeBuilder
            .<KeyboardEntity>create(SpawnGroup.MISC, KeyboardEntity::new)
            .dimensions(EntityDimensions.fixed(0.5f, 0.0625f))
            .trackRangeBlocks(60)
            .trackedUpdateRate(2)
            .build());
```

Hitbox dimensions per entity are taken verbatim from Requirement 5.

### `ModItemGroups`

Defines three `RegistryKey<ItemGroup>`s (`PARTS`, `PERIPHERALS`, `OTHERS`) and registers an `ItemGroup` for each:

```java
Registry.register(Registries.ITEM_GROUP, PARTS.getValue(),
    FabricItemGroup.builder()
        .displayName(Text.translatable("itemGroup.vmcalpha.parts"))
        .icon(() -> new ItemStack(ModItems.MOTHERBOARD))
        .build());
```

`populate()` calls `ItemGroupEvents.modifyEntriesEvent(PARTS).register(content -> ModItems.components().forEach(content::add))` and equivalent for the other two groups. This satisfies Requirements 2.4, 2.5, 2.6.

### `PlaceableItem`

```java
public class PlaceableItem extends Item {
    private final EntityType<? extends PeripheralEntity> entityType;

    public PlaceableItem(Settings settings, EntityType<? extends PeripheralEntity> entityType) {
        super(settings);
        this.entityType = entityType;
    }

    @Override public TypedActionResult<ItemStack> use(World world, PlayerEntity player, Hand hand) {
        if (hand != Hand.MAIN_HAND) return TypedActionResult.pass(player.getStackInHand(hand));
        if (world.isClient) return TypedActionResult.success(player.getStackInHand(hand));

        HitResult hit = PlacementRaycaster.raycast(player, 5.0);
        if (hit.getType() == HitResult.Type.MISS) {
            return TypedActionResult.pass(player.getStackInHand(hand));
        }

        Vec3d pos = hit.getPos();
        PeripheralEntity entity = entityType.create(world);
        entity.refreshPositionAndAngles(pos.x, pos.y, pos.z, player.getYaw(), 0f);
        entity.setLookAt(pos);
        entity.setOwner(player.getUuid());
        world.spawnEntity(entity);

        ItemStack stack = player.getStackInHand(hand);
        if (!player.getAbilities().creativeMode) stack.decrement(1);
        return TypedActionResult.consume(stack);
    }
}
```

This satisfies Requirements 7.1–7.8 in one place. The raycast is delegated to `PlacementRaycaster` so the geometry is testable.

### `PlacementRaycaster`

A pure helper. The non-test entry point takes a `LivingEntity` and reads its world; an overload accepts the eye position, look vector, world, and entity-to-exclude so unit tests can build inputs without a live `World`:

```java
public static HitResult raycast(LivingEntity source, double distance) {
    Vec3d start = source.getCameraPosVec(1.0f);
    Vec3d end   = start.add(source.getRotationVec(1.0f).multiply(distance));
    RaycastContext ctx = new RaycastContext(
        start, end,
        RaycastContext.ShapeType.OUTLINE,
        RaycastContext.FluidHandling.NONE,
        source);
    return source.getWorld().raycast(ctx);
}
```

The constants `OUTLINE` and `NONE` and the 5.0 default distance match Requirement 7.1 exactly.

### `PeripheralEntity`

Abstract subclass of `net.minecraft.entity.Entity`:

```java
public abstract class PeripheralEntity extends Entity {
    private static final TrackedData<Float>  LOOK_AT_X = DataTracker.registerData(PeripheralEntity.class, TrackedDataHandlerRegistry.FLOAT);
    private static final TrackedData<Float>  LOOK_AT_Y = DataTracker.registerData(PeripheralEntity.class, TrackedDataHandlerRegistry.FLOAT);
    private static final TrackedData<Float>  LOOK_AT_Z = DataTracker.registerData(PeripheralEntity.class, TrackedDataHandlerRegistry.FLOAT);
    private static final TrackedData<String> OWNER     = DataTracker.registerData(PeripheralEntity.class, TrackedDataHandlerRegistry.STRING);

    @Override protected void initDataTracker() {
        dataTracker.startTracking(LOOK_AT_X, 0f);
        dataTracker.startTracking(LOOK_AT_Y, 0f);
        dataTracker.startTracking(LOOK_AT_Z, 0f);
        dataTracker.startTracking(OWNER, "");
    }

    public Vec3d getLookAt() { return new Vec3d(dataTracker.get(LOOK_AT_X), dataTracker.get(LOOK_AT_Y), dataTracker.get(LOOK_AT_Z)); }
    public void  setLookAt(Vec3d v) { dataTracker.set(LOOK_AT_X, (float) v.x); dataTracker.set(LOOK_AT_Y, (float) v.y); dataTracker.set(LOOK_AT_Z, (float) v.z); }
    public UUID  getOwner()  { String s = dataTracker.get(OWNER); return s.isEmpty() ? null : UUID.fromString(s); }
    public void  setOwner(UUID id) { dataTracker.set(OWNER, id == null ? "" : id.toString()); }

    @Override public boolean isCollidable() { return true; }
    @Override public boolean canHit()       { return true; }
    @Override public boolean damage(DamageSource src, float amount) { return false; }

    @Override protected void readCustomDataFromNbt(NbtCompound nbt) {
        dataTracker.set(LOOK_AT_X, nbt.getFloat("LookAtX"));
        dataTracker.set(LOOK_AT_Y, nbt.getFloat("LookAtY"));
        dataTracker.set(LOOK_AT_Z, nbt.getFloat("LookAtZ"));
        dataTracker.set(OWNER,     nbt.getString("Owner"));
    }

    @Override protected void writeCustomDataToNbt(NbtCompound nbt) {
        nbt.putFloat("LookAtX", dataTracker.get(LOOK_AT_X));
        nbt.putFloat("LookAtY", dataTracker.get(LOOK_AT_Y));
        nbt.putFloat("LookAtZ", dataTracker.get(LOOK_AT_Z));
        nbt.putString("Owner",   dataTracker.get(OWNER));
    }

    /** Item to drop when the entity is picked up. Subclasses provide. */
    public abstract Item asItem();

    @Override public ActionResult interact(PlayerEntity player, Hand hand) {
        if (!player.isSneaking()) return ActionResult.PASS;
        if (!getWorld().isClient) {
            getWorld().spawnEntity(new ItemEntity(getWorld(), getX(), getY(), getZ(), new ItemStack(asItem(), 1)));
            discard();
        }
        return ActionResult.SUCCESS;
    }
}
```

Each concrete subclass (`KeyboardEntity`, …, `PcEntity`) is a thin wrapper that supplies the entity-type constructor argument and returns its matching item from `asItem()`. There is no per-subclass behaviour beyond that; the seven classes exist only because Minecraft requires a distinct class per `EntityType` for client-side renderer registration.

### `VmcAlphaClient`

Empty `ClientModInitializer.onInitializeClient()` for this scope. It registers an `EmptyEntityRenderer` (or `MinecartEntityRenderer`-style placeholder) for each peripheral entity type so the client does not crash when one is sent over the wire. Real renderers are out of scope.

## Data Models

### Item Catalogue

| Group        | Path                  | maxCount | Translation key                    |
| ------------ | --------------------- | -------- | ---------------------------------- |
| Peripheral   | `flatscreen`          | 1        | `item.vmcalpha.flatscreen`         |
| Peripheral   | `crt_screen`          | 1        | `item.vmcalpha.crt_screen`         |
| Peripheral   | `walltv`              | 1        | `item.vmcalpha.walltv`             |
| Peripheral   | `keyboard`            | 1        | `item.vmcalpha.keyboard`           |
| Peripheral   | `mouse`               | 1        | `item.vmcalpha.mouse`              |
| Peripheral   | `mouse_pad`           | 1        | `item.vmcalpha.mouse_pad`          |
| Peripheral   | `pc_case`             | 1        | `item.vmcalpha.pc_case`            |
| Peripheral   | `pc_case_sidepanel`   | 1        | `item.vmcalpha.pc_case_sidepanel`  |
| Component    | `motherboard`         | 64       | `item.vmcalpha.motherboard`        |
| Component    | `motherboard64`       | 64       | `item.vmcalpha.motherboard64`      |
| Component    | `ram_64m`             | 64       | `item.vmcalpha.ram_64m`            |
| Component    | `ram_256m`            | 64       | `item.vmcalpha.ram_256m`           |
| Component    | `ram_1g`              | 64       | `item.vmcalpha.ram_1g`             |
| Component    | `ram_2g`              | 64       | `item.vmcalpha.ram_2g`             |
| Component    | `ram_4g`              | 64       | `item.vmcalpha.ram_4g`             |
| Component    | `cpu2`                | 64       | `item.vmcalpha.cpu2`               |
| Component    | `cpu4`                | 64       | `item.vmcalpha.cpu4`               |
| Component    | `cpu6`                | 64       | `item.vmcalpha.cpu6`               |
| Component    | `gpu`                 | 64       | `item.vmcalpha.gpu`                |
| Component    | `harddrive`           | 64       | `item.vmcalpha.harddrive`          |
| Cosmetic     | `pc_case_no_panel`    | 1        | `item.vmcalpha.pc_case_no_panel`   |
| Cosmetic     | `pc_case_only_panel`  | 1        | `item.vmcalpha.pc_case_only_panel` |
| Cosmetic     | `pc_case_glass_panel` | 1        | `item.vmcalpha.pc_case_glass_panel`|
| Cosmetic     | `tablet`              | 1        | `item.vmcalpha.tablet`             |
| Cosmetic     | `package`             | 1        | `item.vmcalpha.package`            |

### Entity Catalogue

| Identifier             | Item dropped on pickup | Width  | Height  | Track range | Update rate |
| ---------------------- | ---------------------- | ------ | ------- | ----------- | ----------- |
| `vmcalpha:keyboard`    | `keyboard`             | 0.5    | 0.0625  | 60          | 2           |
| `vmcalpha:mouse`       | `mouse`                | 0.25   | 0.0625  | 60          | 2           |
| `vmcalpha:mouse_pad`   | `mouse_pad`            | 1.0    | 0.0625  | 60          | 2           |
| `vmcalpha:crt_screen`  | `crt_screen`           | 0.8    | 0.8     | 60          | 2           |
| `vmcalpha:flatscreen`  | `flatscreen`           | 0.8    | 0.8     | 60          | 2           |
| `vmcalpha:walltv`      | `walltv`               | 1.0    | 1.2     | 60          | 2           |
| `vmcalpha:pc`          | `pc_case`              | 0.375  | 0.6875  | 60          | 2           |

### Item Group Catalogue

| Identifier              | Display key                       | Icon item       | Members          |
| ----------------------- | --------------------------------- | --------------- | ---------------- |
| `vmcalpha:parts`        | `itemGroup.vmcalpha.parts`        | `motherboard`   | All Components   |
| `vmcalpha:peripherals`  | `itemGroup.vmcalpha.peripherals`  | `flatscreen`    | All Peripherals  |
| `vmcalpha:others`       | `itemGroup.vmcalpha.others`       | `package`       | All Cosmetics    |

### Persistent Entity State (NBT)

| Key       | Type   | Source `TrackedData` |
| --------- | ------ | -------------------- |
| `LookAtX` | Float  | `lookAtX`            |
| `LookAtY` | Float  | `lookAtY`            |
| `LookAtZ` | Float  | `lookAtZ`            |
| `Owner`   | String | `owner`              |

### Peripheral-Item ↔ Entity-Type Mapping

`PlaceableItem` carries an `EntityType<? extends PeripheralEntity>` field set at construction. `PeripheralEntity` carries an `Item asItem()` accessor. The two together form a one-to-one bijection over the seven peripheral kinds; `pc_case` and `pc_case_sidepanel` share the same `pc` entity type (the side-panel item is a visual variant placed during PC building, but in this scope both items spawn a `PcEntity` on right-click — this matches Requirement 5 which lists only seven entity types).


## Correctness Properties

*A property is a characteristic or behavior that should hold true across all valid executions of a system — essentially, a formal statement about what the system should do. Properties serve as the bridge between human-readable specifications and machine-verifiable correctness guarantees.*

PBT is appropriate here because the placement, pickup, NBT, and registry behaviour are pure functions of input state with no UI rendering involved. The mod's I/O surface (the `World`, `DataTracker`, and `Item`/`Entity` registries) is wrapped by thin adapters so the underlying logic can be exercised against in-memory fakes.

### Property 1: Item-catalogue registration

*For any* item in the static `ModItems` catalogue, after `ModItems.register()` runs, `Registries.ITEM` contains an item under the identifier `Identifier("vmcalpha", entry.path)` whose `getMaxCount()` equals `entry.maxCount`.

**Validates: Requirements 1.5, 3.1, 3.2, 3.3, 3.4**

### Property 2: Entity-catalogue registration

*For any* entity in the static `ModEntities` catalogue, after `ModEntities.register()` runs, `Registries.ENTITY_TYPE` contains an `EntityType` under the identifier `Identifier("vmcalpha", entry.path)` whose dimensions, track range, and update rate equal `entry.expectedDimensions`, `60`, and `2` respectively.

**Validates: Requirements 1.6, 5.1, 5.2, 5.3, 5.4, 5.5, 5.6, 5.7**

### Property 3: Item-group catalogue and membership

*For any* group in the static `ModItemGroups` catalogue, after `ModItemGroups.register()` and `populate()` run, `Registries.ITEM_GROUP` contains the group under the expected identifier with the expected display-name key and icon item, and the group's display stacks contain exactly the items assigned to that group in the catalogue (Components → parts, Peripherals → peripherals, Cosmetics → others).

**Validates: Requirements 1.7, 2.1, 2.2, 2.3, 2.4, 2.5, 2.6**

### Property 4: Translation and asset coverage

*For any* item path in the static catalogue, the bundled `assets/vmcalpha/lang/en_us.json` contains the key `item.vmcalpha.<path>`, the file `assets/vmcalpha/models/item/<path>.json` exists on the classpath, and the file `assets/vmcalpha/textures/item/<path>.png` exists on the classpath. *For any* item-group identifier in the catalogue, `en_us.json` contains the corresponding `itemGroup.vmcalpha.<name>` key.

**Validates: Requirements 2.7, 3.5, 3.6, 3.7**

### Property 5: Component and cosmetic items have no custom behaviour

*For any* item registered as a Component or Cosmetic, `item.getClass() == net.minecraft.item.Item.class`, ensuring no `use`, `getName`, `getRarity`, or `appendTooltip` override changes its interaction or appearance from a vanilla `Item`.

**Validates: Requirements 4.1, 4.2, 4.3**

### Property 6: Peripheral entity hit/collide/damage invariants

*For any* `PeripheralEntity` instance with any `LookAtVector` and any `OwnerUUID`, `isCollidable()` returns `true`, `canHit()` returns `true`, and `damage(source, amount)` returns `false` for any `DamageSource` and any `float` amount, leaving the entity alive.

**Validates: Requirements 6.1, 6.2, 6.3**

### Property 7: NBT round-trip preserves LookAt and Owner

*For any* `Vec3d` with finite (non-NaN, non-infinite) `float` components and any `UUID`, when those values are set on a fresh `PeripheralEntity`, then `writeCustomDataToNbt` is called into a fresh `NbtCompound`, then `readCustomDataFromNbt` is called on a second fresh entity, the second entity's `getLookAt()` equals the original `Vec3d` (component-wise float equality after the `double → float → double` narrowing) and `getOwner()` equals the original `UUID`.

**Validates: Requirements 6.4, 6.5, 6.6, 6.7, 6.8**

### Property 8: Placement raycast geometry

*For any* `Vec3d` eye position and any non-zero `Vec3d` look vector, `PlacementRaycaster` constructs a `RaycastContext` whose start equals the eye position, whose end equals `eye + look.normalize().multiply(5.0)`, whose `ShapeType` is `OUTLINE`, and whose `FluidHandling` is `NONE`.

**Validates: Requirements 7.1**

### Property 9: Missed raycast does not spawn or consume

*For any* `PlaceableItem` and any player state, when the underlying raycast returns `HitResult.Type.MISS`, no entity is added to the world and the held `ItemStack` count is unchanged.

**Validates: Requirements 7.2**

### Property 10: Successful placement spawns the matching entity with the correct state

*For any* `PlaceableItem` with bound `EntityType` `T`, any hit position `P` of type `BLOCK` or `ENTITY`, and any placing player `pl`, a successful `use` call on the server produces exactly one new entity, of type `T`, at position `P`, with `getLookAt()` equal to `P` and `getOwner()` equal to `pl.getUuid()`.

**Validates: Requirements 7.3, 7.4**

### Property 11: Stack-decrement honours creative flag

*For any* `PlaceableItem` and any held `ItemStack` with count `n ≥ 1`, after a successful server-side placement, the held stack count equals `n` when the player is in creative mode and `n − 1` otherwise.

**Validates: Requirements 7.5, 7.6**

### Property 12: Hand and side gating return the right ActionResult

*For any* `PlaceableItem` and any player state, `use(world, player, OFF_HAND)` returns `TypedActionResult.pass(stack)` and spawns no entity, and `use(clientWorld, player, MAIN_HAND)` returns `TypedActionResult.success(stack)` without spawning an entity (entity spawning happens only on the server-side branch).

**Validates: Requirements 7.7, 7.8**

### Property 13: Sneak-right-click removes the entity and drops one matching item

*For any* `PeripheralEntity` of type `T` with bound drop item `I`, when `interact(player, hand)` is called server-side with `player.isSneaking() == true`, the entity is removed (`isRemoved() == true`) and exactly one new `ItemEntity` carrying `ItemStack(I, 1)` is spawned at the original entity's position.

**Validates: Requirements 8.1, 8.2**

### Property 14: Non-sneak interact is a no-op

*For any* `PeripheralEntity` and any player with `isSneaking() == false`, `interact(player, hand)` returns `ActionResult.PASS` and the entity is still alive afterwards.

**Validates: Requirements 8.3**

### Property 15: Place-then-pickup conservation in survival

*For any* `PlaceableItem` with bound entity type `T` and bound drop item `I` (where `I == itemBeingPlaced`), any non-creative player holding a stack of `n ≥ 1`, any non-MISS raycast hit, and any subsequent sneak-right-click on the placed entity, the player's "effective inventory count" (held stack count plus dropped-item entities of type `I` in the world) equals `n` after the place-then-pickup sequence completes; the world's count of `PeripheralEntity` instances of type `T` is unchanged from before placement.

**Validates: Requirements 7.5, 8.1, 8.2**

## Error Handling

### Initialization failure

`VmcAlpha.onInitialize` is wrapped in a try/catch:

1. The original exception is captured.
2. `LOGGER.error(message, original)` is attempted in an inner try/catch.
3. If the logger itself throws, that secondary exception is silently dropped (Requirement 1.9).
4. The original exception is rethrown from `onInitialize`. Fabric Loader treats this as a fatal mod-load error and aborts startup, which is the desired behaviour.

There is intentionally no fallback registration path: a partial registry would break later assumptions about catalogue completeness (Property 1, 2, 3), and recovering only some items would mask the bug.

### Invalid raycast input

`PlacementRaycaster.raycast` does not defensively guard against zero-length look vectors. Minecraft's `LivingEntity.getRotationVec` always returns a unit vector, so the in-game caller never produces a degenerate input. The unit-test entry point (`raycast(eye, look, distance, source)`) documents that callers must pass a non-zero look vector; this is captured as a precondition in Property 8.

### NBT corruption

`readCustomDataFromNbt` reads with `nbt.getFloat("LookAtX")` etc., which returns `0.0f` for missing or wrong-type keys, and `nbt.getString("Owner")`, which returns `""`. `getOwner()` interprets the empty string as `null` rather than throwing on `UUID.fromString`. This means a corrupted save resurrects the entity with a zero LookAt and a null owner rather than failing the world load — consistent with the rest of vanilla Minecraft's permissive NBT behaviour.

### Spawn failure

`entityType.create(world)` returns `null` if the entity factory rejects the world (e.g. wrong dimension type). When this happens, `PlaceableItem.use` falls through with no spawn and no stack change, returning `ActionResult.PASS`. This is treated as a missed placement for the purposes of Property 9.

### Missing item drop

If `PeripheralEntity.asItem()` ever returns `null` for a subclass (a programming error), the pickup path catches the `NullPointerException` from `new ItemStack(null, 1)`, logs it via `LOGGER`, and still calls `discard()` so the world is not left with a stuck entity. This is a defensive guard, not a documented behaviour: the only goal is to prevent a single misconfigured peripheral from breaking the player's session. It is not covered by a property test, only by an example-based unit test.

## Testing Strategy

### Test Layout

```
src/test/java/com/vmcalpha/
├── catalogue/
│   ├── ItemCatalogueRegistrationTest.java       // Property 1
│   ├── EntityCatalogueRegistrationTest.java     // Property 2
│   ├── ItemGroupCatalogueTest.java              // Property 3
│   └── AssetCoverageTest.java                   // Property 4
├── item/
│   ├── ComponentCosmeticPlainnessTest.java      // Property 5
│   ├── PlaceableItemRaycastTest.java            // Properties 8, 9
│   ├── PlaceableItemSpawnTest.java              // Properties 10, 11, 12
│   └── PickupRoundTripTest.java                 // Property 15
├── entity/
│   ├── PeripheralEntityInvariantsTest.java      // Property 6
│   ├── PeripheralEntityNbtTest.java             // Property 7
│   └── PeripheralEntityInteractTest.java        // Properties 13, 14
└── boot/
    ├── ModInitFailureTest.java                  // examples for 1.8, 1.9
    └── BuildSmokeTest.java                      // configuration smoke checks
```

### Frameworks and configuration

- **Unit test framework**: JUnit 5 (`junit-jupiter`) — standard choice for a Gradle/Java project.
- **Property-based testing library**: [jqwik](https://jqwik.net/) — JUnit 5 — native, supports parameterised generators and shrinking. Property tests do not import additional Minecraft test frameworks; the in-memory fakes described below avoid needing a live `MinecraftServer`.
- **Iteration count**: every `@Property` is annotated with `tries = 100` (jqwik's `@Property` annotation), satisfying the minimum 100 iterations rule.
- **Tag format**: every property test carries a comment `// Feature: vmc-alpha-base, Property N: <text from design>` directly above the `@Property` annotation, mirroring the property number and statement in this document.
- **Mockito** is allowed for example-based tests (notably the init-failure tests) but is not used inside property tests.

### Fakes and harness

- `FakeWorld` — implements just enough of `World` to support `spawnEntity`, `raycast`, `isClient`, and `dropStack`. Recordings of spawned entities and dropped item stacks are exposed for assertions.
- `FakePlayer` — wraps `PlayerEntity` behaviour: holds a `PlayerAbilities` instance, a `Hand → ItemStack` map, an `isSneaking` flag, a configurable `eyePos`/`lookVec`, and a deterministic `UUID`.
- `FakeRaycastResult` — used by `PlacementRaycaster` tests to replace the real `World.raycast` call. Tests configure the result before each generated case.
- `PeripheralEntityHarness` — constructs a concrete `PeripheralEntity` (typically `KeyboardEntity`) bound to a `FakeWorld`, exposing helpers to set/get `LookAt` and `Owner` and to write/read NBT.

These fakes are not classpath-incompatible with Minecraft: they all extend or implement the same vanilla classes Loom puts on the test classpath. The harness avoids any code path that requires a real `MinecraftServer`.

### Generators (jqwik)

- `Arbitraries.uuids()` — produces non-null random `UUID` values.
- `vec3d()` — `Combinators.combine(finiteFloat, finiteFloat, finiteFloat).as(Vec3d::new)`. `finiteFloat` excludes NaN and infinity, matching the precondition on Property 7.
- `lookVec()` — non-zero direction vectors generated as a unit vector from a random `(yaw, pitch)`.
- `peripheralKind()` — picks one of the seven peripheral kinds and yields the matching `(item, entityType, dropItem)` triple.
- `nonNegativeStackCount()` — `Arbitraries.integers().between(1, 64)` for survival-mode start counts.

### Property-vs-example split

| Acceptance | Test type   | Why                                                         |
| ---------- | ----------- | ----------------------------------------------------------- |
| 1.5/1.6/1.7 | PROPERTY   | Universal over the static catalogue                          |
| 1.8/1.9    | EXAMPLE     | Specific failure-mode behaviour                              |
| 2.1–2.3    | SMOKE       | Three fixed configuration tuples                             |
| 2.4–2.6    | PROPERTY    | Universal over each catalogue subset                         |
| 2.7        | PROPERTY    | Universal over the group catalogue                           |
| 3.1–3.7    | PROPERTY    | Universal over the item catalogue                            |
| 4.1–4.3    | PROPERTY    | Universal over component+cosmetic catalogue                  |
| 5.1–5.7    | PROPERTY    | Universal over the entity catalogue                          |
| 6.1–6.8    | PROPERTY    | Quantified over generated `(LookAt, Owner)` and damage sources |
| 7.1        | PROPERTY    | Quantified over `(eye, look)` vectors                        |
| 7.2–7.8    | PROPERTY    | Quantified over peripheral kind and player state             |
| 8.1–8.3    | PROPERTY    | Quantified over peripheral kind and entity state             |
| 9.1–9.4    | SMOKE       | One-time licence/asset checks                                |
| 10.1       | SMOKE       | Single configuration value                                   |
| 10.2–10.5  | INTEGRATION | One-shot Gradle invocations in CI                            |

### Coverage requirements

- Every property in the Correctness Properties section maps to exactly one `@Property`-annotated test.
- Every catalogue entry is touched by a property iteration via the catalogue generators, so adding a new peripheral, component, or cosmetic later automatically extends test coverage as long as it is added to the static catalogue lists.
- The integration tests (10.2–10.5) run only in CI and are not part of the local `gradle test` cycle to keep the inner loop fast.
