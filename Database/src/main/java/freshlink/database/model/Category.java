package freshlink.database.model;

/** A product category. parentId is null for a main category, e.g. "Thịt, cá, trứng, hải sản". */
public class Category {

    private int categoryId;
    private Integer parentId;
    private String name;

    public Category(int categoryId, Integer parentId, String name) {
        this.categoryId = categoryId;
        this.parentId = parentId;
        this.name = name;
    }

    public boolean isMainCategory() {
        return parentId == null;
    }

    public int getCategoryId() { return categoryId; }
    public Integer getParentId() { return parentId; }
    public String getName() { return name; }

    /** Sub-categories are indented, so a JList shows the tree. */
    @Override
    public String toString() {
        return isMainCategory() ? name : "      " + name;
    }
}
