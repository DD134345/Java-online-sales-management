package freshlink.controller;

import freshlink.database.dao.RecipeDAO;
import freshlink.database.model.Recipe;
import freshlink.database.model.RecipeIngredient;

import java.sql.SQLException;
import java.util.ArrayList;

/**
 * "Hôm nay ăn gì?" ("What should we eat today?"): recipes and "add all ingredients to the cart".
 *
 * Controller tier (tier 2) of the MVC 3-tier design. Called by RecipePanel (UI tier);
 * it calls RecipeDAO (Database tier) and reuses CartController, so the cart rules
 * (customer only, product sold, enough stock) are written once and checked here too.
 *
 * Pattern used in every method: call the DAO inside try, and turn a SQLException (a technical
 * database error) into a ShopException with a message the user can read.
 */
public class RecipeController {

    private final RecipeDAO recipeDAO = new RecipeDAO();               // SQL for recipes
    private final CartController cartController = new CartController(); // reused to add products to the cart

    /**
     * All recipes for the recipe screen.
     *
     * @return every recipe sorted by title
     * @throws ShopException if the database cannot be reached
     */
    public ArrayList<Recipe> getRecipes() throws ShopException {
        try {
            return recipeDAO.findAll();
        } catch (SQLException e) {
            // technical error -> message "cannot connect to the database: ..."
            throw ShopException.database(e);
        }
    }

    /**
     * Recipes whose title or description contains the keyword (search box of the recipe screen).
     *
     * @param keyword text typed by the user
     * @return matching recipes
     * @throws ShopException if the database cannot be reached
     */
    public ArrayList<Recipe> search(String keyword) throws ShopException {
        try {
            return recipeDAO.search(keyword);
        } catch (SQLException e) {
            throw ShopException.database(e);
        }
    }

    /**
     * The ingredients of a recipe (shown in a table next to the instructions).
     *
     * @param recipe the chosen recipe
     * @return its ingredients
     * @throws ShopException if the database cannot be reached
     */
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
     *
     * @param recipe the chosen recipe
     * @return the names of the ingredients that were added
     * @throws ShopException if nothing at all could be added, if the user is not a customer
     *                       or if the database cannot be reached
     */
    public ArrayList<String> addIngredientsToCart(Recipe recipe) throws ShopException {
        ArrayList<String> added = new ArrayList<>();
        // go through every ingredient of the recipe (enhanced for loop)
        for (RecipeIngredient ing : getIngredients(recipe)) {
            // only ingredients linked to a product of the shop can be bought
            if (ing.isSoldInShop()) {
                try {
                    // the overloaded add(id, name, quantity) of CartController checks the role and the stock
                    cartController.add(ing.getProductId(), ing.getName(), 1);
                    added.add(ing.getName());
                } catch (ShopException e) {
                    // not enough stock for this one: skip it, add the others
                }
            }
        }
        // nothing added at all -> tell the user
        // "Không thêm được nguyên liệu nào vào giỏ" = "no ingredient could be added to the cart"
        if (added.isEmpty()) {
            throw new ShopException("Không thêm được nguyên liệu nào vào giỏ");
        }
        // the UI shows this list in a message ("added: ...")
        return added;
    }
}
