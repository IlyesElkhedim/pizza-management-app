package tiw.is.pizza.repositories;

import jakarta.persistence.EntityManager;
import tiw.is.context.Context;
import tiw.is.pizza.entities.Ingredient;
import tiw.is.pizza.exceptions.MustBeInTransactionException;
import tiw.is.annotations.data;

import java.util.Collection;
import java.util.List;

@data(name = "IngredientRepository", category = "repository-components", componentConfig = "class-name")
public class IngredientRepository {
    protected EntityManager em;

    public IngredientRepository() {}

    public IngredientRepository(Context context) {
        this.em = (EntityManager) context.lookup("/application/persistence/EntityManager");
    }
    /**
     * Sauvegarde un ingrédient.
     * @param ingredient L'ingrédient à sauvegarder
     * @return L'ingrédient sauvegardé
     */
    public Ingredient save(Ingredient ingredient) {
        if (!em.getTransaction().isActive()) {
            throw new MustBeInTransactionException();
        }
        if (em.contains(ingredient)) {
            return em.merge(ingredient);
        } else {
            em.persist(ingredient);
            return ingredient;
        }
    }

    /**
     * Sauvegarde l'intégralité d'une liste d'ingrédients.
     * @param ingredients La liste d'ingrédients à sauvegarder
     */
    public void saveAll(Collection<Ingredient> ingredients) {
        ingredients.forEach(this::save);
    }

    /**
     * Supprime un ingrédient.
     * @param ingredient L'ingrédient à supprimer
     */
    public void remove(Ingredient ingredient) {
        if (!em.getTransaction().isActive()) {
            throw new MustBeInTransactionException();
        }
        em.remove(ingredient);
    }

    /**
     * Supprime un ingrédient par son nom.
     * @param name Le nom de l'ingrédient à supprimer
     */
    public void removeByName(String name) {
        Ingredient ingredient = em.find(Ingredient.class, name);
        if (ingredient != null) {
            remove(ingredient);
        }
    }

    /**
     * Cherche un ingrédient par son nom.
     * @param name le nom de l'ingrédient cherché
     * @return une instance d'<code>Ingredient</code> en base avec le même nom
     */
    public Ingredient findById(String name) {
        return em.find(Ingredient.class, name);
    }

    /**
     * Renvoie tous les ingrédients enregistrés.
     * @return Une liste contentnant tous les ingrédients persistés
     */
    public List<Ingredient> findAll() {
        return em.createQuery("SELECT i FROM Ingredient i", Ingredient.class).getResultList();
    }
}
