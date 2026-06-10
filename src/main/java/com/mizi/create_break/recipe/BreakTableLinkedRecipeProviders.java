package com.mizi.create_break.recipe;

import com.mizi.create_break.recipe.minecraft.brewing.BrewingStandLinkedRecipeProvider;
import com.mizi.create_break.recipe.minecraft.furnace.FurnaceLinkedRecipeProvider;
import com.mojang.logging.LogUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.inventory.TransientCraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.registries.ForgeRegistries;
import org.slf4j.Logger;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Queue;
import java.util.Set;

public final class BreakTableLinkedRecipeProviders {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final String MOD_ID_CREATE = "create";
    private static final String MOD_ID_CREATE_ADDITION = "createaddition";
    private static final String MOD_ID_FARMERS_DELIGHT = "farmersdelight";
    private static final String[] CREATE_PROVIDER_CLASSES = {
            "com.mizi.create_break.recipe.create.millstone.MillstoneLinkedRecipeProvider",
            "com.mizi.create_break.recipe.create.fan.FanProcessingLinkedRecipeProvider",
            "com.mizi.create_break.recipe.create.crushing.CrushingWheelLinkedRecipeProvider",
            "com.mizi.create_break.recipe.create.spout.SpoutLinkedRecipeProvider",
            "com.mizi.create_break.recipe.create.mixer.MechanicalMixerLinkedRecipeProvider",
            "com.mizi.create_break.recipe.create.crafter.MechanicalCrafterLinkedRecipeProvider",
            "com.mizi.create_break.recipe.create.sequenced.SequencedAssemblyLinkedRecipeProvider",
            "com.mizi.create_break.recipe.create.deployer.DeployerLinkedRecipeProvider",
            "com.mizi.create_break.recipe.create.saw.MechanicalSawLinkedRecipeProvider",
            "com.mizi.create_break.recipe.create.press.MechanicalPressLinkedRecipeProvider",
            "com.mizi.create_break.recipe.create.basin.BasinCompactingLinkedRecipeProvider"
    };
    private static final String[] CREATE_ADDITION_PROVIDER_CLASSES = {
            "com.mizi.create_break.recipe.createaddition.rolling.RollingMillLinkedRecipeProvider"
    };
    private static final String[] FARMERS_DELIGHT_PROVIDER_CLASSES = {
            "com.mizi.create_break.recipe.farmersdelight.cooking.CookingPotLinkedRecipeProvider",
            "com.mizi.create_break.recipe.farmersdelight.cutting.CuttingBoardLinkedRecipeProvider"
    };
    private static final Set<ResourceLocation> RELAY_BLOCK_IDS = Set.of(
            id("minecraft", "furnace"),
            id("minecraft", "brewing_stand"),
            id("create", "millstone"),
            id("create", "encased_fan"),
            id("create", "crushing_wheel"),
            id("create", "spout"),
            id("create", "mechanical_mixer"),
            id("create", "mechanical_crafter"),
            id("create", "depot"),
            id("create", "deployer"),
            id("create", "mechanical_saw"),
            id("create", "mechanical_press"),
            id("create", "basin"),
            id("createaddition", "rolling_mill"),
            id("farmersdelight", "cooking_pot"),
            id("farmersdelight", "cutting_board")
    );
    private static final List<BreakTableLinkedRecipeProvider> PROVIDERS = new ArrayList<>();
    private static final AbstractContainerMenu DUMMY_MENU = new AbstractContainerMenu(null, -1) {
        @Override
        public boolean stillValid(Player player) {
            return false;
        }

        @Override
        public ItemStack quickMoveStack(Player player, int slot) {
            return ItemStack.EMPTY;
        }
    };
    private static final CraftingContainer EMPTY_INPUTS = new TransientCraftingContainer(DUMMY_MENU, 3, 3);
    private static final Set<String> REGISTERED_OPTIONAL_PROVIDER_CLASSES = new HashSet<>();
    private static volatile boolean baseInitialized;

    private BreakTableLinkedRecipeProviders() {
    }

    public static void register(BreakTableLinkedRecipeProvider provider) {
        PROVIDERS.add(provider);
    }

    public static boolean isLinkedBlock(Level level, BlockPos tablePos, BlockPos sourcePos, BlockState sourceState) {
        ensureInitialized();

        BreakTableRecipeContext context = new BreakTableRecipeContext(level, tablePos, sourcePos, sourceState, EMPTY_INPUTS);

        for (BreakTableLinkedRecipeProvider provider : PROVIDERS) {
            if (provider.matches(context)) {
                return true;
            }
        }

        return isRelayBlock(level, sourcePos, sourceState);
    }

