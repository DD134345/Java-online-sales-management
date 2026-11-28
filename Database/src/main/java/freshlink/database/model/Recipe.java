package freshlink.database.model;

/** A cooking recipe of "Hôm nay ăn gì?". cookTime is in minutes. */
public class Recipe {

    private int recipeId;
    private String title;
    private String description;
    private String instructions;
    private int cookTime;
    private int servings;

    public Recipe(int recipeId, String title, String description, String instructions, int cookTime, int servings) {
        this.recipeId = recipeId;
        this.title = title;
        this.description = description;
        this.instructions = instructions;
        this.cookTime = cookTime;
        this.servings = servings;
    }

    public int getRecipeId() { return recipeId; }
    public String getTitle() { return title; }
    public String getDescription() { return description; }
    public String getInstructions() { return instructions; }
    public int getCookTime() { return cookTime; }
    public int getServings() { return servings; }

    @Override
    public String toString() {
        return title;
    }
}
