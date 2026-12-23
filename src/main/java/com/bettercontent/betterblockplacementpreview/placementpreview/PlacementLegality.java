package com.bettercontent.betterblockplacementpreview.placementpreview;

import java.lang.reflect.Method;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/** Conservative, read-only rejection of placement forbidden by vanilla or known planting rules.
 *  A false result is NOT a server placement permit; modded callbacks still own admission.
 */
public final class PlacementLegality {
    // Optional pack mods: resolve once, not on every render frame. Match their BlockItem.place
    // hooks using the item's own block, not a rotated or context-substituted preview state.
    private static final Method FORAGE = rule("com.bettercontent.betterbumblezonecrops.WildCropForage",
            "blocksPlanting", ItemStack.class, Block.class);
    private static final Method BUSH = rule("com.bettercontent.betterwildfruittrees.WildBushes",
            "fixedPlant", BlockState.class);

    private PlacementLegality() {}

    private static Method rule(String owner, String name, Class<?>... parameters) {
        try {
            return Class.forName(owner, false, PlacementLegality.class.getClassLoader()).getMethod(name, parameters);
        } catch (ReflectiveOperationException | LinkageError unavailable) {
            return null;
        }
    }

    private static boolean rejects(Method rule, Object... arguments) {
        try {
            return rule != null && Boolean.TRUE.equals(rule.invoke(null, arguments));
        } catch (ReflectiveOperationException | LinkageError unknown) {
            return false;
        }
    }

    static boolean plantingProhibited(ItemStack stack) {
        if (!(stack.getItem() instanceof BlockItem item)) return false;
        Block block = item.getBlock();
        return rejects(FORAGE, stack, block) || rejects(BUSH, block.defaultBlockState());
    }

    public static boolean knownProhibited(Level level, Player player, ItemStack stack,
            BlockPlaceContext context, BlockState proposed) {
        if (proposed == null || level == null || player == null || stack.isEmpty()) return false;
        BlockPos target = context.getClickedPos();
        if (!level.hasChunkAt(target)) return false; // Unknown must not load chunks.
        try {
            return !context.canPlace()
                || !level.mayInteract(player, target)
                || !player.mayUseItemAt(target, context.getClickedFace(), stack)
                || plantingProhibited(stack)
                || !proposed.canSurvive(level, target);
        } catch (RuntimeException | LinkageError unknown) {
            // A modded predicate may be dynamic; fail open rather than making up a ban.
            return false;
        }
    }
}
