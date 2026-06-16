package com.mizi.create_break.recipe;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

public interface BreakTableLinkedRecipeProvider {
    default boolean matches(BreakTableRecipeContext context) {
        return isLinkedBlock(context.sourceState());
    }

    void collectRecipes(BreakTableRecipeContext context, List<BreakTableRecipeOption> recipes);

    default boolean isLinkedBlock(BlockState state) {
        ResourceLocation blockId = ForgeRegistries.BLOCKS.getKey(state.getBlock());
        return linkedBlockIds().contains(blockId);
    }

    default Set<ResourceLocation> linkedBlockIds() {
        BreakTableLinkedProviderEntry entry = providerEntry();

        if (entry == null) {
            return Set.of();
        }

        return Arrays.stream(entry.blocks())
                .map(BreakTableRecipeCategories::parseId)
                .collect(Collectors.toUnmodifiableSet());
    }

    default List<BreakTableLinkedRecipeDisplayBinding> linkedRecipeDisplays() {
        BreakTableLinkedProviderEntry entry = providerEntry();

        if (entry == null) {
            return List.of();
        }

        return Arrays.stream(entry.displays())
                .map(display -> new BreakTableLinkedRecipeDisplayBinding(
                        BreakTableRecipeCategories.parseId(display.category()),
                        display.secondaryBlock().isBlank()
                                ? null
                                : BreakTableRecipeCategories.parseId(display.secondaryBlock())
                ))
                .toList();
    }

    default List<BreakTableJeiRecipeBinding> jeiRecipeBindings() {
        BreakTableLinkedProviderEntry entry = providerEntry();

        if (entry == null) {
            return List.of();
        }

        return Arrays.stream(entry.jei())
                .map(binding -> new BreakTableJeiRecipeBinding(
                        BreakTableRecipeCategories.parseId(binding.category()),
                        binding.recipeClass()
                ))
                .toList();
    }

    default List<BreakTableJeiRecipeBinding> jeiTransferBindings() {
        BreakTableLinkedProviderEntry entry = providerEntry();

        if (entry == null) {
            return List.of();
        }

        return Arrays.stream(entry.transfers())
                .map(binding -> new BreakTableJeiRecipeBinding(
                        BreakTableRecipeCategories.parseId(binding.category()),
                        binding.recipeClass()
                ))
                .toList();
    }

    default void collectLinkedRecipeDisplays(
            BreakTableRecipeContext context,
            BreakTableLinkedRecipeDisplayCollector displays
    ) {
        ItemStack displayStack = new ItemStack(context.sourceState().getBlock().asItem());

        for (BreakTableLinkedRecipeDisplayBinding binding : linkedRecipeDisplays()) {
            displays.add(binding.categoryId(), displayStack, binding.secondaryDisplayStack());
        }
    }

    private BreakTableLinkedProviderEntry providerEntry() {
        return getClass().getAnnotation(BreakTableLinkedProviderEntry.class);
    }
}
