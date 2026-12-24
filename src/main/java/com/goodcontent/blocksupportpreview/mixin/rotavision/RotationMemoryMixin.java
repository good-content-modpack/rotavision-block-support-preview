package com.goodcontent.blocksupportpreview.mixin.rotavision;

import com.goodcontent.blocksupportpreview.placementpreview.RotationMemory;
import net.minecraft.world.item.Item;
import net.minecraftforge.event.TickEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Capture the native index before its item-change reset, restore through its own packet. */
@Mixin(targets = "net.sharpesthead.rotavision.ClientEvents$ClientForgeEvents", remap = false)
public abstract class RotationMemoryMixin {
    @Shadow(remap = false) private static Item lastItem;
    @Shadow(remap = false) public static int rotationIndex;
    private static RotationMemory.Snapshot block_support_preview$pending;

    @Inject(method = "onClientTick(Lnet/minecraftforge/event/TickEvent$ClientTickEvent;)V",
            at = @At("HEAD"), require = 1, remap = false)
    private static void block_support_preview$beforeRotationTick(TickEvent.ClientTickEvent event, CallbackInfo callback) {
        if (event.phase == TickEvent.Phase.END)
            block_support_preview$pending = RotationMemory.before(lastItem, rotationIndex);
    }

    @Inject(method = "onClientTick(Lnet/minecraftforge/event/TickEvent$ClientTickEvent;)V",
            at = @At("TAIL"), require = 1, remap = false)
    private static void block_support_preview$afterRotationTick(TickEvent.ClientTickEvent event, CallbackInfo callback) {
        if (event.phase != TickEvent.Phase.END) return;
        rotationIndex = RotationMemory.after(block_support_preview$pending, rotationIndex);
        block_support_preview$pending = null;
    }
}
