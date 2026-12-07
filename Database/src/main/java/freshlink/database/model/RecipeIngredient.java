package freshlink.database.model;

/**
 * One ingredient of a recipe. productId is null when the shop does not sell it.
 *
 * Database tier (tier 3), model class. One object = one row of the table recipe_ingredients.
 * RecipeDAO.getIngredients(...) creates them; RecipeController uses productId to add the
 * ingredient to the cart ("add all ingredients to cart").
 *
 * OOP concepts shown: encapsulation, and the wrapper class Integer so that productId can be null
 * (a primitive int could not express "not sold in the shop", e.g. for salt or water).
 */
public class RecipeIngredient {

    private String name;        // ingredient name, e.g. "Cá lóc" (snakehead fish)
    private String amount;      // free text amount, e.g. "500g" or "2 trái" (2 pieces)
    private Integer productId;  // the matching product in the shop, or null if the shop does not sell it

    /**
     * Creates an ingredient object (used by RecipeDAO).
     *
     * @param name      ingredient name
     * @param amount    amount needed, as text
     * @param productId id of the product in the shop, or null
     */
    public RecipeIngredient(String name, String amount, Integer productId) {
        // copy the parameters into the private fields
        this.name = name;
        this.amount = amount;
        this.productId = productId;
    }

    /** @return true if the shop sells this ingredient, so it can be put into the cart */
    public boolean isSoldInShop() {
        return productId != null;
    }

    // ---- Getters (read-only object) ----
    /** Getter: returns name: ingredient name, e.g. "Cá lóc" (snakehead fish). */
    public String getName() { return name; }
    /** Getter: returns amount: free text amount, e.g. "500g" or "2 trái" (2 pieces). */
    public String getAmount() { return amount; }
    /** Getter: returns productId: the matching product in the shop, or null if the shop does not sell it. */
    public Integer getProductId() { return productId; }
}
