package com.vmcalpha.registry;

import net.fabricmc.fabric.api.item.v1.FabricItemSettings;
import net.minecraft.item.Item;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.util.Identifier;

import java.util.List;

/**
 * Static catalogue of every item registered by VMC Alpha.
 *
 * <p>Peripheral fields are plain {@link Item} placeholders until task 9.2
 * re-types them to {@code PlaceableItem} once {@code PlaceableItem} and
 * {@code ModEntities} exist.
 */
public final class ModItems {

    // -------------------------------------------------------------------------
    // Peripherals (maxCount = 1)
    // -------------------------------------------------------------------------

    public static final Item FLATSCREEN =
            new Item(new FabricItemSettings().maxCount(1));

    public static final Item CRT_SCREEN =
            new Item(new FabricItemSettings().maxCount(1));

    public static final Item WALLTV =
            new Item(new FabricItemSettings().maxCount(1));

    public static final Item KEYBOARD =
            new Item(new FabricItemSettings().maxCount(1));

    public static final Item MOUSE =
            new Item(new FabricItemSettings().maxCount(1));

    public static final Item MOUSE_PAD =
            new Item(new FabricItemSettings().maxCount(1));

    public static final Item PC_CASE =
            new Item(new FabricItemSettings().maxCount(1));

    public static final Item PC_CASE_SIDEPANEL =
            new Item(new FabricItemSettings().maxCount(1));

    // -------------------------------------------------------------------------
    // Components (maxCount = 64)
    // -------------------------------------------------------------------------

    public static final Item MOTHERBOARD =
            new Item(new FabricItemSettings().maxCount(64));

    public static final Item MOTHERBOARD64 =
            new Item(new FabricItemSettings().maxCount(64));

    public static final Item RAM_64M =
            new Item(new FabricItemSettings().maxCount(64));

    public static final Item RAM_256M =
            new Item(new FabricItemSettings().maxCount(64));

    public static final Item RAM_1G =
            new Item(new FabricItemSettings().maxCount(64));

    public static final Item RAM_2G =
            new Item(new FabricItemSettings().maxCount(64));

    public static final Item RAM_4G =
            new Item(new FabricItemSettings().maxCount(64));

    public static final Item CPU2 =
            new Item(new FabricItemSettings().maxCount(64));

    public static final Item CPU4 =
            new Item(new FabricItemSettings().maxCount(64));

    public static final Item CPU6 =
            new Item(new FabricItemSettings().maxCount(64));

    public static final Item GPU =
            new Item(new FabricItemSettings().maxCount(64));

    public static final Item HARDDRIVE =
            new Item(new FabricItemSettings().maxCount(64));

    // -------------------------------------------------------------------------
    // Cosmetics (maxCount = 1)
    // -------------------------------------------------------------------------

    public static final Item PC_CASE_NO_PANEL =
            new Item(new FabricItemSettings().maxCount(1));

    public static final Item PC_CASE_ONLY_PANEL =
            new Item(new FabricItemSettings().maxCount(1));

    public static final Item PC_CASE_GLASS_PANEL =
            new Item(new FabricItemSettings().maxCount(1));

    public static final Item TABLET =
            new Item(new FabricItemSettings().maxCount(1));

    public static final Item PACKAGE =
            new Item(new FabricItemSettings().maxCount(1));

    // -------------------------------------------------------------------------
    // Catalogue accessors
    // -------------------------------------------------------------------------

    /** Returns an unmodifiable list of all peripheral items in catalogue order. */
    public static List<Item> peripherals() {
        return List.of(
                FLATSCREEN,
                CRT_SCREEN,
                WALLTV,
                KEYBOARD,
                MOUSE,
                MOUSE_PAD,
                PC_CASE,
                PC_CASE_SIDEPANEL
        );
    }

    /** Returns an unmodifiable list of all component items in catalogue order. */
    public static List<Item> components() {
        return List.of(
                MOTHERBOARD,
                MOTHERBOARD64,
                RAM_64M,
                RAM_256M,
                RAM_1G,
                RAM_2G,
                RAM_4G,
                CPU2,
                CPU4,
                CPU6,
                GPU,
                HARDDRIVE
        );
    }

