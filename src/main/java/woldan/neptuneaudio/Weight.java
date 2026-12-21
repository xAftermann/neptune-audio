/*
 * Neptune Shader
 * woldan wno91x xafterman xaeonn
 * Copyright 2026. All rights reserved.
 */
package woldan.neptuneaudio;

import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.state.BlockState;

/** How heavy something sounds in water, 0 for a feather and 1 for an anvil. */
final class Weight {
    private static final String[] GEAR = {"_sword", "_pickaxe", "_axe", "_shovel", "_hoe", "_spear", "_helmet", "_chestplate",
        "_leggings", "_boots"};
    private static final String[] HEAVY = {"ingot", "raw_", "bucket", "netherite", "mace", "shears", "compass", "clock"};

    private Weight() {
    }

    static float of(Entity entity) {
        if (entity instanceof ItemEntity) {
            return of(((ItemEntity) entity).getItem());
        }
        if (entity instanceof FallingBlockEntity) {
            return Math.min(1.0F, of(((FallingBlockEntity) entity).getBlockState()) + 0.25F);
        }
        // Vehicles and projectiles by name, their classes moved between the versions of the game
        String name = Compat.name(entity);
        if (name.contains("boat") || name.contains("raft") || name.contains("minecart")) {
            return 0.9F;
        }
        if (name.equals("tnt")) {
            return 0.75F;
        }
        if (name.equals("trident")) {
            return 0.6F;
        }
        if (name.contains("fireball") || name.contains("skull") || name.contains("wind_charge")) {
            return 0.5F;
        }
        return name.endsWith("arrow") ? 0.22F : 0.16F;
    }

    private static float of(ItemStack stack) {
        // A full stack is a bit heavier than a single item
        float pile = 0.15F * Num.log2(Math.max(1, stack.getCount())) / 6.0F;
        return Math.min(1.0F, of(stack.getItem()) + pile);
    }

    private static float of(Item item) {
        if (item instanceof BlockItem) {
            return of(((BlockItem) item).getBlock().defaultBlockState());
        }
        // Tools and armor go by name, their classes are not the same in every version of the game
        String name = Compat.name(item);
        for (String part : GEAR) {
            if (name.endsWith(part)) {
                return name.startsWith("wooden_") ? 0.3F : name.startsWith("stone_") ? 0.5F : name.startsWith("leather_") ? 0.25F
                        : name.startsWith("golden_") || name.startsWith("chainmail_") ? 0.6F : 0.7F;
            }
        }
        for (String part : HEAVY) {
            if (name.contains(part)) {
                return 0.6F;
            }
        }
        return 0.2F;
    }

    private static float of(BlockState state) {
        float hardness = state.getDestroySpeed(EmptyBlockGetter.INSTANCE, BlockPos.ZERO);
        if (hardness < 0.0F) {
            return 1.0F;
        }
        if (Compat.needsTool(state)) {
            return 0.65F + 0.35F * Math.min(hardness / 5.0F, 1.0F);
        }
        if (state.is(BlockTags.LEAVES) || state.is(BlockTags.WOOL) || Compat.name(state).endsWith("carpet")) {
            return 0.08F;
        }
        int tool = Compat.tool(state);
        if (tool == Compat.AXE) {
            return 0.15F + 0.17F * Math.min(hardness / 2.0F, 1.0F);
        }
        if (tool == Compat.SHOVEL || tool == Compat.PICKAXE) {
            return 0.55F;
        }
        return 0.08F + 0.2F * Math.min(hardness, 1.0F);
    }
}
