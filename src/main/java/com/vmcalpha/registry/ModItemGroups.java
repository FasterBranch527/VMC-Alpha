package com.vmcalpha.registry;

import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.minecraft.item.ItemGroup;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

/**
 * Registers the three VMC Alpha creative-tab item groups and populates them
 * with items from {@link ModItems}.
 *
 * <p>Call order in {@code VmcAlpha.onInitialize}:
 * <ol>
 *   <li>{@link #register()} — creates and registers the three {@link ItemGroup}s.</li>
 *   <li>{@link #populate()} — wires items into each group via {@link ItemGroupEvents}.</li>
 * </ol>
 */
public final class ModItemGroups {

    // -------------------------------------------------------------------------
    // Registry keys
    // -------------------------------------------------------------------------

    /** Key for the {@code vmcalpha:parts} group (Component items). */
    public static final RegistryKey<ItemGroup> PARTS =
            RegistryKey.of(Registries.ITEM_GROUP.getKey(), new Identifier("vmcalpha", "parts"));

    /** Key for the {@code vmcalpha:peripherals} group (Peripheral items). */
    public static final RegistryKey<ItemGroup> PERIPHERALS =
            RegistryKey.of(Registries.ITEM_GROUP.getKey(), new Identifier("vmcalpha", "peripherals"));

    /** Key for the {@code vmcalpha:others} group (Cosmetic items). */
    public static final RegistryKey<ItemGroup> OTHERS =
            RegistryKey.of(Registries.ITEM_GROUP.getKey(), new Identifier("vmcalpha", "others"));

    // -------------------------------------------------------------------------
    // Registration
    // -------------------------------------------------------------------------

    /**
     * Registers the three item groups with the Minecraft item-group registry.
     *
     * <p>Must be called after {@code ModItems.register()} so that the icon
     * item references are already initialised.
     */
    public static void register() {
        Registry.register(
                Registries.ITEM_GROUP,
                PARTS.getValue(),
                FabricItemGroup.builder()
                        .displayName(Text.translatable("itemGroup.vmcalpha.parts"))
                        .icon(() -> new ItemStack(ModItems.MOTHERBOARD))
                        .build());

        Registry.register(
                Registries.ITEM_GROUP,
                PERIPHERALS.getValue(),
                FabricItemGroup.builder()
                        .displayName(Text.translatable("itemGroup.vmcalpha.peripherals"))
                        .icon(() -> new ItemStack(ModItems.FLATSCREEN))
                        .build());

        Registry.register(
                Registries.ITEM_GROUP,
                OTHERS.getValue(),
                FabricItemGroup.builder()
                        .displayName(Text.translatable("itemGroup.vmcalpha.others"))
                        .icon(() -> new ItemStack(ModItems.PACKAGE))
                        .build());
    }

    // -------------------------------------------------------------------------
    // Population
    // -------------------------------------------------------------------------

    /**
     * Registers {@link ItemGroupEvents} listeners that add items to each group.
     *
     * <p>Must be called after {@link #register()} so the groups exist in the
     * registry before the events fire.
     */
    public static void populate() {
        ItemGroupEvents.modifyEntriesEvent(PARTS)
                .register(entries -> ModItems.components().forEach(entries::add));

        ItemGroupEvents.modifyEntriesEvent(PERIPHERALS)
                .register(entries -> ModItems.peripherals().forEach(entries::add));

        ItemGroupEvents.modifyEntriesEvent(OTHERS)
                .register(entries -> ModItems.cosmetics().forEach(entries::add));
    }

    // Prevent instantiation
    private ModItemGroups() {}
}
