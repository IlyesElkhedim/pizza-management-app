package tiw.is.pizza.entities;

import jakarta.persistence.*;

/**
 * Un ingrédient qu'on peut mettre sur une pizza.
 * Un ingrédient a un nom (qu'on retrouve sur le menu) et un prix, utilisé pour le calcul du prix de la pizza.
 */
@Entity
public class Ingredient {
    @Id
    private String name;
    private float price;

    /**
     * Pour JPA.
     */
    public Ingredient() {
    }

    public Ingredient(String name, float price) {
        this.name = name;
        this.setPrice(price);
    }

    public String getName() {
        return name;
    }

    public void setPrice(float price) {
        this.price = price;
    }

    public float getPrice() {
        return this.price;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (o == null || getClass() != o.getClass()) {
            return false;
        }
        Ingredient ingredient = (Ingredient) o;
        return this.name.equals(ingredient.name);
    }

    @Override
    public int hashCode() {
        return this.name.hashCode();
    }

    @Override
    public String toString() {
        return this.name;
    }
}
