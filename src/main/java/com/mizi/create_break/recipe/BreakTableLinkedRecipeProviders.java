package com.mizi.create_break.recipe;

import com.mojang.logging.LogUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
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
import net.minecraftforge.forgespi.language.ModFileScanData;
import org.objectweb.asm.Type;
import org.slf4j.Logger;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Queue;
import java.util.Set;

public final class BreakTableLinkedRecipeProviders {
    private static final Logger LOGGER = LogUtils.getLogger();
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
    private static final Type PROVIDER_ENTRY_ANNOTATION = Type.getType(BreakTableLinkedProviderEntry.class);
    private static final Set<String> REGISTERED_PROVIDER_CLASSES = new HashSet<>();
    private static volatile boolean baseInitialized;

    private BreakTableLinkedRecipeProviders() {
    }

    public static void register(BreakTableLinkedRecipeProvider provider) {
        PROVIDERS.add(provider);
    }

    public static List<BreakTableLinkedRecipeProvider> providers() {
        ensureInitialized();
        return List.copyOf(PROVIDERS);
    }

    public static List<BreakTableJeiRecipeBinding> jeiRecipeBindings() {
        ensureInitialized();

        List<BreakTableJeiRecipeBinding> bindings = new ArrayList<>();
        for (BreakTableLinkedRecipeProvider provider : PROVIDERS) {
            bindings.addAll(provider.jeiRecipeBindings());
        }

        return bindings;
    }

    public static List<BreakTableJeiRecipeBinding> jeiTransferBindings() {
        ensureInitialized();

        List<BreakTableJeiRecipeBinding> bindings = new ArrayList<>();
        for (BreakTableLinkedRecipeProvider provider : PROVIDERS) {
            bindings.addAll(provider.jeiTransferBindings());
        }

        return bindings;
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
            if (baseInitialized) {
                return;
            }

            registerConfiguredProviders();
            baseInitialized = true;
        }
    }

    private static void registerConfiguredProviders() {
        for (ProviderScanEntry providerEntry : discoverProviderClasses()) {
            if (isProviderModLoaded(providerEntry.modId())) {
                registerProviderClass(providerEntry.className());
            }
        }
    }

    private static List<ProviderScanEntry> discoverProviderClasses() {
        List<ProviderScanEntry> providerClasses = new ArrayList<>();

        for (ModFileScanData scanData : ModList.get().getAllScanData()) {
            for (ModFileScanData.AnnotationData annotation : scanData.getAnnotations()) {
                if (!PROVIDER_ENTRY_ANNOTATION.equals(annotation.annotationType())) {
                    continue;
                }

                providerClasses.add(new ProviderScanEntry(
                        annotation.clazz().getClassName(),
                        annotationModId(annotation.annotationData())
                ));
            }
        }

        return providerClasses;
    }

    private static String annotationModId(Map<String, Object> annotationData) {
        Object modId = annotationData.get("modId");
        return modId instanceof String value && !value.isBlank() ? value : "minecraft";
    }

    private static boolean isProviderModLoaded(String modId) {
        return "minecraft".equals(modId) || ModList.get().isLoaded(modId);
    }

    private static void registerProviderClass(String className) {
        if (REGISTERED_PROVIDER_CLASSES.contains(className)) {
            return;
        }

        BreakTableLinkedRecipeProvider provider = instantiateProvider(className);

        if (provider != null) {
            register(provider);
            REGISTERED_PROVIDER_CLASSES.add(className);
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
        return PROVIDERS.stream().anyMatch(provider -> provider.isLinkedBlock(state))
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

    private record ProviderScanEntry(String className, String modId) {
    }
}
