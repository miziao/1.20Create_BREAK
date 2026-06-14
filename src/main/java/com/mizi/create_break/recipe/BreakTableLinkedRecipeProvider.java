package com.mizi.create_break.recipe;

import java.util.List;

public interface BreakTableLinkedRecipeProvider {
    boolean matches(BreakTableRecipeContext context);

    void collectRecipes(BreakTableRecipeContext context, List<BreakTableRecipeOption> recipes);
}