    public static void collect(Level level, BlockPos tablePos, CraftingContainer inputs, List<BreakTableRecipeOption> recipes) {
        collect(level, tablePos, inputs, null, recipes);
    }

    public static void collect(
            Level level,
            BlockPos tablePos,
            CraftingContainer inputs,
            Container linkedStorage,
            List<BreakTableRecipeOption> recipes
    ) {
        ensureInitialized();

        Queue<BlockPos> queue = new ArrayDeque<>();
        Set<BlockPos> visited = new HashSet<>();

        visited.add(tablePos);

        for (Direction direction : Direction.values()) {
            queue.add(tablePos.relative(direction));
        }

        while (!queue.isEmpty()) {
            BlockPos sourcePos = queue.remove();

            if (!visited.add(sourcePos)) {
                continue;
            }

            BlockState sourceState = level.getBlockState(sourcePos);
            BreakTableRecipeContext context = new BreakTableRecipeContext(
                    level,
                    tablePos,
                    sourcePos,
                    sourceState,
                    inputs,
                    linkedStorage
            );

            boolean linked = false;

            for (BreakTableLinkedRecipeProvider provider : PROVIDERS) {
                if (provider.matches(context)) {
                    linked = true;
                    provider.collectRecipes(context, recipes);
                }
            }

            if (!linked) {
                linked = isRelayBlock(level, sourcePos, sourceState);
            }

            if (linked) {
                for (Direction direction : Direction.values()) {
                    BlockPos nextPos = sourcePos.relative(direction);

                    if (!visited.contains(nextPos)) {
                        queue.add(nextPos);
                    }
                }
            }
        }
    }

    private static void ensureInitialized() {
        synchronized (BreakTableLinkedRecipeProviders.class) {
            if (!baseInitialized) {
                register(new FurnaceLinkedRecipeProvider());
                register(new BrewingStandLinkedRecipeProvider());
                baseInitialized = true;
            }

            registerOptionalProviders(MOD_ID_CREATE, CREATE_PROVIDER_CLASSES);
            registerOptionalProviders(MOD_ID_CREATE_ADDITION, CREATE_ADDITION_PROVIDER_CLASSES);
            registerOptionalProviders(MOD_ID_FARMERS_DELIGHT, FARMERS_DELIGHT_PROVIDER_CLASSES);
        }
    }

    private static void registerOptionalProviders(String modId, String... providerClassNames) {
        if (!ModList.get().isLoaded(modId)) {
            LOGGER.info("Create Break: optional compat for '{}' is disabled", modId);
            return;
        }

        for (String className : providerClassNames) {
            if (REGISTERED_OPTIONAL_PROVIDER_CLASSES.contains(className)) {
                continue;
            }

            BreakTableLinkedRecipeProvider provider = instantiateProvider(className);

            if (provider != null) {
                register(provider);
                REGISTERED_OPTIONAL_PROVIDER_CLASSES.add(className);
            }
        }
    }

    private static BreakTableLinkedRecipeProvider instantiateProvider(String className) {
        try {
            Class<?> providerClass = Class.forName(className);
            Object instance = providerClass.getDeclaredConstructor().newInstance();

            if (instance instanceof BreakTableLinkedRecipeProvider provider) {
                return provider;
            }

            LOGGER.warn("Create Break: skipped optional provider '{}' because it does not implement BreakTableLinkedRecipeProvider", className);
        } catch (ReflectiveOperationException | LinkageError exception) {
            LOGGER.warn("Create Break: failed to load optional provider '{}'", className, exception);
        }

        return null;
    }

    private static boolean isRelayBlock(Level level, BlockPos pos, BlockState state) {
        ResourceLocation blockId = ForgeRegistries.BLOCKS.getKey(state.getBlock());
        return RELAY_BLOCK_IDS.contains(blockId)
                || isFanCatalyst(level, pos, state);
    }

    private static boolean isFanCatalyst(Level level, BlockPos pos, BlockState state) {
        FluidState fluidState = level.getFluidState(pos);
        return fluidState.is(FluidTags.WATER) && fluidState.isSource()
                || fluidState.is(FluidTags.LAVA) && fluidState.isSource()
                || state.is(Blocks.FIRE)
                || state.is(Blocks.SOUL_FIRE)
                || isLitCampfire(state, Blocks.CAMPFIRE)
                || isLitCampfire(state, Blocks.SOUL_CAMPFIRE);
    }

    private static boolean isLitCampfire(BlockState state, net.minecraft.world.level.block.Block block) {
        return state.is(block)
                && state.hasProperty(CampfireBlock.LIT)
                && state.getValue(CampfireBlock.LIT);
    }

    private static ResourceLocation id(String namespace, String path) {
        return Objects.requireNonNull(ResourceLocation.tryBuild(namespace, path));
    }
}
