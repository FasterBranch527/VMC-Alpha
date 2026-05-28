package com.vmcalpha.item;

import com.vmcalpha.entity.PeripheralEntity;
import com.vmcalpha.util.PlacementRaycaster;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

/**
 * A generic right-click-to-place item that spawns a {@link PeripheralEntity} at the
 * raycast hit position when used in the main hand on the server side.
 *
 * <p>Satisfies Requirements 7.1–7.8:
 * <ul>
 *   <li>7.1 – delegates the raycast to {@link PlacementRaycaster} with distance 5.0</li>
 *   <li>7.2 – MISS hit returns PASS without spawning or consuming</li>
 *   <li>7.3 – BLOCK/ENTITY hit spawns the bound entity type at the hit position</li>
 *   <li>7.4 – sets LookAt and Owner on the spawned entity</li>
 *   <li>7.5 – decrements the held stack by 1 in survival/adventure</li>
 *   <li>7.6 – leaves the stack unchanged in creative mode</li>
 *   <li>7.7 – client-side use returns SUCCESS for the swing animation</li>
 *   <li>7.8 – off-hand use returns PASS immediately</li>
 * </ul>
 */
public class PlaceableItem extends Item {

    private final EntityType<? extends PeripheralEntity> entityType;

    public PlaceableItem(Settings settings, EntityType<? extends PeripheralEntity> entityType) {
        super(settings);
        this.entityType = entityType;
    }

    @Override
    public TypedActionResult<ItemStack> use(World world, PlayerEntity player, Hand hand) {
        // Requirement 7.8 – off-hand is a no-op
        if (hand != Hand.MAIN_HAND) {
            return TypedActionResult.pass(player.getStackInHand(hand));
        }

        // Requirement 7.7 – client side returns SUCCESS so the swing animation plays
        if (world.isClient) {
            return TypedActionResult.success(player.getStackInHand(hand));
        }

        // Server side: raycast and spawn
        HitResult hit = PlacementRaycaster.raycast(player, 5.0);

        // Requirement 7.2 – MISS: no spawn, no consume
        if (hit.getType() == HitResult.Type.MISS) {
            return TypedActionResult.pass(player.getStackInHand(hand));
        }

        Vec3d pos = hit.getPos();

        // Spawn-failure path: entityType.create may return null
        PeripheralEntity entity = entityType.create(world);
        if (entity == null) {
            return TypedActionResult.pass(player.getStackInHand(hand));
        }

        // Requirement 7.3 – position the entity at the hit position
        entity.refreshPositionAndAngles(pos.x, pos.y, pos.z, player.getYaw(), 0f);

        // Requirement 7.4 – record where the player was looking and who placed it
        entity.setLookAt(pos);
        entity.setOwner(player.getUuid());

        world.spawnEntity(entity);

        // Requirements 7.5 / 7.6 – decrement only outside creative mode
        ItemStack stack = player.getStackInHand(hand);
        if (!player.getAbilities().creativeMode) {
            stack.decrement(1);
        }

        return TypedActionResult.consume(stack);
    }
}
