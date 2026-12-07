package freshlink.ui;

import freshlink.controller.RecipeController;
import freshlink.controller.ShopException;
import freshlink.database.model.Recipe;
import freshlink.database.model.RecipeIngredient;

import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JSplitPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.util.ArrayList;

/**
 * "Hôm nay ăn gì?" ("What should we eat today?"): recipes, their ingredients and steps,
 * add all ingredients to the cart.
 *
 * UI/UX tier (tier 1, the View) of the MVC 3-tier design. A tab of the customer's main window.
 * It only calls RecipeController (Controller tier), which reads the recipes and, for the button,
 * reuses CartController to put the ingredients into the cart.
 *
 * Swing / OOP concepts shown:
 * - extends JPanel, implements Refreshable;
 * - a JList backed by a DefaultListModel of Recipe objects (the list shows Recipe.toString() = the title);
 * - JSplitPane (list on the left, details on the right), BorderLayout, GridLayout, FlowLayout;
 * - lambda listeners for the list selection, the search box and the buttons.
 */
public class RecipePanel extends JPanel implements Refreshable {

    private final RecipeController recipeController = new RecipeController();   // Controller tier
    private final DefaultListModel<Recipe> listModel = new DefaultListModel<>(); // data of the list
    private final JList<Recipe> recipeList = new JList<>(listModel);             // list of recipe titles
    private final JTextField searchField = new JTextField(14);                   // search box
    private final JLabel titleLabel = UI.title("Hôm nay ăn gì?");                // title of the chosen recipe
    private final JLabel infoLabel = new JLabel(" ");                            // description, time, servings
    // ingredient table; columns: ingredient, amount, "sold at FreshLink?"
    private final JTable ingredientTable = UI.table("Nguyên liệu", "Lượng", "Có bán ở FreshLink");
    private final JTextArea stepsArea = new JTextArea(8, 40);                    // the cooking steps

    /** Builds the screen: recipe list on the left, details and the "add to cart" button on the right. */
    public RecipePanel() {
        super(new BorderLayout());
        setBorder(UI.padding(10));
        recipeList.setFixedCellHeight(32);
        // when a recipe is selected (and the selection has finished changing), show it
        recipeList.addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                showRecipe(recipeList.getSelectedValue());
            }
        });
        // ---- left side: search box + "Tìm" (Search) button on top, list below ----
        JPanel left = new JPanel(new BorderLayout(0, 6));
        JPanel search = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 0));
        JButton searchButton = UI.plainButton("Tìm");
        // button click or Enter in the box -> search
        searchButton.addActionListener(e -> search());
        searchField.addActionListener(e -> search());
        search.add(searchField);
        search.add(searchButton);
        left.add(search, BorderLayout.NORTH);
        left.add(UI.scroll(recipeList), BorderLayout.CENTER);

        // ---- right side ----
        // the steps text: read-only, wraps at word boundaries
        stepsArea.setEditable(false);
        stepsArea.setLineWrap(true);
        stepsArea.setWrapStyleWord(true);
        // top: title and info line (GridLayout 2 rows)
        JPanel top = new JPanel(new GridLayout(2, 1));
        top.add(titleLabel);
        top.add(infoLabel);
        // box "Nguyên liệu" (Ingredients) with the table
        JPanel ingredients = new JPanel(new BorderLayout());
        ingredients.setBorder(UI.titled("Nguyên liệu"));
        ingredients.add(UI.scroll(ingredientTable));
        // box "Cách làm" (How to cook) with the steps
        JPanel steps = new JPanel(new BorderLayout());
        steps.setBorder(UI.titled("Cách làm"));
        steps.add(UI.scroll(stepsArea));
        // the two boxes one above the other, equal height
        JPanel middle = new JPanel(new GridLayout(2, 1, 0, 6));
        middle.add(ingredients);
        middle.add(steps);
        // button "Thêm nguyên liệu vào giỏ" (add the ingredients to the cart)
        JButton addButton = UI.button("Thêm nguyên liệu vào giỏ");
        addButton.addActionListener(e -> addIngredients());
        JPanel bottom = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        bottom.add(addButton);

        // assemble the right side
        JPanel right = new JPanel(new BorderLayout(0, 6));
        right.add(top, BorderLayout.NORTH);
        right.add(middle, BorderLayout.CENTER);
        right.add(bottom, BorderLayout.SOUTH);
        // split pane: left list (260 px), right details
        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, left, right);
        split.setDividerLocation(260);
        add(split, BorderLayout.CENTER);
    }

    /** From Refreshable: loads all recipes the first time the tab is opened (recipes do not change). */
    @Override
    public void refresh() {
        // only when the list is still empty, so the user's search result is kept when coming back
        if (listModel.isEmpty()) {
            try {
                fill(recipeController.getRecipes());
            } catch (ShopException e) {
                UI.error(this, e);
            }
        }
    }

    /** Shows the recipes that match the search text. */
    private void search() {
        try {
            fill(recipeController.search(searchField.getText()));
        } catch (ShopException e) {
            UI.error(this, e);
        }
    }

    /**
     * Puts recipes into the list and selects the first one.
     *
     * @param recipes the recipes to show
     */
    private void fill(ArrayList<Recipe> recipes) {
        listModel.clear();
        for (Recipe r : recipes) {
            listModel.addElement(r);
        }
        // selecting the first item fires the selection listener, which shows it on the right
        if (!recipes.isEmpty()) {
            recipeList.setSelectedIndex(0);
        }
    }

    /**
     * Shows one recipe on the right: title, info, steps and ingredients.
     *
     * @param r the selected recipe (null when the list became empty)
     */
    private void showRecipe(Recipe r) {
        if (r == null) {
            return;
        }
        titleLabel.setText(r.getTitle());
        // HTML label with two lines: description, then "Thời gian: X phút - Y người ăn"
        // ("time: X minutes - for Y people")
        infoLabel.setText("<html>" + r.getDescription() + "<br>Thời gian: " + r.getCookTime() + " phút  -  "
                + r.getServings() + " người ăn</html>");
        stepsArea.setText(r.getInstructions());
        stepsArea.setCaretPosition(0);   // scroll the steps back to the top
        // fill the ingredient table from the Controller; "Có" = yes, "—" = not sold
        try {
            UI.model(ingredientTable).setRowCount(0);
            for (RecipeIngredient i : recipeController.getIngredients(r)) {
                UI.model(ingredientTable).addRow(new Object[] {i.getName(), i.getAmount(),
                        i.isSoldInShop() ? "Có" : "—"});
            }
        } catch (ShopException e) {
            UI.error(this, e);
        }
    }

    /** The button "add ingredients to cart": the Controller adds every ingredient the shop sells. */
    private void addIngredients() {
        Recipe r = recipeList.getSelectedValue();
        if (r == null) {
            return;
        }
        try {
            ArrayList<String> added = recipeController.addIngredientsToCart(r);
            // "Đã thêm vào giỏ: ..." = "added to the cart: ..." (names joined with commas)
            UI.info(this, "Đã thêm vào giỏ: " + String.join(", ", added));
        } catch (ShopException e) {
            UI.error(this, e);
        }
    }
}
