package freshlink.database.model;

/**
 * A cooking recipe of "Hôm nay ăn gì?" ("What should we eat today?"). cookTime is in minutes.
 *
 * Database tier (tier 3), model class. One Recipe object = one row of the table recipes.
 * Its ingredients are separate RecipeIngredient objects (table recipe_ingredients).
 * RecipeDAO reads recipes; RecipeController gives them to the RecipePanel screen, which can put
 * all ingredients sold in the shop into the cart with one click.
 *
 * OOP concepts shown: encapsulation (private fields, getters only, so a recipe cannot be changed
 * after it is read) and overriding toString().
 */
public class Recipe {

    private int recipeId;          // primary key recipes.recipe_id
    private String title;          // name of the dish, e.g. "Canh chua cá lóc"
    private String description;    // short description shown in the list
    private String instructions;   // the cooking steps (long text)
    private int cookTime;          // cooking time in minutes
    private int servings;          // number of people the recipe is for

    /**
     * Creates a recipe object from one database row (used by RecipeDAO).
     *
     * @param recipeId     primary key
     * @param title        dish name
     * @param description  short description
     * @param instructions cooking steps
     * @param cookTime     minutes
     * @param servings     number of people
     */
    public Recipe(int recipeId, String title, String description, String instructions, int cookTime, int servings) {
        // copy every parameter into its private field
        this.recipeId = recipeId;
        this.title = title;
        this.description = description;
        this.instructions = instructions;
        this.cookTime = cookTime;
        this.servings = servings;
    }

    // ---- Getters (read-only object: there are no setters) ----
    /** Getter: returns recipeId: primary key recipes.recipe_id. */
    public int getRecipeId() { return recipeId; }
    /** Getter: returns title: name of the dish, e.g. "Canh chua cá lóc". */
    public String getTitle() { return title; }
    /** Getter: returns description: short description shown in the list. */
    public String getDescription() { return description; }
    /** Getter: returns instructions: the cooking steps (long text). */
    public String getInstructions() { return instructions; }
    /** Getter: returns cookTime: cooking time in minutes. */
    public int getCookTime() { return cookTime; }
    /** Getter: returns servings: number of people the recipe is for. */
    public int getServings() { return servings; }

    /** The title is shown when a recipe is put into a JList / combo box. */
    @Override
    public String toString() {
        return title;
    }
}
