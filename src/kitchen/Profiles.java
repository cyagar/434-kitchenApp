package kitchen;

import java.awt.*;
import java.util.*;
import javax.swing.*;
import javax.swing.border.EmptyBorder;

// Profiles, select a household member, then edit their details.
public class Profiles extends JPanel {
    private static final long serialVersionUID = 1L;
    private AppData data;
    private int selectedIndex = -1;
    private JButton removeButton;

    private final CardLayout screens = new CardLayout();
    private final JPanel content = new JPanel(screens);
    private final JPanel memberCards = AppScreens.form();
    private final JTextField nameField = new JTextField();
    private static final String[] ALLERGIES = {
            "Peanuts", "Tree nuts", "Milk", "Eggs", "Wheat", "Soy", "Fish", "Shellfish", "Sesame"
    };
    private static final String[] DIETS = {
            "Vegetarian", "Vegan", "Pescatarian", "Gluten-free", "Dairy-free", "Egg-free",
            "Nut-free", "Halal", "Kosher", "No seafood", "No beef", "No red meat"
    };
    private final JPanel allergiesChoices = new JPanel(new GridLayout(0, 2, 8, 8));
    private final JPanel dietChoices = new JPanel(new GridLayout(0, 2, 8, 8));
    private final JLabel editingTitle = new JLabel("Person details");
    private JScrollPane editScroll;

    public Profiles() {
        setLayout(new BorderLayout());
        setBorder(new EmptyBorder(12, 12, 12, 12));

        JPanel landing = new JPanel(new BorderLayout(10, 12));
        JPanel top = new JPanel();
        top.setLayout(new BoxLayout(top, BoxLayout.Y_AXIS));
        JLabel title = new JLabel("Household members");
        title.setFont(title.getFont().deriveFont(Font.BOLD, 18f));
        title.setAlignmentX(Component.LEFT_ALIGNMENT);
        top.add(title);
        top.add(Box.createVerticalStrut(6));
        WrapText hint = new WrapText("Tap a person's name to add or change their allergies and dietary restrictions.");
        hint.setAlignmentX(Component.LEFT_ALIGNMENT);
        top.add(hint);
        landing.add(top, BorderLayout.NORTH);
        memberCards.setBorder(new EmptyBorder(4, 2, 4, 2));
        JScrollPane memberScroll = new JScrollPane(memberCards);
        memberScroll.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        memberScroll.setBorder(BorderFactory.createEmptyBorder());
        memberScroll.getVerticalScrollBar().setUnitIncrement(16);
        landing.add(memberScroll, BorderLayout.CENTER);

        JButton addPerson = new RoundedButton("+ Add a person");
        addPerson.addActionListener(e -> addPerson());
        landing.add(addPerson, BorderLayout.SOUTH);

        JPanel editor = new JPanel(new BorderLayout(0, 12));
        JPanel header = new JPanel(new BorderLayout(10, 4));
        JButton back = new RoundedButton("\u2190 Back");
        back.addActionListener(e -> goBack());
        header.add(back, BorderLayout.WEST);
        editingTitle.setFont(editingTitle.getFont().deriveFont(Font.BOLD, 17f));
        header.add(editingTitle, BorderLayout.CENTER);
        editor.add(header, BorderLayout.NORTH);

        JPanel fields = AppScreens.form();
        fields.setBorder(new EmptyBorder(4, 2, 10, 6));
        addHeading(fields, "Name");
        nameField.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        nameField.setPreferredSize(new Dimension(220, 40));
        fields.add(nameField);
        fields.add(Box.createVerticalStrut(20));

        addHeading(fields, "Allergies");
        addDescription(fields, "Select all that apply. Leave everything unchecked if none.");
        configureChecklist(allergiesChoices);
        fields.add(allergiesChoices);
        fields.add(Box.createVerticalStrut(20));

        addHeading(fields, "Dietary restrictions");
        addDescription(fields, "Select all that apply.");
        configureChecklist(dietChoices);
        fields.add(dietChoices);
        fields.add(Box.createVerticalStrut(15));
        addDescription(fields, "\u26A0 Pantry alerts are possible matches based on names. Always check full ingredient labels.");

        editScroll = new JScrollPane(fields);
        editScroll.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        editScroll.setBorder(BorderFactory.createEmptyBorder());
        editScroll.getVerticalScrollBar().setUnitIncrement(16);
        editor.add(editScroll, BorderLayout.CENTER);

        JPanel actions = new JPanel(new GridLayout(1, 2, 9, 0));
        JButton save = new RoundedButton("Save changes");
        JButton remove = new RoundedButton("Remove person");
        remove.setForeground(new Color(160, 43, 43));
        remove.setBackground(new Color(253, 236, 234));
        removeButton = remove;
        save.addActionListener(e -> savePerson());
        remove.addActionListener(e -> removePerson());
        actions.add(save);
        actions.add(remove);
        editor.add(actions, BorderLayout.SOUTH);

        content.add(landing, "members");
        content.add(editor, "details");
        add(content, BorderLayout.CENTER);
        screens.show(content, "members");
    }

