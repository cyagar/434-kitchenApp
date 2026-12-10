package kitchen;

import java.awt.*;
import java.awt.event.*;
import java.io.IOException;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.util.*;
import java.util.List;
import javax.swing.*;
import javax.swing.border.EmptyBorder;

// Recipe discovery, sorted, tappable results and a detail page
public class Recipes extends JPanel {
    private static final long serialVersionUID = 1L;
    private AppData data;
    private final CardLayout screens = new CardLayout();
    private final JPanel content = new JPanel(screens);
    private final DefaultListModel<RecipeService.Recipe> model = new DefaultListModel<>();
    private final JList<RecipeService.Recipe> results = new JList<RecipeService.Recipe>(model) {
        @Override public boolean getScrollableTracksViewportWidth() { return true; }
    };
    private final WrapText message = new WrapText("Choose a recipe to get started.");
    private final JButton filterButton = new RoundedButton("Filter");
    private final JTextField queryField = new JTextField();
    private final WrapText recipeTitle = new WrapText("");
    private final JLabel recipeCounts = new JLabel();
    private final JLabel recipeMeta = new JLabel();
    private final WrapText recipeNotice = new WrapText("");
    private final WrapText instructions = new WrapText("");
    private final JScrollPane detailScroll = new JScrollPane();
    private final JButton shop = new RoundedButton("Add missing to Shopping");
    private final JButton editRecipe = new RoundedButton("Edit recipe");
    private RecipeService.Recipe current;
    private RecipeService.RecipeDetails currentDetails;
    private boolean showingDetail;
    private boolean resettingSearch;
    private int maximumMinutes = Integer.MAX_VALUE;
    private final Map<Integer, Integer> minutesById = new HashMap<>();

