package com.vmcalpha.entity;

import com.vmcalpha.VmcAlpha;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.data.TrackedData;
import net.minecraft.entity.data.TrackedDataHandlerRegistry;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

import java.util.UUID;

public abstract class PeripheralEntity extends Entity {

    private static final TrackedData<Float>  LOOK_AT_X = DataTracker.registerData(PeripheralEntity.class, TrackedDataHandlerRegistry.FLOAT);
    private static final TrackedData<Float>  LOOK_AT_Y = DataTracker.registerData(PeripheralEntity.class, TrackedDataHandlerRegistry.FLOAT);
    private static final TrackedData<Float>  LOOK_AT_Z = DataTracker.registerData(PeripheralEntity.class, TrackedDataHandlerRegistry.FLOAT);
    private static final TrackedData<String> OWNER     = DataTracker.registerData(PeripheralEntity.class, TrackedDataHandlerRegistry.STRING);

    public PeripheralEntity(EntityType<?> type, World world) {
        super(type, world);
    }

    @Override
    protected void initDataTracker() {
        dataTracker.startTracking(LOOK_AT_X, 0f);
        dataTracker.startTracking(LOOK_AT_Y, 0f);
        dataTracker.startTracking(LOOK_AT_Z, 0f);
        dataTracker.startTracking(OWNER, "");
    }

    public Vec3d getLookAt() {
        return new Vec3d(dataTracker.get(LOOK_AT_X), dataTracker.get(LOOK_AT_Y), dataTracker.get(LOOK_AT_Z));
    }

    public void setLookAt(Vec3d v) {
        dataTracker.set(LOOK_AT_X, (float) v.x);
        dataTracker.set(LOOK_AT_Y, (float) v.y);
        dataTracker.set(LOOK_AT_Z, (float) v.z);
    }

    public UUID getOwner() {
        String s = dataTracker.get(OWNER);
        return s.isEmpty() ? null : UUID.fromString(s);
    }

    public void setOwner(UUID id) {
        dataTracker.set(OWNER, id == null ? "" : id.toString());
    }

    @Override
    public boolean isCollidable() {
        return true;
    }

    @Override
    public boolean canHit() {
        return true;
    }

    @Override
    public boolean damage(DamageSource src, float amount) {
        return false;
    }

    @Override
    protected void readCustomDataFromNbt(NbtCompound nbt) {
        dataTracker.set(LOOK_AT_X, nbt.getFloat("LookAtX"));
        dataTracker.set(LOOK_AT_Y, nbt.getFloat("LookAtY"));
        dataTracker.set(LOOK_AT_Z, nbt.getFloat("LookAtZ"));
        dataTracker.set(OWNER,     nbt.getString("Owner"));
    }

    @Override
    protected void writeCustomDataToNbt(NbtCompound nbt) {
        nbt.putFloat("LookAtX", dataTracker.get(LOOK_AT_X));
        nbt.putFloat("LookAtY", dataTracker.get(LOOK_AT_Y));
        nbt.putFloat("LookAtZ", dataTracker.get(LOOK_AT_Z));
        nbt.putString("Owner",   dataTracker.get(OWNER));
    }

    /** Item to drop when the entity is picked up. Subclasses provide. */
    public abstract Item asItem();

    @Override
    public ActionResult interact(PlayerEntity player, Hand hand) {
        if (!player.isSneaking()) return ActionResult.PASS;
        if (!getWorld().isClient) {
            try {
                ItemStack stack = new ItemStack(asItem(), 1);
                getWorld().spawnEntity(new ItemEntity(getWorld(), getX(), getY(), getZ(), stack));
            } catch (NullPointerException e) {
                VmcAlpha.LOGGER.error("PeripheralEntity.asItem() returned null for {}", this, e);
            }
            discard();
        }
        return ActionResult.SUCCESS;
    }
}
