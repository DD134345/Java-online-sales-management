package freshlink.database.model;

/** One ingredient of a recipe. productId is null when the shop does not sell it. */
public class RecipeIngredient {

    private String name;
    private String amount;
    private Integer productId;

    public RecipeIngredient(String name, String amount, Integer productId) {
        this.name = name;
        this.amount = amount;
        this.productId = productId;
    }

    public boolean isSoldInShop() {
        return productId != null;
    }

    public String getName() { return name; }
    public String getAmount() { return amount; }
    public Integer getProductId() { return productId; }
}
