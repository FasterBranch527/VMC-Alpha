# VMC Alpha — Статус реализации

## Что уже сделано ✅

### Файлы созданы и готовы:

| Файл | Описание |
|------|----------|
| `build.gradle` | Gradle сборка с Fabric Loom 1.4, Java 17, все зависимости (minecraft, yarn, fabric-loader, fabric-api, jqwik, junit, mockito) |
| `settings.gradle` | Имя проекта `vmc-alpha`, репозиторий Fabric Maven |
| `gradle.properties` | Версии: minecraft=1.20.1, yarn=1.20.1+build.10, loader=0.15.11, fabric-api=0.92.2+1.20.1 |
| `gradle/wrapper/gradle-wrapper.properties` | Gradle 8.5-bin (воспроизводимая сборка) |
| `src/main/resources/fabric.mod.json` | id=vmcalpha, license=GPL-3.0-only, entrypoints main+client, depends minecraft/java/fabricloader/fabric-api |
| `src/main/java/com/vmcalpha/VmcAlphaClient.java` | Пустой ClientModInitializer, TODO для рендереров (задача 7.4) |
| `src/main/java/com/vmcalpha/registry/ModItems.java` | 25 предметов: 8 периферийных (placeholder Item), 12 компонентов, 5 косметических + register() + peripherals()/components()/cosmetics() |
| `src/main/java/com/vmcalpha/entity/PeripheralEntity.java` | Абстрактный класс: DataTracker (LookAtX/Y/Z + Owner), NBT read/write, isCollidable/canHit/damage, interact (sneak=pickup) |
| `src/main/java/com/vmcalpha/util/PlacementRaycaster.java` | Два метода raycast: основной (LivingEntity) и тестируемый (Vec3d, World) |
| `LICENSE` | Полный текст GNU GPL v3 |
| `CREDITS.md` | Атрибуция VirtualMC и new-vm-computers, таблица 25 текстур (пока placeholder) |

---

## Что ещё НЕ сделано ❌

### Волна 1 (в процессе — были запущены, но прерваны):

| Задача | Файл | Описание |
|--------|------|----------|
| 3.2 | `src/test/.../catalogue/ItemCatalogueRegistrationTest.java` | jqwik Property 1: проверка регистрации всех 25 предметов в реестре |
| 3.3 | `src/test/.../item/ComponentCosmeticPlainnessTest.java` | jqwik Property 5: компоненты и косметика — чистый `Item.class` |
| 5.1 | `src/main/.../registry/ModItemGroups.java` | 3 creative tab: parts/peripherals/others + register() + populate() |
| 7.1 | `KeyboardEntity.java`, `MouseEntity.java`, `MousePadEntity.java` | Тонкие подклассы PeripheralEntity, asItem() возвращает нужный предмет |
| 7.2 | `CrtScreenEntity.java`, `FlatscreenEntity.java`, `WallTvEntity.java` | То же самое для экранов |
| 7.3 | `PcEntity.java` | asItem() → ModItems.PC_CASE |
| 8.2 | `src/test/.../item/PlaceableItemRaycastTest.java` | jqwik Property 8: геометрия raycast |
| 9.1 | `src/main/.../item/PlaceableItem.java` | Логика размещения: raycast → spawn entity → decrement stack |
| 11.1 | `src/main/resources/assets/vmcalpha/lang/en_us.json` | 25 ключей item.vmcalpha.* + 3 ключа itemGroup.vmcalpha.* |
| 11.2 | `assets/vmcalpha/models/item/<path>.json` × 25 | Модели предметов (parent: item/generated) |
| 11.3 | `assets/vmcalpha/textures/item/<path>.png` × 25 | Placeholder PNG 16×16 |
| 13.1 | `src/test/.../boot/FabricModJsonSmokeTest.java` | Smoke-тест: парсит fabric.mod.json, проверяет id/license/depends/entrypoints |
| 13.2 | `src/test/.../boot/BuildSmokeTest.java` | Smoke-тест: читает build.gradle, проверяет loom 1.4+ и Java 17 |

### Волна 2 (не начата):

