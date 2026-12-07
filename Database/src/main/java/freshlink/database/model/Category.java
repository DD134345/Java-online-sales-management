package freshlink.database.model;

/**
 * A product category. parentId is null for a main category, e.g. "Thịt, cá, trứng, hải sản".
 * ("Meat, fish, eggs, seafood".) A sub-category has the id of its main category in parentId,
 * so the categories form a two-level tree (self-referencing foreign key in the table categories).
 *
 * Database tier (tier 3), model class. One object = one row of the table categories.
 * Read by ProductDAO; shown in the category menu of the shop window (through ProductController).
 *
 * OOP concepts shown: encapsulation (private fields + getters) and overriding toString().
 */
public class Category {

    private int categoryId;   // primary key categories.category_id
    private Integer parentId; // Integer (not int) so it can be null = main category
    private String name;      // name shown in the menu

    /**
     * Creates a category from one row of the table categories.
     *
     * @param categoryId primary key
     * @param parentId   id of the main category, or null if this is a main category
     * @param name       category name
     */
    public Category(int categoryId, Integer parentId, String name) {
        // copy the parameters into the private fields (this. = the field of this object)
        this.categoryId = categoryId;
        this.parentId = parentId;
        this.name = name;
    }

    /** @return true if this is a main category (it has no parent) */
    public boolean isMainCategory() {
        return parentId == null;
    }

    // ---- Getters (encapsulation: the private fields are read through these) ----
    /** Getter: returns categoryId: primary key categories.category_id. */
    public int getCategoryId() { return categoryId; }
    /** Getter: returns parentId: Integer (not int) so it can be null = main category. */
    public Integer getParentId() { return parentId; }
    /** Getter: returns name: name shown in the menu. */
    public String getName() { return name; }

    /** Sub-categories are indented, so a JList shows the tree. */
    @Override
    public String toString() {
        // conditional operator: main category -> name only, sub-category -> some spaces before the name
        return isMainCategory() ? name : "      " + name;
    }
}
