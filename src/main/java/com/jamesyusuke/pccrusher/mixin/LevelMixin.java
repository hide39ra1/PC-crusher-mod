package com.jamesyusuke.pccrusher.mixin;

import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.dimension.BuiltinDimensionTypes;
import net.minecraft.world.level.dimension.DimensionType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

@Mixin(Level.class)
abstract class LevelMixin implements LevelAccessor {
    @Shadow
    public abstract ResourceKey<Level> dimension();

    @Shadow
    public abstract Holder<DimensionType> dimensionTypeRegistration();

    @Override
    public int getMaxBuildHeight() {
        int maxBuildHeight = LevelAccessor.super.getMaxBuildHeight();
        int logicalTop = getMinBuildHeight() + dimensionType().logicalHeight();

        // Keep the section at Y=512 allocated while excluding the unused space above it.
        if (dimension() == Level.OVERWORLD && dimensionTypeRegistration().is(BuiltinDimensionTypes.OVERWORLD)
                && maxBuildHeight == 528 && logicalTop == 513) {
            return logicalTop;
        }

        return maxBuildHeight;
    }
}