| Задача | Файл | Описание |
|--------|------|----------|
| 4.1 | `src/main/.../registry/ModEntities.java` | 7 EntityType с правильными hitbox-размерами (зависит от 7.1–7.3) |
| 5.2 | `src/test/.../catalogue/ItemGroupCatalogueTest.java` | jqwik Property 3: группы предметов |
| 6.2 | `src/test/.../entity/PeripheralEntityInvariantsTest.java` | jqwik Property 6: isCollidable/canHit/damage |
| 6.3 | `src/test/.../entity/PeripheralEntityNbtTest.java` | jqwik Property 7: NBT round-trip |
| 11.4 | `src/test/.../catalogue/AssetCoverageTest.java` | jqwik Property 4: lang/model/texture coverage |
| 13.3 | `src/test/.../catalogue/ItemGroupSmokeTest.java` | Smoke-тест групп предметов |
| 14.3 | — | Проверка лицензионной совместимости ассетов, обновление CREDITS.md |

### Волна 3 (не начата):

| Задача | Файл | Описание |
|--------|------|----------|
| 2.1 | `src/main/.../VmcAlpha.java` | Главный ModInitializer: register всего + try/catch с логгером |
| 4.2 | `src/test/.../catalogue/EntityCatalogueRegistrationTest.java` | jqwik Property 2: регистрация entity types |
| 6.4 | `src/test/.../entity/PeripheralEntityInteractTest.java` | jqwik Property 13: sneak-pickup |
| 7.4 | `VmcAlphaClient.java` (обновить) | Регистрация EmptyEntityRenderer для 7 типов |
| 9.2 | `ModItems.java` (обновить) | Заменить placeholder Item на PlaceableItem с нужным EntityType |
| 9.3 | `PlaceableItemRaycastTest.java` (дополнить) | jqwik Property 9: MISS → ничего не спавнится |

### Волны 4–6 (не начаты):

| Задача | Файл | Описание |
|--------|------|----------|
| 2.3 | `src/test/.../boot/ModInitFailureTest.java` | Mockito-тест: исключение при инициализации |
| 6.5 | `PeripheralEntityInteractTest.java` (дополнить) | jqwik Property 14: non-sneak = PASS |
| 9.4 | `PlaceableItemSpawnTest.java` | jqwik Property 10: успешный спавн |
| 9.5 | `PlaceableItemSpawnTest.java` (дополнить) | jqwik Property 11: creative flag |
| 9.6 | `PlaceableItemSpawnTest.java` (дополнить) | jqwik Property 12: hand/side gating |
| 12.1 | `PickupRoundTripTest.java` | jqwik Property 15: place→pickup conservation |

### Чекпоинты:
- **Задача 10**: запустить `gradle test`, убедиться что всё проходит
- **Задача 15**: финальный прогон тестов

---

## Важные зависимости

- `VmcAlpha.java` (2.1) нужен **после** ModItems, ModEntities, ModItemGroups
- `ModEntities.java` (4.1) нужен **после** всех 7 entity-классов (7.1–7.3)
- `PlaceableItem.java` (9.1) нужен **после** PlacementRaycaster и PeripheralEntity
- `ModItems.java` перепрошивка (9.2) нужна **после** PlaceableItem и ModEntities
- Все property-тесты требуют `FakeWorld`, `FakePlayer`, `FakeRaycastResult` — вспомогательные классы для тестов без живого MinecraftServer (описаны в design.md)

---

## Версии зависимостей

```
minecraft:        1.20.1
yarn mappings:    1.20.1+build.10
fabric-loader:    0.15.11
fabric-api:       0.92.2+1.20.1
fabric-loom:      1.4-SNAPSHOT
java:             17
jqwik:            1.8.1
junit-jupiter:    5.10.1
mockito-core:     5.8.0
gradle:           8.5
```

---

## Структура пакетов

```
com.vmcalpha
├── VmcAlpha                    ← ModInitializer (НЕ создан)
├── VmcAlphaClient              ← ClientModInitializer (создан, пустой)
├── registry
│   ├── ModItems                ← создан (placeholder peripherals)
│   ├── ModEntities             ← НЕ создан
│   └── ModItemGroups           ← НЕ создан
├── item
│   └── PlaceableItem           ← НЕ создан
├── entity
│   ├── PeripheralEntity        ← создан
│   ├── KeyboardEntity          ← НЕ создан
│   ├── MouseEntity             ← НЕ создан
│   ├── MousePadEntity          ← НЕ создан
│   ├── CrtScreenEntity         ← НЕ создан
│   ├── FlatscreenEntity        ← НЕ создан
│   ├── WallTvEntity            ← НЕ создан
│   └── PcEntity                ← НЕ создан
└── util
    └── PlacementRaycaster      ← создан
```
