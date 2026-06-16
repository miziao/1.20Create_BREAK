package com.mizi.create_break.recipe.goety.ritual;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Queue;
import java.util.Set;

public final class GoetyRitualLinks {
    public static final String MOD_ID = "goety";
    public static final ResourceLocation DARK_ALTAR_ID = id("goety", "dark_altar");
    public static final List<String> KNOWN_CRAFT_TYPES = GoetyRitualLinkUnlocks.KNOWN_CRAFT_TYPES;

    private static final int MAX_LINK_SCAN = 512;

    private GoetyRitualLinks() {
    }

    public static boolean isDarkAltar(BlockState state) {
        return DARK_ALTAR_ID.equals(ForgeRegistries.BLOCKS.getKey(state.getBlock()));
    }

    public static Set<String> scanSupportedTypes(Level level, BlockPos altarPos) {
        Set<String> supportedTypes = new LinkedHashSet<>();

        for (LinkedRitualUnlock unlock : scanSupportedUnlocks(level, altarPos)) {
            supportedTypes.add(unlock.craftType());
        }

        return supportedTypes;
    }

    public static List<LinkedRitualUnlock> scanSupportedUnlocks(Level level, BlockPos altarPos) {
        Queue<BlockPos> queue = new ArrayDeque<>();
        Set<BlockPos> visited = new LinkedHashSet<>();
        Map<String, LinkedRitualUnlock> supportedUnlocks = new LinkedHashMap<>();

        visited.add(altarPos);

        for (Direction direction : Direction.values()) {
            queue.add(altarPos.relative(direction));
        }

        while (!queue.isEmpty() && visited.size() < MAX_LINK_SCAN) {
            BlockPos pos = queue.remove();

            if (!visited.add(pos)) {
                continue;
            }

            BlockState state = level.getBlockState(pos);
            Set<String> blockTypes = getLinkedBlockCraftTypes(level, pos, state);
            if (blockTypes.isEmpty()) {
                continue;
            }

            for (String craftType : blockTypes) {
                supportedUnlocks.putIfAbsent(craftType, new LinkedRitualUnlock(craftType, state));
            }

            for (Direction direction : Direction.values()) {
                BlockPos nextPos = pos.relative(direction);

                if (!visited.contains(nextPos)) {
                    queue.add(nextPos);
                }
            }
        }

        return new ArrayList<>(supportedUnlocks.values());
    }

    public static String normalizeCraftType(String craftType) {
        if (craftType == null) {
            return "";
        }

        String normalized = craftType.trim().toLowerCase(Locale.ROOT);
        int namespaceSeparator = normalized.indexOf(':');
        if (namespaceSeparator >= 0 && namespaceSeparator + 1 < normalized.length()) {
            normalized = normalized.substring(namespaceSeparator + 1);
        }

        return normalized;
    }

    public static ResourceLocation categoryId(String craftType) {
        String normalized = normalizeCraftType(craftType);
        return normalized.isEmpty()
                ? id("goety", "ritual")
                : id("goety", "ritual_" + normalized);
    }

    public static boolean isRitualCategory(ResourceLocation categoryId) {
        return "goety".equals(categoryId.getNamespace())
                && (categoryId.getPath().equals("ritual")
                || categoryId.getPath().startsWith("ritual_"));
    }

    public static String craftTypeFromCategory(ResourceLocation categoryId) {
        if (!isRitualCategory(categoryId)) {
            return "";
        }

        String path = categoryId.getPath();
        return path.equals("ritual") ? "" : normalizeCraftType(path.substring("ritual_".length()));
    }

    public static Component categoryName(ResourceLocation categoryId) {
        String craftType = craftTypeFromCategory(categoryId);
        if (craftType.isEmpty()) {
            return Component.translatable("goety.jei.ritual");
        }

        return Component.translatable("jei.goety.craftType." + craftType);
    }

    private static Set<String> getLinkedBlockCraftTypes(Level level, BlockPos pos, BlockState state) {
        return GoetyRitualLinkUnlocks.craftTypesFor(state);
    }

    private static ResourceLocation id(String namespace, String path) {
        return Objects.requireNonNull(ResourceLocation.tryBuild(namespace, path));
    }

    public record LinkedRitualUnlock(String craftType, BlockState blockState) {
        public LinkedRitualUnlock {
            craftType = normalizeCraftType(craftType);
        }
    }
}
