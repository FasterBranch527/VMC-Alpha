package com.vmcalpha.item;

import com.vmcalpha.util.PlacementRaycaster;
import net.jqwik.api.Arbitraries;
import net.jqwik.api.Arbitrary;
import net.jqwik.api.Combinators;
import net.jqwik.api.ForAll;
import net.jqwik.api.From;
import net.jqwik.api.Property;
import net.jqwik.api.Provide;
import net.minecraft.entity.Entity;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;
import net.minecraft.world.World;
import org.junit.jupiter.api.Assertions;
import org.mockito.ArgumentCaptor;
import org.mockito.Mockito;

/**
 * Property 8: Placement raycast geometry.
 *
 * <p>Validates: Requirements 7.1
 *
 * <p>This test runs WITHOUT a live Minecraft server. It uses the testable overload
 * {@link PlacementRaycaster#raycast(Vec3d, Vec3d, double, World, Entity)} and mocks
 * {@link World} via Mockito to capture the {@link RaycastContext} that is constructed
 * internally, then asserts the geometry invariants.
 */
public class PlaceableItemRaycastTest {

    /**
     * Provides arbitrary eye positions: each coordinate is a double in [-1000, 1000].
     */
    @Provide
    Arbitrary<Vec3d> eyePositions() {
        Arbitrary<Double> coord = Arbitraries.doubles().between(-1000.0, 1000.0);
        return Combinators.combine(coord, coord, coord).as(Vec3d::new);
    }

    /**
     * Provides non-zero look vectors: each coordinate is a double in [-10, 10],
     * filtered so the vector is not the zero vector.
     */
    @Provide
    Arbitrary<Vec3d> lookVectors() {
        Arbitrary<Double> coord = Arbitraries.doubles().between(-10.0, 10.0);
        return Combinators.combine(coord, coord, coord)
                .as(Vec3d::new)
                .filter(v -> v.x != 0.0 || v.y != 0.0 || v.z != 0.0);
    }

    // Feature: vmc-alpha-base, Property 8: Placement raycast geometry
    @Property(tries = 100)
    void raycastContextHasCorrectGeometry(
            @ForAll @From("eyePositions") Vec3d eye,
            @ForAll @From("lookVectors") Vec3d look) {

        // Arrange: mock World with deep stubs so world.raycast(...) can be called
        World mockWorld = Mockito.mock(World.class, Mockito.RETURNS_DEEP_STUBS);

        // Provide a stub BlockHitResult so world.raycast() returns a valid value
        BlockHitResult stubHit = new BlockHitResult(Vec3d.ZERO, Direction.UP, BlockPos.ORIGIN, false);
        ArgumentCaptor<RaycastContext> captor = ArgumentCaptor.forClass(RaycastContext.class);
        Mockito.when(mockWorld.raycast(Mockito.any(RaycastContext.class))).thenReturn(stubHit);

        // Act: invoke the testable overload with distance 5.0
        PlacementRaycaster.raycast(eye, look, 5.0, mockWorld, null);

        // Capture the RaycastContext that was passed to world.raycast(...)
        Mockito.verify(mockWorld).raycast(captor.capture());
        RaycastContext ctx = captor.getValue();

        // Assert 1: start == eye
        Assertions.assertEquals(eye.x, ctx.start.x, 1e-9,
                "RaycastContext start.x should equal eye.x");
        Assertions.assertEquals(eye.y, ctx.start.y, 1e-9,
                "RaycastContext start.y should equal eye.y");
        Assertions.assertEquals(eye.z, ctx.start.z, 1e-9,
                "RaycastContext start.z should equal eye.z");

        // Assert 2: end == eye.add(look.normalize().multiply(5.0))
        Vec3d expectedEnd = eye.add(look.normalize().multiply(5.0));
        Assertions.assertEquals(expectedEnd.x, ctx.end.x, 1e-9,
                "RaycastContext end.x should equal eye + look.normalize() * 5.0 (x)");
        Assertions.assertEquals(expectedEnd.y, ctx.end.y, 1e-9,
                "RaycastContext end.y should equal eye + look.normalize() * 5.0 (y)");
        Assertions.assertEquals(expectedEnd.z, ctx.end.z, 1e-9,
                "RaycastContext end.z should equal eye + look.normalize() * 5.0 (z)");

        // Assert 3: ShapeType == OUTLINE
        Assertions.assertEquals(RaycastContext.ShapeType.OUTLINE, ctx.getShapeType(),
                "RaycastContext ShapeType should be OUTLINE");

        // Assert 4: FluidHandling == NONE
        Assertions.assertEquals(RaycastContext.FluidHandling.NONE, ctx.getFluidHandling(),
                "RaycastContext FluidHandling should be NONE");
    }
}
