package gtnhtweaks.mixins.early.hands;

import net.minecraft.entity.player.EntityPlayer;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** The ticks of item use, left out of the frame while the hands module draws eating and drinking itself. */
@Mixin(EntityPlayer.class)
public interface AccessorEntityPlayer_Hands {

    @Accessor("itemInUseCount")
    int gtnhtweaks$getItemInUseCount();

    @Accessor("itemInUseCount")
    void gtnhtweaks$setItemInUseCount(int count);
}
