package com.vmcalpha.entity;

import com.vmcalpha.registry.ModItems;
import net.minecraft.entity.EntityType;
import net.minecraft.item.Item;
import net.minecraft.world.World;

public class KeyboardEntity extends PeripheralEntity {

    public KeyboardEntity(EntityType<? extends PeripheralEntity> type, World world) {
        super(type, world);
    }

    @Override
    public Item asItem() {
        return ModItems.KEYBOARD;
    }
}
