package tiw.is.pizza.entities;

import jakarta.persistence.Entity;
import java.util.List;

/**
 * Pizza à base de crème fraîche.
 * Comme le prix des produits laitiers varie plus que celui des légumes, le prix de base est ajustable.
 */
@Entity
public class PizzaBaseCreme extends Pizza {
   private final float basePrice = 3;

    /**
     * Pour JPA + constructeur appelé par le menu pour créer une pizza vide.
     */
    public PizzaBaseCreme() {
        super();
    }

    public PizzaBaseCreme(String name, List<Ingredient> ingredients) {
        super(name, ingredients);
    }

    public PizzaBaseCreme(List<Ingredient> ingredients) {
        super(ingredients);
    }

    @Override
    public String getBase() {
        return "crème";
    }

    @Override
    protected float getBasePrice() {
        return basePrice;
    }
}
