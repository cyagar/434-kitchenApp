package kitchen;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;

// Shared session lists. Example data is all here.
public class AppData {
    public final List<String> foods = new ArrayList<>();
    public final List<String> shoppingItems = new ArrayList<>();
    public final List<String> recipes = new ArrayList<>();
    public final List<String> profiles = new ArrayList<>();
    private static final String TEXT_PREFIX = "~kitchen-text~";

    public AppData() { this(true); }
    public AppData(boolean sampleData) {
        if (!sampleData) return;
        foods.add(item("Milk", "Staple", "1", "gallons", "Fridge", "", "Running low"));
        foods.add(item("Pasta", "Staple", "2", "packs", "Cabinet", ""));
        foods.add(item("Tomato", "Single use", "4", "pieces", "Fridge", ""));
        foods.add(item("Chicken", "Single use", "2", "lb", "Freezer", ""));
        shoppingItems.add(item("Milk", "Staple", "2", "gallons", "Fridge", ""));
        shoppingItems.add(item("Olive oil", "Staple", "1", "bottles", "Cabinet", ""));
        shoppingItems.add(item("Eggs", "Staple", "12", "pieces", "Fridge", ""));
        profiles.add(join("Alex", "peanuts", "vegetarian"));
        profiles.add(join("Sam", "milk", ""));
        recipes.add(recipe("Tomato and spinach pasta", 25, 2, new String[]{"Pasta", "Tomato", "Spinach", "Olive oil"},
                "1. Cook 200 g pasta according to the package.",
                "2. Chop 2 tomatoes. Heat 1 tbsp olive oil in a pan; cook tomatoes for 5 minutes.",
                "3. Add 2 cups spinach and cook until wilted. Toss with drained pasta and serve."));
        recipes.add(recipe("Spinach omelet", 10, 1, new String[]{"Eggs", "Spinach", "Butter"},
                "1. Beat 2 eggs.",
                "2. Melt 1 tsp butter in a nonstick pan and wilt 1 cup spinach.",
                "3. Add the eggs and cook over medium-low heat until set throughout. Fold and serve."));
        recipes.add(recipe("Vegetable rice bowl", 25, 2, new String[]{"Rice", "Tomato", "Spinach", "Olive oil"},
                "1. Cook 1 cup rice according to its package.",
                "2. Warm 1 tbsp olive oil in a pan. Add 2 chopped tomatoes and cook until soft.",
                "3. Add 1 cup spinach and cook until wilted. Serve over the rice."));
        recipes.add(recipe("Banana oatmeal", 10, 1, new String[]{"Oats", "Milk", "Banana"},
                "1. Combine half a cup oats and 1 cup milk in a saucepan.",
                "2. Simmer, stirring, until soft.",
                "3. Slice 1 banana over the oatmeal and serve."));
        recipes.add(recipe("Chicken rice bowl", 30, 2, new String[]{"Chicken", "Rice", "Tomato", "Spinach"},
                "1. Cook 1 cup rice according to its package.",
                "2. Cut 1 lb chicken into pieces and cook in a pan until the center reaches 165 F.",
                "3. Add 2 chopped tomatoes and 1 cup spinach. Cook until wilted and serve over rice."));

    }

    public static String item(String name, String type, String quantity, String unit, String storage, String full) {
        return item(name, type, quantity, unit, storage, full, "Filled");
    }

    public static String item(String name, String type, String quantity, String unit, String storage, String full, String status) {
        return join(name, "Uncategorized", status, type, quantity, unit, storage, full);
    }
    
    public static String recipe(String title, int minutes, int servings, String[] ingredients, String... steps) {
        return join(title, Integer.toString(minutes), Integer.toString(servings),
                String.join("\n", ingredients), String.join("\n\n", steps));
    }

    // Keep the records, escaping only fields that could contain a delimiter.
    public static String encode(String text) {
        if (!text.contains("|") && !text.startsWith(TEXT_PREFIX)) return text;
        return TEXT_PREFIX + Base64.getUrlEncoder().withoutPadding().encodeToString(text.getBytes(StandardCharsets.UTF_8));
    }
    public static String decode(String text) {
        if (!text.startsWith(TEXT_PREFIX)) return text;
        try { return new String(Base64.getUrlDecoder().decode(text.substring(TEXT_PREFIX.length())), StandardCharsets.UTF_8); }
        catch (IllegalArgumentException error) { return text; }
    }
    public static String join(String... values) {
        String[] encoded = new String[values.length];
        for (int i = 0; i < values.length; i++) encoded[i] = encode(values[i]);
        return String.join(" | ", encoded);
    }
    public static String[] fields(String record) {
        if (record == null) return new String[]{""};
        String[] values = record.split(" \\| ", -1);
        for (int i = 0; i < values.length; i++) values[i] = decode(values[i]);
        return values;
    }
}
