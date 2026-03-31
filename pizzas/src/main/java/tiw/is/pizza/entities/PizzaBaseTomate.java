package tiw.is.pizza.entities;

import jakarta.persistence.Entity;
import java.util.List;

/**
 * Pizza base tomate, avec un prix de base fixe.
 */
@Entity
public class PizzaBaseTomate extends Pizza {
    private final float basePrice = 2;

    /**
     * Pour JPA + constructeur appelé par le menu pour créer une pizza vide.
     */
    public PizzaBaseTomate() {
        super();
    }

    public PizzaBaseTomate(String name, List<Ingredient> ingredients) {
        super(name, ingredients);
    }

    public PizzaBaseTomate(List<Ingredient> ingredients) {
        super(ingredients);
    }

    @Override
    public String getBase() {
        return "tomate";
    }

    @Override
    protected float getBasePrice() {
        return basePrice;
    }
}
