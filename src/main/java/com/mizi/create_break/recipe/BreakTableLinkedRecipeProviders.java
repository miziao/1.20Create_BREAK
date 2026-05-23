package com.mizi.create_break.recipe;

import com.mizi.create_break.recipe.create.basin.BasinCompactingLinkedRecipeProvider;
import com.mizi.create_break.recipe.create.crafter.MechanicalCrafterLinkedRecipeProvider;
import com.mizi.create_break.recipe.create.crushing.CrushingWheelLinkedRecipeProvider;
import com.mizi.create_break.recipe.create.deployer.DeployerLinkedRecipeProvider;
import com.mizi.create_break.recipe.create.fan.FanProcessingLinkedRecipeProvider;
import com.mizi.create_break.recipe.create.millstone.MillstoneLinkedRecipeProvider;
import com.mizi.create_break.recipe.create.mixer.MechanicalMixerLinkedRecipeProvider;
import com.mizi.create_break.recipe.create.press.MechanicalPressLinkedRecipeProvider;
import com.mizi.create_break.recipe.create.saw.MechanicalSawLinkedRecipeProvider;
import com.mizi.create_break.recipe.create.sequenced.SequencedAssemblyLinkedRecipeProvider;
import com.mizi.create_break.recipe.create.spout.SpoutLinkedRecipeProvider;
import com.mizi.create_break.recipe.storage.BreakTableLinkedStorages;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.inventory.TransientCraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Queue;
import java.util.Set;

public final class BreakTableLinkedRecipeProviders {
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

    static {
        register(new FurnaceLinkedRecipeProvider());
        register(new MillstoneLinkedRecipeProvider());
        register(new FanProcessingLinkedRecipeProvider());
        register(new CrushingWheelLinkedRecipeProvider());
        register(new SpoutLinkedRecipeProvider());
        register(new MechanicalMixerLinkedRecipeProvider());
        register(new MechanicalCrafterLinkedRecipeProvider());
        register(new SequencedAssemblyLinkedRecipeProvider());
        register(new DeployerLinkedRecipeProvider());
        register(new MechanicalSawLinkedRecipeProvider());
        register(new MechanicalPressLinkedRecipeProvider());
        register(new BasinCompactingLinkedRecipeProvider());
    }

    private BreakTableLinkedRecipeProviders() {
    }

    public static void register(BreakTableLinkedRecipeProvider provider) {
        PROVIDERS.add(provider);
    }

    public static boolean isLinkedBlock(Level level, BlockPos tablePos, BlockPos sourcePos, BlockState sourceState) {
        BreakTableRecipeContext context = new BreakTableRecipeContext(level, tablePos, sourcePos, sourceState, EMPTY_INPUTS);

        for (BreakTableLinkedRecipeProvider provider : PROVIDERS) {
            if (provider.matches(context)) {
                return true;
            }
        }

        return false;
    }

    public static void collect(Level level, BlockPos tablePos, CraftingContainer inputs, List<BreakTableRecipeOption> recipes) {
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
            BreakTableRecipeContext context = new BreakTableRecipeContext(level, tablePos, sourcePos, sourceState, inputs);
            boolean linked = false;
            boolean networkNode = BreakTableLinkedStorages.isSupportedStorageBlock(sourceState);

            for (BreakTableLinkedRecipeProvider provider : PROVIDERS) {
                if (provider.matches(context)) {
                    linked = true;
                    networkNode = true;
                    provider.collectRecipes(context, recipes);
                }
            }

            if (networkNode) {
                for (Direction direction : Direction.values()) {
                    BlockPos nextPos = sourcePos.relative(direction);
                    if (!visited.contains(nextPos)) {
                        queue.add(nextPos);
                    }
                }
            }
        }
    }
}
