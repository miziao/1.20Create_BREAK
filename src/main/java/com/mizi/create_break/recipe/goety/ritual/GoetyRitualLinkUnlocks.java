package com.mizi.create_break.recipe.goety.ritual;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

public final class GoetyRitualLinkUnlocks {
    public static final String ANIMATION = "animation";
    public static final String NECROTURGY = "necroturgy";
    public static final String FORGE = "forge";
    public static final String GEOTURGY = "geoturgy";
    public static final String MAGIC = "magic";
    public static final String SABBATH = "sabbath";
    public static final String ADEPT_NETHER = "adept_nether";
    public static final String EXPERT_NETHER = "expert_nether";
    public static final String END = "end";
    public static final String FROST = "frost";
    public static final String SKY = "sky";
    public static final String STORM = "storm";
    public static final String DEEP = "deep";
    public static final String OVERGROWN = "overgrown";
    public static final String DIVINATION = "divination";

    public static final List<String> KNOWN_CRAFT_TYPES = List.of(
            ANIMATION,
            NECROTURGY,
            FORGE,
            GEOTURGY,
            MAGIC,
            SABBATH,
            ADEPT_NETHER,
            EXPERT_NETHER,
            END,
            FROST,
            SKY,
            STORM,
            DEEP,
            OVERGROWN,
            DIVINATION
    );

    private static final Map<ResourceLocation, Set<String>> BLOCK_UNLOCKS = createBlockUnlocks();

    private GoetyRitualLinkUnlocks() {
    }

    public static Set<String> craftTypesFor(BlockState state) {
        ResourceLocation blockId = ForgeRegistries.BLOCKS.getKey(state.getBlock());
        Set<String> craftTypes = BLOCK_UNLOCKS.get(blockId);

        return craftTypes == null ? Set.of() : craftTypes;
    }

    public static boolean isUnlockBlock(BlockState state) {
        return !craftTypesFor(state).isEmpty();
    }

    public static Map<ResourceLocation, Set<String>> blockUnlocks() {
        return BLOCK_UNLOCKS;
    }

    private static Map<ResourceLocation, Set<String>> createBlockUnlocks() {
        Map<ResourceLocation, Set<String>> unlocks = new LinkedHashMap<>();

        add(unlocks, id("minecraft", "enchanting_table"), MAGIC);
        add(unlocks, id("goety", "freezing_lamp"), FROST);
        add(unlocks, id("minecraft", "prismarine_bricks"), DEEP);
        add(unlocks, id("minecraft", "jungle_leaves"), OVERGROWN);
        add(unlocks, id("minecraft", "skeleton_skull"), DIVINATION);
        add(unlocks, id("minecraft", "carved_pumpkin"), ANIMATION);
        add(unlocks, id("minecraft", "anvil"), FORGE);
        add(unlocks, id("minecraft", "smithing_table"), FORGE);
        add(unlocks, id("minecraft", "amethyst_block"), GEOTURGY);
        add(unlocks, id("minecraft", "sculk"), NECROTURGY);
        add(unlocks, id("goety", "marble"), SKY);
        add(unlocks, id("minecraft", "lightning_rod"), STORM);
        add(unlocks, id("minecraft", "crying_obsidian"), SABBATH);
        add(unlocks, id("goety", "void_block"), END);
        add(unlocks, id("minecraft", "blackstone"), ADEPT_NETHER);
        add(unlocks, id("minecraft", "nether_bricks"), EXPERT_NETHER);

        return Collections.unmodifiableMap(unlocks);
    }

    private static void add(Map<ResourceLocation, Set<String>> unlocks, ResourceLocation blockId, String... craftTypes) {
        LinkedHashSet<String> normalizedCraftTypes = new LinkedHashSet<>();

        Arrays.stream(craftTypes)
                .map(GoetyRitualLinks::normalizeCraftType)
                .filter(craftType -> !craftType.isEmpty())
                .forEach(normalizedCraftTypes::add);

        if (!normalizedCraftTypes.isEmpty()) {
            unlocks.put(blockId, Collections.unmodifiableSet(normalizedCraftTypes));
        }
    }

    private static ResourceLocation id(String namespace, String path) {
        return Objects.requireNonNull(ResourceLocation.tryBuild(namespace, path));
    }
}
