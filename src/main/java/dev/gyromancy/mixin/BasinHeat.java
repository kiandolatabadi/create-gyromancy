package dev.gyromancy.mixin;

import com.simibubi.create.content.processing.basin.BasinBlockEntity;
import com.simibubi.create.content.processing.burner.BlazeBurnerBlock.HeatLevel;
import dev.gyromancy.block.PylonBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Basins feel the heat of a pylon a few blocks away. Without this, everything else still works. */
@Mixin(value = BasinBlockEntity.class, remap = false)
abstract class BasinHeat {
    @Inject(method = "getHeatLevel", at = @At("RETURN"), cancellable = true, require = 0)
    private void gyromancy$warm(CallbackInfoReturnable<HeatLevel> info) {
        BlockEntity basin = (BlockEntity) (Object) this;
        HeatLevel near = PylonBlockEntity.heatNear(basin.getLevel(), basin.getBlockPos());
        if (near != HeatLevel.NONE && near.isAtLeast(info.getReturnValue()))
            info.setReturnValue(near);
    }
}
