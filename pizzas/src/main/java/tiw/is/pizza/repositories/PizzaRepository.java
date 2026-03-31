package tiw.is.pizza.repositories;

import jakarta.persistence.EntityManager;
import tiw.is.context.Context;
import tiw.is.pizza.entities.Pizza;
import tiw.is.pizza.exceptions.MustBeInTransactionException;
import tiw.is.annotations.data;

import java.util.List;

@data(name = "PizzaRepository", category = "repository-components", componentConfig = "class-name")
public class PizzaRepository {
    protected EntityManager em;

    public PizzaRepository() {}

    public PizzaRepository(Context context) {
        this.em = (EntityManager) context.lookup("/application/persistence/EntityManager");
    }

    /**
     * Cherche une pizza par son identifiant.
     * @param id l'identifiant de la pizza cherchée
     * @return une instance d'<code>Pizza</code> en base avec cet identifiant
     */
    public Pizza findById(int id) {
        return em.find(Pizza.class, id);
    }

    /**
     * Sauvegarde une pizza.
     * @param pizza La pizza à sauvegarder
     * @return La pizza sauvegardée
     */
    public Pizza save(Pizza pizza) {
        if (!em.getTransaction().isActive()) {
            throw new MustBeInTransactionException();
        }
        if (em.contains(pizza)) {
            return em.merge(pizza);
        } else {
            em.persist(pizza);
            return pizza;
        }
    }

    public void remove(Pizza pizza) {
        em.remove(pizza);
    }

    public void remove(int id) {
        em.remove(findById(id));
    }

    public List<Pizza> findAll() {
        return em.createQuery("SELECT p FROM Pizza p", Pizza.class).getResultList();
    }

    public  List<Pizza> findByIngredientName(String name) {
        return null;
    }
}
