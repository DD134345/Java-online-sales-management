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

/** "Hôm nay ăn gì?": recipes, their ingredients and steps, add all ingredients to the cart. */
public class RecipePanel extends JPanel implements Refreshable {

    private final RecipeController recipeController = new RecipeController();
    private final DefaultListModel<Recipe> listModel = new DefaultListModel<>();
    private final JList<Recipe> recipeList = new JList<>(listModel);
    private final JTextField searchField = new JTextField(14);
    private final JLabel titleLabel = UI.title("Hôm nay ăn gì?");
    private final JLabel infoLabel = new JLabel(" ");
    private final JTable ingredientTable = UI.table("Nguyên liệu", "Lượng", "Có bán ở FreshLink");
    private final JTextArea stepsArea = new JTextArea(8, 40);

    public RecipePanel() {
        super(new BorderLayout());
        setBorder(UI.padding(10));
        recipeList.setFixedCellHeight(32);
        recipeList.addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                showRecipe(recipeList.getSelectedValue());
            }
        });
        JPanel left = new JPanel(new BorderLayout(0, 6));
        JPanel search = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 0));
        JButton searchButton = UI.plainButton("Tìm");
        searchButton.addActionListener(e -> search());
        searchField.addActionListener(e -> search());
        search.add(searchField);
        search.add(searchButton);
        left.add(search, BorderLayout.NORTH);
        left.add(UI.scroll(recipeList), BorderLayout.CENTER);

        stepsArea.setEditable(false);
        stepsArea.setLineWrap(true);
        stepsArea.setWrapStyleWord(true);
        JPanel top = new JPanel(new GridLayout(2, 1));
        top.add(titleLabel);
        top.add(infoLabel);
        JPanel ingredients = new JPanel(new BorderLayout());
        ingredients.setBorder(UI.titled("Nguyên liệu"));
        ingredients.add(UI.scroll(ingredientTable));
        JPanel steps = new JPanel(new BorderLayout());
        steps.setBorder(UI.titled("Cách làm"));
        steps.add(UI.scroll(stepsArea));
        JPanel middle = new JPanel(new GridLayout(2, 1, 0, 6));
        middle.add(ingredients);
        middle.add(steps);
        JButton addButton = UI.button("Thêm nguyên liệu vào giỏ");
        addButton.addActionListener(e -> addIngredients());
        JPanel bottom = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        bottom.add(addButton);

        JPanel right = new JPanel(new BorderLayout(0, 6));
        right.add(top, BorderLayout.NORTH);
        right.add(middle, BorderLayout.CENTER);
        right.add(bottom, BorderLayout.SOUTH);
        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, left, right);
        split.setDividerLocation(260);
        add(split, BorderLayout.CENTER);
    }

    @Override
    public void refresh() {
        if (listModel.isEmpty()) {
            try {
                fill(recipeController.getRecipes());
            } catch (ShopException e) {
                UI.error(this, e);
            }
        }
    }

    private void search() {
        try {
            fill(recipeController.search(searchField.getText()));
        } catch (ShopException e) {
            UI.error(this, e);
        }
    }

    private void fill(ArrayList<Recipe> recipes) {
        listModel.clear();
        for (Recipe r : recipes) {
            listModel.addElement(r);
        }
        if (!recipes.isEmpty()) {
            recipeList.setSelectedIndex(0);
        }
    }

    private void showRecipe(Recipe r) {
        if (r == null) {
            return;
        }
        titleLabel.setText(r.getTitle());
        infoLabel.setText("<html>" + r.getDescription() + "<br>Thời gian: " + r.getCookTime() + " phút  -  "
                + r.getServings() + " người ăn</html>");
        stepsArea.setText(r.getInstructions());
        stepsArea.setCaretPosition(0);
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

    private void addIngredients() {
        Recipe r = recipeList.getSelectedValue();
        if (r == null) {
            return;
        }
        try {
            ArrayList<String> added = recipeController.addIngredientsToCart(r);
            UI.info(this, "Đã thêm vào giỏ: " + String.join(", ", added));
        } catch (ShopException e) {
            UI.error(this, e);
        }
    }
}
