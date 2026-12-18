package io.quarkus.updates.camel;

import org.openrewrite.Recipe;
import org.openrewrite.config.Environment;
import org.openrewrite.config.YamlResourceLoader;
import org.openrewrite.test.RecipeSpec;

import java.net.URI;
import java.util.Properties;

public class CamelQuarkusTestUtil {

    public static RecipeSpec recipe3alpha(RecipeSpec spec) {
       return recipe(spec, "3alpha");
    }

    public static RecipeSpec recipe3alpha(RecipeSpec spec, String... activeRecipes) {
       return recipe(spec, "3alpha", activeRecipes);
    }

    public static RecipeSpec recipe3_8(RecipeSpec spec, String... activeRecipes) {
        return recipeForVersion("3.8", spec, activeRecipes);
    }

    public static RecipeSpec recipe3_15(RecipeSpec spec, String... activeRecipes) {
        return recipeForVersion("3.15", spec, activeRecipes);
    }

    public static RecipeSpec recipe3_17(RecipeSpec spec, String... activeRecipes) {
        return recipeForVersion("3.17", spec, activeRecipes);
    }

    public static RecipeSpec recipe3_20_1(RecipeSpec spec, String... activeRecipes) {
        return recipeForVersion("3.20.1", spec, activeRecipes);
    }

    public static RecipeSpec recipe3_18(RecipeSpec spec, String... activeRecipes) {
        return recipeForVersion("3.18", spec, activeRecipes);
    }

    public static RecipeSpec recipe3_22(RecipeSpec spec, String... activeRecipes) {
        return recipeForVersion("3.22", spec, activeRecipes);
    }

    public static RecipeSpec recipe3_24(RecipeSpec spec, String... activeRecipes) {
        return recipeForVersion("3.24", spec, activeRecipes);
    }

    public static RecipeSpec recipe3_25(RecipeSpec spec, String... activeRecipes) {
        return recipeForVersion("3.25", spec, activeRecipes);
    }

    public static RecipeSpec recipe3_26(RecipeSpec spec, String... activeRecipes) {
        return recipeForVersion("3.26", spec, activeRecipes);
    }

    public static RecipeSpec recipe3_29(RecipeSpec spec, String... activeRecipes) {
        return recipeForVersion("3.29", spec, activeRecipes);
    }

    public static RecipeSpec recipe3_30(RecipeSpec spec, String... activeRecipes) {
        return recipeForVersion("3.30", spec, activeRecipes);
    }

    public static RecipeSpec recipe3_31(RecipeSpec spec, String... activeRecipes) {
        return recipeForVersion("3.31", spec, activeRecipes);
    }

    public static RecipeSpec recipe3_32(RecipeSpec spec, String... activeRecipes) {
        return recipeForVersion("3.32", spec, activeRecipes);
    }

    public static RecipeSpec recipe3_33(RecipeSpec spec, String... activeRecipes) {
        return recipeForVersion("3.33", spec, activeRecipes);
    }

    public static RecipeSpec recipe3_33_1(RecipeSpec spec, String... activeRecipes) {
        return recipeForVersion("3.33.1", spec, activeRecipes);
    }

    public static RecipeSpec recipe3_33_3(RecipeSpec spec, String... activeRecipes) {
        return recipeForVersion("3.33.3", spec, activeRecipes);
    }

    public static RecipeSpec recipe3_33_4(RecipeSpec spec, String... activeRecipes) {
        return recipeForVersion("3.33.4", spec, activeRecipes);
    }

    public static RecipeSpec recipe3_33_5(RecipeSpec spec, String... activeRecipes) {
        return recipeForVersion("3.33.5", spec, activeRecipes);
    }

    public static RecipeSpec recipe3_38(RecipeSpec spec, String... activeRecipes) {
        return recipeForVersion("3.38", spec, activeRecipes);
    }

    public static RecipeSpec recipe3_39(RecipeSpec spec, String... activeRecipes) {
        return recipeForVersion("3.39", spec, activeRecipes);
    }

    public static RecipeSpec recipe3_40(RecipeSpec spec, String... activeRecipes) {
        return recipeForVersion("3.40", spec, activeRecipes);
    }

    public static RecipeSpec recipe3_40_1(RecipeSpec spec, String... activeRecipes) {
        return recipeForVersion("3.40.1", spec, activeRecipes);
    }

    public static RecipeSpec recipe3_40_2(RecipeSpec spec, String... activeRecipes) {
        return recipeForVersion("3.40.2", spec, activeRecipes);
    }

