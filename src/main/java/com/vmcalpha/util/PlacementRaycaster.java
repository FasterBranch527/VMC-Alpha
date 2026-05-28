package com.vmcalpha.util;

import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;
import net.minecraft.world.World;

/**
 * Pure raycast helper for peripheral placement.
 *
 * <p>The primary entry point reads the eye position and look vector directly from a
 * {@link LivingEntity}. A testable overload accepts explicit parameters so unit tests
 * can exercise the geometry without a live {@link World}.
 */
public final class PlacementRaycaster {

    private PlacementRaycaster() {}

    /**
     * Performs a block-outline raycast from the given living entity's camera position
     * along its look vector for the specified distance.
     *
     * @param source   the entity whose eye position and look vector are used
     * @param distance maximum raycast distance in blocks
     * @return the {@link HitResult} from the world raycast
     */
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

    /**
     * Testable overload. Precondition: {@code look} must be a non-zero vector.
     *
     * <p>Constructs a {@link RaycastContext} with {@link RaycastContext.ShapeType#OUTLINE}
     * and {@link RaycastContext.FluidHandling#NONE}, where the end point is
     * {@code eye.add(look.normalize().multiply(distance))}.
     *
     * @param eye      the ray origin (eye position)
     * @param look     the look direction; must not be a zero vector
     * @param distance maximum raycast distance in blocks
     * @param world    the world to raycast in
     * @param exclude  the entity to exclude from the raycast (typically the placing player)
     * @return the {@link HitResult} from the world raycast
     */
    public static HitResult raycast(Vec3d eye, Vec3d look, double distance, World world, Entity exclude) {
        Vec3d end = eye.add(look.normalize().multiply(distance));
        RaycastContext ctx = new RaycastContext(
            eye, end,
            RaycastContext.ShapeType.OUTLINE,
            RaycastContext.FluidHandling.NONE,
            exclude);
        return world.raycast(ctx);
    }
}
