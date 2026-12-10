package kitchen;

import java.io.IOException;
import java.util.*;

// Bundled and user recipes, matched entirely in memory.
public class RecipeService {
    private final List<String> customRecipes;
    public RecipeService() { this(Collections.emptyList()); }
    public RecipeService(List<String> customRecipes) {
        this.customRecipes = new ArrayList<>(customRecipes);
    }

    public List<Recipe> findByIngredients(List<String> pantry) {
        List<Recipe> result = new ArrayList<>();
        Set<String> available = new HashSet<>();
        if (pantry != null) for (String name : pantry)
            if (name != null && !name.trim().isEmpty()) available.add(normalize(name));
        for (int i = 0; i < customRecipes.size(); i++) {
            int id = 1000 + i;
            RecipeDetails details;
            try { details = getDetails(id); }
            catch (IOException invalidSavedRecipe) { continue; }
            Recipe recipe = new Recipe(id, details.title);
            for (String ingredient : details.ingredients) {
                boolean present = available.contains(normalize(ingredient));
                (present ? recipe.used : recipe.missing).add(ingredient);
            }
            recipe.usedCount = recipe.used.size();
            result.add(recipe);
        }
        return result;
    }

    private static String normalize(String name) {
        String value = name.trim().toLowerCase(Locale.ROOT).replaceAll("\\s+", " ");
        if (value.endsWith("ies") && value.length() > 3) return value.substring(0, value.length() - 3) + "y";
        if (value.endsWith("oes")) return value.substring(0, value.length() - 2);
        if (value.endsWith("s") && !value.endsWith("ss")) return value.substring(0, value.length() - 1);
        return value;
    }

    public RecipeDetails getDetails(int id) throws IOException {
        RecipeDetails d = new RecipeDetails();
        int index = id - 1000;
        if (index < 0 || index >= customRecipes.size()) throw new IOException("Recipe not found.");
        String[] fields = AppData.fields(customRecipes.get(index));
        if (fields.length != 5) throw new IOException("Recipe details are incomplete.");
        try { d.minutes = Integer.parseInt(fields[1]); d.servings = Integer.parseInt(fields[2]); }
        catch (NumberFormatException error) { throw new IOException("Recipe timing is invalid.", error); }
        if (d.minutes <= 0 || d.servings <= 0 || fields[0].trim().isEmpty() || fields[4].trim().isEmpty())
            throw new IOException("Recipe details are incomplete.");
        d.title = fields[0]; d.instructions = fields[4];
        for (String ingredient : fields[3].split("\\R"))
            if (!ingredient.trim().isEmpty()) d.ingredients.add(ingredient.trim());
        if (d.ingredients.isEmpty()) throw new IOException("Recipe has no ingredients.");
        return d;
    }

    public static final class Recipe {
        public final int id;
        public final String title;
        public int usedCount;
        public final List<String> used=new ArrayList<>(),missing=new ArrayList<>();
        public Recipe(int id,String title){this.id=id;this.title=title;}
        @Override public String toString(){return title+"  (have "+usedCount+", missing "+missing.size()+")";}
    }
    public static final class RecipeDetails {
        public String title,instructions;
        public int minutes,servings;
        public final List<String> ingredients=new ArrayList<>();
    }
}
