package com.mizi.create_break.recipe;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.TYPE)
public @interface BreakTableLinkedProviderEntry {
    String modId() default "minecraft";

    String[] blocks() default {};

    Display[] displays() default {};

    JeiBinding[] jei() default {};

    JeiBinding[] transfers() default {};

    @Retention(RetentionPolicy.RUNTIME)
    @Target({})
    @interface Display {
        String category();

        String secondaryBlock() default "";
    }

    @Retention(RetentionPolicy.RUNTIME)
    @Target({})
    @interface JeiBinding {
        String category();

        String recipeClass();
    }
}
