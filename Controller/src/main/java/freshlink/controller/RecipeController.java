package freshlink.controller;

import freshlink.database.dao.RecipeDAO;
import freshlink.database.model.Recipe;
import freshlink.database.model.RecipeIngredient;

import java.sql.SQLException;
import java.util.ArrayList;

/** "Hôm nay ăn gì?": recipes and "add all ingredients to the cart". */
public class RecipeController {

    private final RecipeDAO recipeDAO = new RecipeDAO();
    private final CartController cartController = new CartController();

    public ArrayList<Recipe> getRecipes() throws ShopException {
        try {
            return recipeDAO.findAll();
        } catch (SQLException e) {
            throw ShopException.database(e);
        }
    }

    public ArrayList<Recipe> search(String keyword) throws ShopException {
        try {
            return recipeDAO.search(keyword);
        } catch (SQLException e) {
            throw ShopException.database(e);
        }
    }

    public ArrayList<RecipeIngredient> getIngredients(Recipe recipe) throws ShopException {
        try {
            return recipeDAO.getIngredients(recipe.getRecipeId());
        } catch (SQLException e) {
            throw ShopException.database(e);
        }
    }

    /**
     * Puts one of each ingredient that the shop sells into the cart.
     * Ingredients that cannot be added (not sold, out of stock) are skipped.
     * @return the names of the ingredients that were added
     */
    public ArrayList<String> addIngredientsToCart(Recipe recipe) throws ShopException {
        ArrayList<String> added = new ArrayList<>();
        for (RecipeIngredient ing : getIngredients(recipe)) {
            if (ing.isSoldInShop()) {
                try {
                    cartController.add(ing.getProductId(), ing.getName(), 1);
                    added.add(ing.getName());
                } catch (ShopException e) {
                    // not enough stock for this one: skip it, add the others
                }
            }
        }
        if (added.isEmpty()) {
            throw new ShopException("Không thêm được nguyên liệu nào vào giỏ");
        }
        return added;
    }
}