    /** Returns an unmodifiable list of all cosmetic items in catalogue order. */
    public static List<Item> cosmetics() {
        return List.of(
                PC_CASE_NO_PANEL,
                PC_CASE_ONLY_PANEL,
                PC_CASE_GLASS_PANEL,
                TABLET,
                PACKAGE
        );
    }

    // -------------------------------------------------------------------------
    // Registration
    // -------------------------------------------------------------------------

    /**
     * Registers every item in the catalogue with the Minecraft item registry
     * under the {@code vmcalpha} namespace.
     *
     * <p>Must be called from {@code VmcAlpha.onInitialize()} before any code
     * that looks up items by identifier.
     */
    public static void register() {
        // Peripherals
        Registry.register(Registries.ITEM, new Identifier("vmcalpha", "flatscreen"),         FLATSCREEN);
        Registry.register(Registries.ITEM, new Identifier("vmcalpha", "crt_screen"),         CRT_SCREEN);
        Registry.register(Registries.ITEM, new Identifier("vmcalpha", "walltv"),             WALLTV);
        Registry.register(Registries.ITEM, new Identifier("vmcalpha", "keyboard"),           KEYBOARD);
        Registry.register(Registries.ITEM, new Identifier("vmcalpha", "mouse"),              MOUSE);
        Registry.register(Registries.ITEM, new Identifier("vmcalpha", "mouse_pad"),          MOUSE_PAD);
        Registry.register(Registries.ITEM, new Identifier("vmcalpha", "pc_case"),            PC_CASE);
        Registry.register(Registries.ITEM, new Identifier("vmcalpha", "pc_case_sidepanel"),  PC_CASE_SIDEPANEL);

        // Components
        Registry.register(Registries.ITEM, new Identifier("vmcalpha", "motherboard"),        MOTHERBOARD);
        Registry.register(Registries.ITEM, new Identifier("vmcalpha", "motherboard64"),      MOTHERBOARD64);
        Registry.register(Registries.ITEM, new Identifier("vmcalpha", "ram_64m"),            RAM_64M);
        Registry.register(Registries.ITEM, new Identifier("vmcalpha", "ram_256m"),           RAM_256M);
        Registry.register(Registries.ITEM, new Identifier("vmcalpha", "ram_1g"),             RAM_1G);
        Registry.register(Registries.ITEM, new Identifier("vmcalpha", "ram_2g"),             RAM_2G);
        Registry.register(Registries.ITEM, new Identifier("vmcalpha", "ram_4g"),             RAM_4G);
        Registry.register(Registries.ITEM, new Identifier("vmcalpha", "cpu2"),               CPU2);
        Registry.register(Registries.ITEM, new Identifier("vmcalpha", "cpu4"),               CPU4);
        Registry.register(Registries.ITEM, new Identifier("vmcalpha", "cpu6"),               CPU6);
        Registry.register(Registries.ITEM, new Identifier("vmcalpha", "gpu"),                GPU);
        Registry.register(Registries.ITEM, new Identifier("vmcalpha", "harddrive"),          HARDDRIVE);

        // Cosmetics
        Registry.register(Registries.ITEM, new Identifier("vmcalpha", "pc_case_no_panel"),   PC_CASE_NO_PANEL);
        Registry.register(Registries.ITEM, new Identifier("vmcalpha", "pc_case_only_panel"), PC_CASE_ONLY_PANEL);
        Registry.register(Registries.ITEM, new Identifier("vmcalpha", "pc_case_glass_panel"),PC_CASE_GLASS_PANEL);
        Registry.register(Registries.ITEM, new Identifier("vmcalpha", "tablet"),             TABLET);
        Registry.register(Registries.ITEM, new Identifier("vmcalpha", "package"),            PACKAGE);
    }

    // Prevent instantiation
    private ModItems() {}
}
