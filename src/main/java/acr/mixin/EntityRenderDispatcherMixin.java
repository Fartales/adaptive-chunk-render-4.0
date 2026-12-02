package acr.mixin;

import acr.AcrMod;
import acr.Config;
import net.minecraft.client.render.Frustum;
import net.minecraft.client.render.entity.EntityRenderDispatcher;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Entity LOD: tightens the render distance of *small, non-player* entities only as the
 * stabilizer escalates. Level 0 = vanilla behaviour. VERIFY the descriptor against your
 * mappings (Yarn 1.21.1+build.3): shouldRender(Entity, Frustum, double, double, double).
 */
@Mixin(EntityRenderDispatcher.class)
public class EntityRenderDispatcherMixin {
    @Inject(method = "shouldRender", at = @At("HEAD"), cancellable = true)
    private void acr$lod(Entity e, Frustum f, double cx, double cy, double cz, CallbackInfoReturnable<Boolean> cir) {
        if (!Config.entityLod || AcrMod.STAB.level() == 0 || e instanceof PlayerEntity) return;
        if (e.getWidth() * e.getHeight() > 2.0f) return;           // keep big mobs/vehicles
        double lim = 64.0 * AcrMod.STAB.distanceScale();
        if (e.squaredDistanceTo(cx, cy, cz) > lim * lim) cir.setReturnValue(false);
    }
}