    private static void configureChecklist(JPanel panel) {
        panel.setBackground(Color.WHITE);
        panel.setOpaque(false);
        panel.setAlignmentX(Component.LEFT_ALIGNMENT);
    }

    // Preserves old custom choices as extra checkboxes when opening an existing profile.
    private static void populateChecklist(JPanel panel, String[] standard, String saved) {
        panel.removeAll();
        LinkedHashMap<String, String> choices = new LinkedHashMap<>();
        for (String option : standard) choices.put(optionKey(option), option);
        for (String stored : saved.split("[,;\n]+")) {
            String value = stored.trim();
            if (!value.isEmpty()) choices.putIfAbsent(optionKey(value), value);
        }
        Set<String> checked = optionSet(saved);
        for (Map.Entry<String, String> option : choices.entrySet()) {
            JCheckBox box = new JCheckBox(option.getValue(), checked.contains(option.getKey()));
            box.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 15));
            box.setOpaque(false);
            box.setFocusPainted(false);
            panel.add(box);
        }
        int height = ((panel.getComponentCount() + 1) / 2) * 38;
        panel.setPreferredSize(new Dimension(290, height));
        panel.setMaximumSize(new Dimension(Integer.MAX_VALUE, height));
        panel.revalidate();
        panel.repaint();
    }

    private static String optionKey(String text) {
        return text.trim().toLowerCase(Locale.ROOT).replace('-', ' ').replaceAll("\\s+", " ");
    }

    private static Set<String> optionSet(String csv) {
        Set<String> result = new LinkedHashSet<>();
        for (String option : csv.split("[,;\n]+")) {
            if (!option.trim().isEmpty()) result.add(optionKey(option));
        }
        return result;
    }

    private static String selectedOptions(JPanel panel) {
        java.util.List<String> selected = new ArrayList<>();
        for (Component component : panel.getComponents()) {
            JCheckBox box = (JCheckBox) component;
            if (box.isSelected()) selected.add(box.getText());
        }
        return String.join(", ", selected);
    }

    private static void addHeading(JPanel column, String text) {
        JLabel label = new JLabel(text);
        label.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 15));
        label.setAlignmentX(Component.LEFT_ALIGNMENT);
        column.add(label);
        column.add(Box.createVerticalStrut(7));
    }

    private static void addDescription(JPanel column, String text) {
        WrapText description = new WrapText(text);
        description.setAlignmentX(Component.LEFT_ALIGNMENT);
        column.add(description);
        column.add(Box.createVerticalStrut(8));
    }

    public void setAppData(AppData data) { this.data = data; refreshData(); }

    public void refreshData() {
        memberCards.removeAll();
        if (data == null || data.profiles.isEmpty()) {
            addDescription(memberCards, "No people yet. Add someone to set their food preferences.");
        } else {
            for (int i = 0; i < data.profiles.size(); i++) {
                final int index = i;
                String[] values = unpack(data.profiles.get(i));
                JButton button = new RoundedButton(values[0] + "   \u203a");
                button.setHorizontalAlignment(SwingConstants.LEFT);
                button.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 16));
                button.setMaximumSize(new Dimension(Integer.MAX_VALUE, 60));
                button.setPreferredSize(new Dimension(260, 54));
                button.setAlignmentX(Component.LEFT_ALIGNMENT);
                button.setToolTipText("Open preferences for " + values[0]);
                button.addActionListener(e -> openPerson(index));
                memberCards.add(button);
                memberCards.add(Box.createVerticalStrut(9));
            }
        }
        memberCards.revalidate();
        memberCards.repaint();
    }

    private static String[] unpack(String profile) {
        String[] parts = AppData.fields(profile);
        return new String[]{parts.length > 0 ? parts[0] : "",
                parts.length > 1 ? parts[1] : "",
                parts.length > 2 ? parts[2] : ""};
    }
    private static String pack(String name, String allergies, String diet) {
        return AppData.join(name, allergies, diet);
    }

    private void openPerson(int index) {
        if (data == null || index < 0 || index >= data.profiles.size()) return;
        selectedIndex = index;
        removeButton.setEnabled(true);
        String[] values = unpack(data.profiles.get(index));
        nameField.setText(values[0]);
        populateChecklist(allergiesChoices, ALLERGIES, values[1]);
        populateChecklist(dietChoices, DIETS, values[2]);
        editingTitle.setText("Edit " + values[0]);
        screens.show(content, "details");
        editScroll.getVerticalScrollBar().setValue(0);
    }

    private void goBack() {
        Runnable back = () -> {
            selectedIndex = -1;
            refreshData();
            screens.show(content, "members");
        };
        if (isDirty()) AppScreens.confirm(this, "Discard changes", "Discard unsaved changes?", back);
        else back.run();
    }

    private boolean isDirty() {
        if (data == null) return false;
        if (selectedIndex < 0) return !nameField.getText().trim().isEmpty()
                || !selectedOptions(allergiesChoices).isEmpty() || !selectedOptions(dietChoices).isEmpty();
        if (selectedIndex >= data.profiles.size()) return false;
        String[] values = unpack(data.profiles.get(selectedIndex));
        return !values[0].equals(nameField.getText().trim())
                || !optionSet(values[1]).equals(optionSet(selectedOptions(allergiesChoices)))
                || !optionSet(values[2]).equals(optionSet(selectedOptions(dietChoices)));
    }

    private void addPerson() {
        if (data == null) return;
        selectedIndex = -1;
        nameField.setText("");
        populateChecklist(allergiesChoices, ALLERGIES, "");
        populateChecklist(dietChoices, DIETS, "");
        editingTitle.setText("Add a person");
        removeButton.setEnabled(false);
        screens.show(content, "details");
        editScroll.getVerticalScrollBar().setValue(0);
    }

    private boolean validName(String name, int skipIndex) {
        if (name.isEmpty()) {
            AppScreens.message(this, "Check name", "Enter a name.");
            return false;
        }
        for (int i = 0; data != null && i < data.profiles.size(); i++) {
            if (i != skipIndex && unpack(data.profiles.get(i))[0].equalsIgnoreCase(name)) {
                AppScreens.message(this, "Check name", "That person is already in your household.");
                return false;
            }
        }
        return true;
    }

    private void savePerson() {
        if (data == null || selectedIndex >= data.profiles.size()) return;
        String name = nameField.getText().trim();
        String allergies = selectedOptions(allergiesChoices);
        String diet = selectedOptions(dietChoices);
        if (!validName(name, selectedIndex)) return;
        if (selectedIndex < 0) {
            data.profiles.add(pack(name, allergies, diet));
            selectedIndex = data.profiles.size() - 1;
        } else data.profiles.set(selectedIndex, pack(name, allergies, diet));
        refreshData();
        editingTitle.setText("Edit " + name);
        removeButton.setEnabled(true);
        AppScreens.message(this, "Preferences saved", "Saved preferences for " + name + ".");
    }

    private void removePerson() {
        if (data == null || selectedIndex < 0 || selectedIndex >= data.profiles.size()) return;
        String original = data.profiles.get(selectedIndex);
        String name = unpack(original)[0];
        AppScreens.confirm(this, "Remove person", "Remove " + name + " from the household?", () -> {
            data.profiles.remove(original);
            selectedIndex = -1;
            refreshData();
            screens.show(content, "members");
        });
    }

}