    public static RecipeSpec recipe4_0(RecipeSpec spec, String... activeRecipes) {
        return recipeForVersion("4.0", spec, activeRecipes);
    }

    private static RecipeSpec recipeForVersion(String version, RecipeSpec spec, String... activeRecipes) {
        if(activeRecipes.length == 0) {
            return recipe(spec, version);
        }

       return recipe(spec, version, activeRecipes);
    }


    private static RecipeSpec recipe(RecipeSpec spec, String version) {
        String[] defaultRecipes = switch (version) {
            case "3.8" -> new String[] {"io.quarkus.updates.camel.camel44.CamelQuarkusMigrationRecipe"};
            case "3alpha" -> new String[] {"io.quarkus.updates.camel.camel40.CamelQuarkusMigrationRecipe"};
            case "3.15" -> new String[] {"io.quarkus.updates.camel.camel47.CamelQuarkusMigrationRecipe"};
            case "3.17" -> new String[] {"io.quarkus.updates.camel.camel49.CamelQuarkusMigrationRecipe"};
            case "3.18" -> new String[] {"io.quarkus.updates.camel.camel410.CamelQuarkusMigrationRecipe"};
            case "3.22" -> new String[] {"io.quarkus.updates.camel.camel411.CamelQuarkusMigrationRecipe"};
            case "3.24" -> new String[] {"io.quarkus.updates.camel.camel412.CamelQuarkusMigrationRecipe"};
            case "3.25" -> new String[] {"io.quarkus.updates.camel.camel413.CamelQuarkusMigrationRecipe"};
            case "3.26" -> new String[] {"io.quarkus.updates.camel.camel414.CamelQuarkusMigrationRecipe"};
            case "3.29" -> new String[] {"io.quarkus.updates.camel.camel415.CamelQuarkusMigrationRecipe"};
            case "3.30" -> new String[] {"io.quarkus.updates.camel.camel416.CamelQuarkusMigrationRecipe"};
            case "3.31" -> new String[] {"io.quarkus.updates.camel.camel417.CamelQuarkusMigrationRecipe"};
            case "3.32" -> new String[] {"io.quarkus.updates.camel.camel418.CamelQuarkusMigrationRecipe"};
            case "3.33" -> new String[] {"io.quarkus.updates.camel.camel420.CamelQuarkusMigrationRecipe"};
            case "3.33.1" -> new String[] {"io.quarkus.updates.camel.camel418_3.CamelQuarkusMigrationRecipe"};
            case "3.33.3" -> new String[] {"io.quarkus.updates.camel.camel418_4.CamelQuarkusMigrationRecipe"};
            case "3.33.4" -> new String[] {"io.quarkus.updates.camel.camel418_5.CamelQuarkusMigrationRecipe"};
            case "3.33.5" -> new String[] {"io.quarkus.updates.camel.camel418_6.CamelQuarkusMigrationRecipe"};
            case "3.38" -> new String[] {"io.quarkus.updates.camel.camel421.CamelQuarkusMigrationRecipe"};
            case "3.39" -> new String[] {"io.quarkus.updates.camel.camel422.CamelQuarkusMigrationRecipe"};
            case "3.40" -> new String[] {"io.quarkus.updates.camel.camel422_1.CamelQuarkusMigrationRecipe"};
            case "3.40.1" -> new String[] {"io.quarkus.updates.camel.camel422_2.CamelQuarkusMigrationRecipe"};
            case "3.40.2" -> new String[] {"io.quarkus.updates.camel.camel422_3.CamelQuarkusMigrationRecipe"};
            case "4.0" -> new String[] {"io.quarkus.updates.camel.camel424.CamelQuarkusMigrationRecipe"};
            default -> throw new IllegalArgumentException("Version '" + version + "' is not allowed!");
        };
        return recipe(spec, version, defaultRecipes);
    }

    public static RecipeSpec recipe(RecipeSpec spec, String version, String... activerecipes) {

        YamlResourceLoader yrl = new YamlResourceLoader(
                CamelQuarkusTestUtil.class.getResourceAsStream("/quarkus-updates/org.apache.camel.quarkus/camel-quarkus/" + version + ".yaml"), URI.create("rewrite.yml"), new Properties());
        Recipe r = Environment.builder()
                //classpath loader has to be initialized to load recipes from camel-upgrade-recipes dependency
                .scanYamlResources()
                //yaml single recipe with Quarkus recipe has to be present as it contains active recipe
                .load(yrl)
                .build()
                .activateRecipes(activerecipes);

        spec.recipes(r);
        return spec;
    }
}
