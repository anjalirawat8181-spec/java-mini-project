// File: src/Category.java
public class Category {
    private int id;
    private String name;

    public Category(int id, String name) {
        this.id = id;
        this.name = name;
    }

    public int getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    // This is VERY important!
    // The ComboBox will use this method to display the category name in the dropdown.
    @Override
    public String toString() {
        return name;
    }
}