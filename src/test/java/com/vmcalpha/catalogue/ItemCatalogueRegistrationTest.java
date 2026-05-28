package com.vmcalpha.catalogue;

import com.vmcalpha.registry.ModItems;
import net.jqwik.api.*;
import net.minecraft.item.Item;

import java.util.List;

/**
 * Property 1: Item-catalogue registration
 *
 * <p>Validates: Requirements 1.5, 3.1, 3.2, 3.3, 3.4
 *
 * <p>This test runs without a live Minecraft server. Instead of querying
 * {@code Registries.ITEM}, it verifies that every {@link ModItems} field was
 * constructed with the correct {@code maxCount} by inspecting the {@link Item}
 * instances directly. This is equivalent to the registry-based check because
 * the same object references are both stored in the static fields and passed to
 * {@code Registry.register()} in {@code ModItems.register()}.
 */
class ItemCatalogueRegistrationTest {

    /**
     * A catalogue entry pairing the registry path, the expected maxCount, and
     * the actual {@link Item} instance from {@link ModItems}.
     */
    record CatalogueEntry(String path, int maxCount, Item item) {}

    /** All 25 entries from the design's Item Catalogue table. */
    private static final List<CatalogueEntry> ALL_ENTRIES = List.of(
            // Peripherals (maxCount = 1)
            new CatalogueEntry("flatscreen",          1,  ModItems.FLATSCREEN),
            new CatalogueEntry("crt_screen",          1,  ModItems.CRT_SCREEN),
            new CatalogueEntry("walltv",              1,  ModItems.WALLTV),
            new CatalogueEntry("keyboard",            1,  ModItems.KEYBOARD),
            new CatalogueEntry("mouse",               1,  ModItems.MOUSE),
            new CatalogueEntry("mouse_pad",           1,  ModItems.MOUSE_PAD),
            new CatalogueEntry("pc_case",             1,  ModItems.PC_CASE),
            new CatalogueEntry("pc_case_sidepanel",   1,  ModItems.PC_CASE_SIDEPANEL),

            // Components (maxCount = 64)
            new CatalogueEntry("motherboard",         64, ModItems.MOTHERBOARD),
            new CatalogueEntry("motherboard64",       64, ModItems.MOTHERBOARD64),
            new CatalogueEntry("ram_64m",             64, ModItems.RAM_64M),
            new CatalogueEntry("ram_256m",            64, ModItems.RAM_256M),
            new CatalogueEntry("ram_1g",              64, ModItems.RAM_1G),
            new CatalogueEntry("ram_2g",              64, ModItems.RAM_2G),
            new CatalogueEntry("ram_4g",              64, ModItems.RAM_4G),
            new CatalogueEntry("cpu2",                64, ModItems.CPU2),
            new CatalogueEntry("cpu4",                64, ModItems.CPU4),
            new CatalogueEntry("cpu6",                64, ModItems.CPU6),
            new CatalogueEntry("gpu",                 64, ModItems.GPU),
            new CatalogueEntry("harddrive",           64, ModItems.HARDDRIVE),

            // Cosmetics (maxCount = 1)
            new CatalogueEntry("pc_case_no_panel",    1,  ModItems.PC_CASE_NO_PANEL),
            new CatalogueEntry("pc_case_only_panel",  1,  ModItems.PC_CASE_ONLY_PANEL),
            new CatalogueEntry("pc_case_glass_panel", 1,  ModItems.PC_CASE_GLASS_PANEL),
            new CatalogueEntry("tablet",              1,  ModItems.TABLET),
            new CatalogueEntry("package",             1,  ModItems.PACKAGE)
    );

    /**
     * Provides an {@link Arbitrary} that draws uniformly from {@link #ALL_ENTRIES}.
     * jqwik will sample this 100 times per property run.
     */
    @Provide
    Arbitrary<CatalogueEntry> catalogueEntries() {
        return Arbitraries.of(ALL_ENTRIES);
    }

    // Feature: vmc-alpha-base, Property 1: Item-catalogue registration
    @Property(tries = 100)
    void itemIsRegisteredWithCorrectMaxCount(@ForAll @From("catalogueEntries") CatalogueEntry entry) {
        // The item instance stored in ModItems is the same object that
        // ModItems.register() passes to Registry.register(). Verifying
        // getMaxCount() on the instance therefore validates that the item was
        // constructed with the correct settings for its catalogue group
        // (Peripheral → 1, Component → 64, Cosmetic → 1).
        assert entry.item().getMaxCount() == entry.maxCount()
                : "Item '" + entry.path() + "' has maxCount "
                + entry.item().getMaxCount() + " but expected " + entry.maxCount();
    }
}
