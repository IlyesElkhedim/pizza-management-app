package tiw.is.pizza.exceptions;

import tiw.is.pizza.entities.Pizza;

public class PizzaAlreadyCookedException extends Exception {
    public PizzaAlreadyCookedException(Pizza pizza) {
        super("Vous ne pouvez plus changer, " +
                (pizza == null ? "une pizza" : "la pizza " + pizza) +
                " est déjà prête.");
    }
}