    public Recipes() {
        setLayout(new BorderLayout());
        setBorder(new EmptyBorder(12, 12, 12, 12));
        JPanel browserPage = new JPanel(new BorderLayout(10, 10));
        JPanel filters = AppScreens.form();
        JPanel recipeHeader = new JPanel(new BorderLayout(12, 0));
        recipeHeader.setOpaque(false);
        recipeHeader.add(AppScreens.copy("Find your next meal."), BorderLayout.CENTER);
        JButton addRecipe = new RoundedButton("Add recipe");
        addRecipe.setIcon(AppScreens.icon(5, true));
        addRecipe.addActionListener(e -> addRecipe());
        recipeHeader.add(addRecipe, BorderLayout.EAST);
        recipeHeader.setMaximumSize(new Dimension(Integer.MAX_VALUE, 60));
        filters.add(recipeHeader);
        filters.add(Box.createVerticalStrut(12));
        JPanel searchRow = new JPanel(new BorderLayout(8, 0));
        searchRow.add(queryField, BorderLayout.CENTER);
        filterButton.setPreferredSize(new Dimension(104, 44));
        searchRow.add(filterButton, BorderLayout.EAST);
        AppScreens.field(filters, "Search recipes or ingredients", searchRow);
        queryField.getAccessibleContext().setAccessibleName("Search recipes or ingredients");
        browserPage.add(filters, BorderLayout.NORTH);
        results.setFixedCellHeight(-1);
        results.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        results.setCellRenderer((list, recipe, index, selected, focused) -> {
            JPanel row = new JPanel(new BorderLayout(6, 4));
            row.setOpaque(true);
            row.setBorder(new EmptyBorder(8, 10, 8, 10));
            List<String> warnings = recipeWarnings(recipe);
            row.setBackground(!warnings.isEmpty() ? (selected ? new Color(255, 237, 200) : new Color(255, 248, 230))
                    : selected ? new Color(223, 242, 229) : index % 2 == 0 ? Color.WHITE : new Color(248, 250, 248));
            JTextArea name = new JTextArea(recipe.title);
            name.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 15));
            name.setEditable(false); name.setLineWrap(true); name.setWrapStyleWord(true);
            name.setOpaque(false); name.setFocusable(false);
            int textWidth = Math.max(110, results.getWidth() - 45);
            name.setSize(textWidth, 10000);
            row.add(name, BorderLayout.NORTH);
            JLabel counts = new JLabel("<html><span style='color:#48745c'>In pantry: " + recipe.usedCount + "</span>"
                    + "&nbsp;&nbsp; <span style='color:#b33333'>To buy: " + recipe.missing.size() + "</span>"
                    + "&nbsp;&nbsp; <span style='color:#4a5d54'>• " + minutesById.get(recipe.id) + " min</span></html>");

            counts.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 14));
            JPanel metadata = new JPanel(new BorderLayout(8, 0)); metadata.setOpaque(false);
            metadata.add(counts, BorderLayout.CENTER);
            int reasonHeight = 0;
            if (!warnings.isEmpty()) {
                // A tablet has no hover, so the reason is shown on the row itself.
                JTextArea reason = new JTextArea(String.join("; ", warnings));
                reason.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 13));
                reason.setForeground(new Color(151, 82, 13));
                reason.setEditable(false); reason.setLineWrap(true); reason.setWrapStyleWord(true);
                reason.setOpaque(false); reason.setFocusable(false);
                reason.setSize(textWidth, 10000);
                reasonHeight = reason.getPreferredSize().height + 4;
                row.add(reason, BorderLayout.SOUTH);
                row.setToolTipText(String.join("; ", warnings));
            }
            row.add(metadata, BorderLayout.CENTER);
            int rowWidth = Math.max(190, results.getWidth() - 4);
            row.setPreferredSize(new Dimension(rowWidth,
                    Math.max(60, name.getPreferredSize().height + metadata.getPreferredSize().height + reasonHeight + 20)));
            row.getAccessibleContext().setAccessibleName(recipe.title + ", " + recipe.usedCount
                    + " ingredients in pantry, " + recipe.missing.size() + " to buy" + (warnings.isEmpty() ? "" : ", User conflict"));
            row.setSize(row.getPreferredSize());
            row.doLayout(); metadata.doLayout();
            return row;
        });
        results.addComponentListener(new ComponentAdapter() {
            @Override public void componentResized(ComponentEvent e) { results.setCellRenderer(results.getCellRenderer()); }
        });
        results.addMouseListener(new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent e) {
                int index = results.locationToIndex(e.getPoint());
                if (index >= 0 && results.getCellBounds(index,index).contains(e.getPoint())) {
                    results.setSelectedIndex(index); openRecipe(results.getSelectedValue());
                }
            }
        });
        results.getInputMap().put(KeyStroke.getKeyStroke("ENTER"), "openRecipe");
        results.getActionMap().put("openRecipe", new AbstractAction() {
            @Override public void actionPerformed(ActionEvent e) { openRecipe(results.getSelectedValue()); }
        });
        JScrollPane scroll = new JScrollPane(results);
        scroll.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.getVerticalScrollBar().setUnitIncrement(18);
        browserPage.add(scroll, BorderLayout.CENTER);
        JPanel bottom = new JPanel(new BorderLayout(8, 8));
        message.setFont(message.getFont().deriveFont(13f));
        bottom.add(message, BorderLayout.NORTH);
        browserPage.add(bottom, BorderLayout.SOUTH);

        JPanel detail = new JPanel(new BorderLayout(10, 12));
        JButton back = new RoundedButton("← Back");
        back.addActionListener(e -> { showingDetail = false; screens.show(content, "results"); });
        JPanel backRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        backRow.add(back);
        detail.add(backRow, BorderLayout.NORTH);
        JPanel detailBody = AppScreens.form();
        recipeTitle.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 20));
        recipeTitle.setForeground(new Color(32, 51, 44));
        detailBody.add(recipeTitle);
        detailBody.add(Box.createVerticalStrut(9));
        recipeMeta.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 17));
        recipeMeta.setForeground(new Color(32, 51, 44));
        detailBody.add(recipeMeta);
        detailBody.add(Box.createVerticalStrut(8));
        detailBody.add(recipeCounts);
        detailBody.add(Box.createVerticalStrut(8));
        recipeNotice.setForeground(new Color(151, 82, 13));
        recipeNotice.setBackground(new Color(255, 248, 230)); recipeNotice.setOpaque(true);
        recipeNotice.setBorder(new EmptyBorder(8, 8, 8, 8));
        recipeNotice.setVisible(false); detailBody.add(recipeNotice);
        detailBody.add(Box.createVerticalStrut(12));
        instructions.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 15));
        instructions.setForeground(new Color(32, 51, 44));
        detailBody.add(instructions);
        detailScroll.setViewportView(detailBody);
        detailScroll.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        detailScroll.setBorder(BorderFactory.createEmptyBorder());
        detailScroll.getVerticalScrollBar().setUnitIncrement(20);
        detail.add(detailScroll, BorderLayout.CENTER);
        JPanel actions = new JPanel(new GridLayout(2, 1, 0, 8));
        shop.addActionListener(e -> addMissing());
        editRecipe.addActionListener(e -> editCurrentRecipe());
        actions.add(shop); 
        actions.add(editRecipe); 
        detail.add(actions, BorderLayout.SOUTH);
        content.add(browserPage, "results");
        content.add(detail, "detail");
        add(content, BorderLayout.CENTER);
        screens.show(content, "results");
        filterButton.addActionListener(e -> chooseFilter());
        queryField.addActionListener(e -> applyFilters());
        queryField.getDocument().addDocumentListener(new DocumentListener() {
            private void changed() { if (!resettingSearch && data != null) applyFilters(); }
            public void insertUpdate(DocumentEvent e) { changed(); }
            public void removeUpdate(DocumentEvent e) { changed(); }
            public void changedUpdate(DocumentEvent e) { changed(); }
        });
        shop.setEnabled(false); 
    }

    public void setAppData(AppData data) { this.data = data; searchRecipes(false); }
    public void refreshData() { if (data != null) searchRecipes(true); }

    private RecipeService service() {
        return new RecipeService(data == null ? Collections.emptyList() : data.recipes);
    }

    private void addRecipe() {
        if (data == null) return;
        openRecipeForm("Add recipe", "Save recipe", -1, null);
    }

    private void editCurrentRecipe() {
        if (data == null || current == null || currentDetails == null) return;
        int index = current.id - 1000;
        if (index >= 0 && index < data.recipes.size()) {
            openRecipeForm("Edit recipe", "Save changes", index, currentDetails);
        }
    }

    private void openRecipeForm(String dialogTitle, String submitLabel, int editIndex, RecipeService.RecipeDetails existing) {
        String origTitle = existing == null ? "" : existing.title;
        String origMin = existing == null ? "" : Integer.toString(existing.minutes);
        String origServ = existing == null ? "" : Integer.toString(existing.servings);
        String origIng = existing == null ? "" : String.join("\n", existing.ingredients);
        String origSteps = existing == null ? "" : existing.instructions;

        JTextField title = new JTextField(origTitle);
        JTextField minutes = new JTextField(origMin), servings = new JTextField(origServ);
        JTextArea ingredients = new JTextArea(origIng, 4, 20), steps = new JTextArea(origSteps, 5, 20);
        for (JTextArea area : new JTextArea[]{ingredients, steps}) {
            area.setLineWrap(true); area.setWrapStyleWord(true);
            area.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 15));
            area.setMargin(new Insets(8, 10, 8, 10));
            area.setBackground(new Color(250, 252, 250));
        }

        JPanel form = AppScreens.form();
        AppScreens.field(form, "Recipe name", title);
        AppScreens.field(form, "Preparation time (minutes)", minutes);
        AppScreens.field(form, "Servings", servings);
        JScrollPane ingredientInput = new JScrollPane(ingredients);
        ingredientInput.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        AppScreens.passWheelToPage(ingredientInput);
        AppScreens.field(form, "Ingredients (one name per line)", ingredientInput);
        ingredientInput.setPreferredSize(new Dimension(280, 110));
        ingredientInput.setMaximumSize(new Dimension(Integer.MAX_VALUE, 110));
        if (existing == null) {
            form.add(AppScreens.copy("Use names such as Tomato or Rice for pantry matching."));
            form.add(Box.createVerticalStrut(12));
        }
        JScrollPane stepInput = new JScrollPane(steps);
        stepInput.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        AppScreens.passWheelToPage(stepInput);
        AppScreens.field(form, "Cooking steps (include quantities)", stepInput);
        stepInput.setPreferredSize(new Dimension(280, 140));
        stepInput.setMaximumSize(new Dimension(Integer.MAX_VALUE, 140));

        if (editIndex >= 0) {
            JButton deleteBtn = new RoundedButton("Delete recipe");
            deleteBtn.setForeground(new Color(160, 43, 43));
            deleteBtn.setBackground(new Color(253, 236, 234));
            deleteBtn.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
            deleteBtn.addActionListener(e -> {
                Action closeAction = deleteBtn.getRootPane().getGlassPane() instanceof JComponent
                        ? ((JComponent) deleteBtn.getRootPane().getGlassPane()).getActionMap().get("close") : null;
                if (closeAction != null) closeAction.actionPerformed(new ActionEvent(deleteBtn, ActionEvent.ACTION_PERFORMED, "close"));

                AppScreens.confirm(this, "Delete recipe", "Delete " + origTitle + " from Recipes?", () -> {
                    data.recipes.remove(editIndex);
                    showingDetail = false;
                    current = null;
                    currentDetails = null;
                    searchRecipes(false);
                    screens.show(content, "results");
                });
            });
            form.add(deleteBtn);
        }

        AppScreens.showForm(this, dialogTitle, form, submitLabel, () -> {
            String name = title.getText().trim(), directions = steps.getText().trim();
            if (name.isEmpty()) return "Enter a recipe name.";
            int time, portions;
            try { time = Integer.parseInt(minutes.getText().trim()); }
            catch (NumberFormatException error) { return "Enter a whole number of minutes."; }
            if (time <= 0) return "Preparation time must be greater than 0.";
            try { portions = Integer.parseInt(servings.getText().trim()); }
            catch (NumberFormatException error) { return "Enter a whole number of servings."; }
            if (portions <= 0) return "Servings must be greater than 0.";
            LinkedHashMap<String, String> unique = new LinkedHashMap<>();
            for (String line : ingredients.getText().split("\\R")) {
                String ingredient = line.trim();
                if (!ingredient.isEmpty()) unique.putIfAbsent(ingredient.toLowerCase(Locale.ROOT), ingredient);
            }
            if (unique.isEmpty()) return "Add at least one ingredient.";
            if (directions.isEmpty()) return "Add the cooking steps.";
            int targetId = editIndex >= 0 ? 1000 + editIndex : 1000 + data.recipes.size();
            try {
                for (RecipeService.Recipe recipe : service().findByIngredients(Collections.emptyList()))
                    if (recipe.id != targetId && recipe.title.equalsIgnoreCase(name))
                        return "A recipe with that name already exists.";
            } catch (Exception error) { return "Couldn't save the recipe. Try again."; }

            String encoded = AppData.recipe(name, time, portions,
                    unique.values().toArray(new String[0]), directions);
            if (editIndex >= 0) {
                data.recipes.set(editIndex, encoded);
            } else {
                data.recipes.add(encoded);
                resettingSearch = true;
                queryField.setText("");
                resettingSearch = false;
                maximumMinutes = Integer.MAX_VALUE;
                filterButton.setText("Filter");
            }
            searchRecipes(false);
            for (int i = 0; i < model.size(); i++) if (model.get(i).id == targetId) {
                results.setSelectedIndex(i); openRecipe(model.get(i)); break;
            }
            return null;
        });
    }

    private void applyFilters() { searchRecipes(false); }

    private void chooseFilter() {
        JComboBox<String> time = new JComboBox<>(new String[]{"Any time", "Up to 15 minutes", "Up to 30 minutes"});
        time.setSelectedIndex(maximumMinutes == 15 ? 1 : maximumMinutes == 30 ? 2 : 0);
        JPanel form = AppScreens.form();
        AppScreens.field(form, "Preparation time", time);
        AppScreens.showForm(this, "Filter recipes", form, "Apply filter", () -> {
            maximumMinutes = time.getSelectedIndex() == 1 ? 15 : time.getSelectedIndex() == 2 ? 30 : Integer.MAX_VALUE;
            filterButton.setText(maximumMinutes == Integer.MAX_VALUE ? "Filter" : "≤ " + maximumMinutes + " min");
            applyFilters();
            return null;
        });
    }

    private List<String> recipeWarnings(RecipeService.Recipe recipe) {
        Set<String> warnings = new LinkedHashSet<>();
        if (data == null) return new ArrayList<>();
        List<String> ingredients = new ArrayList<>(recipe.used); ingredients.addAll(recipe.missing);
        for (String ingredient : ingredients) warnings.addAll(FoodAlerts.warningsFor(ingredient, data.profiles));
        return new ArrayList<>(warnings);
    }
    private void updateRecipeNotice(RecipeService.Recipe recipe) {
        List<String> warnings = recipeWarnings(recipe);
        recipeNotice.setBackground(new Color(255, 248, 230));
        recipeNotice.setForeground(new Color(151, 82, 13));
        recipeNotice.setText(warnings.isEmpty() ? "" : String.join("\n", warnings));
        recipeNotice.setVisible(!warnings.isEmpty());
    }

    private void updateCounts() {
        updateRecipeNotice(current);
        recipeCounts.setText("<html><span style='color:#48745c'>In pantry: " + current.usedCount + "</span>"
                + "&nbsp;&nbsp; <span style='color:#b33333'>To buy: " + current.missing.size() + "</span></html>");
        recipeTitle.getParent().invalidate();
    }

    private List<String> availableIngredients() {
        List<String> names = new ArrayList<>();
        if (data != null) for (String item : data.foods) {
            String[] fields = Food.parts(item);
            if (!Food.displayStatus(fields[2]).equals("Empty") && !fields[0].trim().isEmpty()
                    && names.stream().noneMatch(x -> x.equalsIgnoreCase(fields[0]))) names.add(fields[0].trim());
        }
        return names;
    }

    // Small local catalog
    private void searchRecipes(boolean preserveDetail) {
        if (data == null) return;
        int previousId = current == null ? -1 : current.id;
        boolean keepDetail = preserveDetail && showingDetail;
        RecipeService service = service();
        String query = queryField.getText().trim().toLowerCase(Locale.ROOT);
        try {
            List<RecipeService.Recipe> all = service.findByIngredients(availableIngredients());
            List<RecipeService.Recipe> filtered = new ArrayList<>();
            for (RecipeService.Recipe recipe : all) {
                RecipeService.RecipeDetails details = service.getDetails(recipe.id);
                minutesById.put(recipe.id, details.minutes);
                if (details.minutes <= maximumMinutes && (recipe.title.toLowerCase(Locale.ROOT).contains(query)
                        || details.ingredients.stream().anyMatch(name -> name.toLowerCase(Locale.ROOT).contains(query))))
                    filtered.add(recipe);
            }
            filtered.sort(Comparator.comparingInt((RecipeService.Recipe recipe) -> recipe.missing.size())
                    .thenComparing(Comparator.comparingInt((RecipeService.Recipe recipe) -> recipe.usedCount).reversed())
                    .thenComparing(recipe -> recipe.title.toLowerCase(Locale.ROOT)));
            model.clear();
            for (RecipeService.Recipe recipe : filtered) model.addElement(recipe);
            results.setCellRenderer(results.getCellRenderer());
            message.setText(filtered.isEmpty() ? "No matches. Try another name or filter."
                    : filtered.size() + (filtered.size() == 1 ? " recipe" : " recipes") + " · tap one for ingredients and steps.");
            if (keepDetail) {
                for (RecipeService.Recipe recipe : all) if (recipe.id == previousId) { openRecipe(recipe); return; }
            }
            showingDetail = false; current = null; currentDetails = null;
            screens.show(content, "results");
        } catch (IOException invalidData) {
            message.setText("Couldn't load recipes. Try another search.");
        }
    }

    private void openRecipe(RecipeService.Recipe recipe) {
        if (recipe == null) return;
        try {
            RecipeService.RecipeDetails details = service().getDetails(recipe.id);
            current = recipe; showingDetail = true;
            recipeTitle.setText(recipe.title);
            updateCounts();
            displayRecipe(details);
            shop.setEnabled(true);
            results.setSelectedValue(recipe, true);
            screens.show(content, "detail");
            detailScroll.getVerticalScrollBar().setValue(0);
        } catch (IOException invalidData) {
            AppScreens.message(this, "Recipe unavailable", "Return to the list and choose another recipe.");
        }
    }
    
    private void displayRecipe(RecipeService.RecipeDetails full) {
        currentDetails = full;
        recipeMeta.setText("Ready in " + full.minutes + " min   •   Serves " + full.servings);
        String text = full.instructions == null ? "" : full.instructions.trim();

        StringBuilder ingredientBlock = new StringBuilder("Ingredients:\n");
        if (full.ingredients == null || full.ingredients.isEmpty()) {
            ingredientBlock.append("• None listed");
        } else {
            for (String name : full.ingredients) {
                boolean inPantry = current != null && current.used.contains(name);
                ingredientBlock.append("• ").append(name)
                               .append(inPantry ? " — in pantry" : " — to buy")
                               .append("\n");
            }
        } 
        
        instructions.setText(ingredientBlock.toString().trim()
                + "\n\nInstructions:\n" + (text.isEmpty() ? "No instructions are bundled for this recipe." : text)
                + "\n\nNote: Pantry matches use names. Check amounts and ingredient labels.");
        instructions.setCaretPosition(0);
        
    }
    
    private void addMissing() {
        if (current == null || currentDetails == null || data == null) return;

        JPanel body = AppScreens.form();
        List<JCheckBox> boxes = new ArrayList<>();

        for (String raw : currentDetails.ingredients) {
            String name = raw.trim();
            if (name.isEmpty()) continue;

            boolean inPantry = current.used.contains(name);
            boolean inShopping = data.shoppingItems.stream().anyMatch(x -> Food.shoppingName(x).equalsIgnoreCase(name));

            String label = name;
            if (inPantry && inShopping) label += " (in pantry & shopping list)";
            else if (inPantry) label += " (in pantry)";
            else if (inShopping) label += " (on shopping list)";

            JCheckBox box = new JCheckBox(label, !inPantry && !inShopping);
            box.setActionCommand(name); 
            box.setOpaque(false);
            box.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 15));
            box.setAlignmentX(Component.LEFT_ALIGNMENT);

            boxes.add(box);
            body.add(box);
            body.add(Box.createVerticalStrut(8));
        }

        AppScreens.showForm(this, "Add ingredients to Shopping", body, "Add selected", () -> {
            List<String> added = new ArrayList<>();
            for (JCheckBox box : boxes) {
                if (box.isSelected()) {
                    String name = box.getActionCommand();
                    if (data.shoppingItems.stream().noneMatch(x -> Food.shoppingName(x).equalsIgnoreCase(name))) {
                        data.shoppingItems.add(AppData.encode(name));
                        added.add(name);
                    }
                }
            }
            AppScreens.message(this, "Shopping updated", added.isEmpty()
                    ? "No new ingredients were added."
                    : "Added to Shopping:\n• " + String.join("\n• ", added));
            return null;
        });
    }

}
