package com.vmcalpha.item;

import com.vmcalpha.registry.ModItems;
import net.jqwik.api.Arbitraries;
import net.jqwik.api.Arbitrary;
import net.jqwik.api.ForAll;
import net.jqwik.api.From;
import net.jqwik.api.Property;
import net.jqwik.api.Provide;
import net.minecraft.item.Item;
import org.junit.jupiter.api.Assertions;

import java.util.ArrayList;
import java.util.List;

/**
 * Property 5: Component and cosmetic items have no custom behaviour.
 *
 * Validates: Requirements 4.1, 4.2, 4.3
 */
public class ComponentCosmeticPlainnessTest {

    @Provide
    Arbitrary<Item> componentAndCosmeticItems() {
        List<Item> items = new ArrayList<>();
        items.addAll(ModItems.components());
        items.addAll(ModItems.cosmetics());
        return Arbitraries.of(items);
    }

    // Feature: vmc-alpha-base, Property 5: Component and cosmetic items have no custom behaviour
    @Property(tries = 100)
    void componentAndCosmeticItemsAreVanillaItems(@ForAll @From("componentAndCosmeticItems") Item item) {
        Assertions.assertEquals(
                Item.class,
                item.getClass(),
                "Expected item to be exactly net.minecraft.item.Item (no subclass), but was: "
                        + item.getClass().getName()
        );
    }
}
