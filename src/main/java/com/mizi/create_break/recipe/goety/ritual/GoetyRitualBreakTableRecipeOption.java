package com.mizi.create_break.recipe.goety.ritual;

import com.mizi.create_break.recipe.BreakTableItemSource;
import com.mizi.create_break.recipe.BreakTableRecipeOption;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;

import java.util.List;
import java.util.Set;

public class GoetyRitualBreakTableRecipeOption extends BreakTableRecipeOption {
    private static final Set<String> COMMON_CRAFT_TYPES = Set.of(
            GoetyRitualLinkUnlocks.ANIMATION,
            GoetyRitualLinkUnlocks.NECROTURGY,
            GoetyRitualLinkUnlocks.FORGE,
            GoetyRitualLinkUnlocks.GEOTURGY,
            GoetyRitualLinkUnlocks.SABBATH,
            GoetyRitualLinkUnlocks.ADEPT_NETHER,
            GoetyRitualLinkUnlocks.EXPERT_NETHER,
            GoetyRitualLinkUnlocks.END,
            GoetyRitualLinkUnlocks.FROST,
            GoetyRitualLinkUnlocks.SKY,
            GoetyRitualLinkUnlocks.STORM,
            GoetyRitualLinkUnlocks.DEEP,
            GoetyRitualLinkUnlocks.OVERGROWN,
            GoetyRitualLinkUnlocks.DIVINATION
    );

    private final String craftType;

    public GoetyRitualBreakTableRecipeOption(
            Recipe<?> recipe,
            ItemStack result,
            List<BreakTableItemSource> consumedSources,
            Container linkedStorage,
            String craftType
    ) {
        super(recipe, result, consumedSources, linkedStorage);
        this.craftType = GoetyRitualLinks.normalizeCraftType(craftType);
    }

    public String craftType() {
        return this.craftType;
    }

    public static boolean usesCommonCraftingLogic(String craftType) {
        return COMMON_CRAFT_TYPES.contains(GoetyRitualLinks.normalizeCraftType(craftType));
    }
}
