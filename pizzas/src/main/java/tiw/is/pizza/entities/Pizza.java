package tiw.is.pizza.entities;

import jakarta.persistence.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * Représente une pizza.
 * Cette classe est abstraite, car elle dépend de la "base" (aka crème ou tomate) étalée sur la pâte.
 * Une pizza peut être commandée à partir de la carte ou créée "sur mesure" (aka custom) par le client.
 * Chaque base a un prix de départ spécifique, qui sera indiqué dans les entities concrètes qui dérivent Pizza.
 * Une pizza possède un nom (indiqué sur la carte ou généré si la pizza est customisée) et une liste d'ingrédients.
 * Son prix est calculé à la volée en fonction de la base et de la liste d'ingrédients.
 */
@Entity
@Inheritance(strategy = InheritanceType.SINGLE_TABLE)
public abstract class Pizza {
    @Id
    //@GeneratedValue(strategy = GenerationType.IDENTITY)
    private final int id;
    private String name;

    @ManyToMany(cascade = {CascadeType.DETACH, CascadeType.MERGE, CascadeType.REFRESH,  CascadeType.PERSIST})
    private List<Ingredient> ingredients = new ArrayList<>();

    // Une date qui sera mise à jour pour indiquer quand la pizza sera prête.
    private LocalDateTime readyDate = null;
    // Le prix total de la pizza
    // Note : on ne persiste pas le champ, mais directement la valeur de getPrice()
    private float price;

    @Transient
    private final Logger logger = LoggerFactory.getLogger(Pizza.class);
    @Transient
    private static final int PREPARATION_DELAY = 5;

    /**
     * Pour JPA + constructeur appelé par ceux des sous-classes.
     */
    public Pizza() {
        // Pour permettre de les distinguer les instances
        this.id = Objects.hash(name, LocalDateTime.now().toString(), Math.random());
        this.setPrice();
    }

    /**
     * Création d'une pizza à partir de la carte.
     * @param name Nom de la pizza indiqué sur la carte
     * @param ingredients Liste d'ingrédients de la pizza
     */
    public Pizza(String name, List<Ingredient> ingredients) {
        this();
        this.name = name;
        this.ingredients.addAll(ingredients);
        this.setPrice();
    }

    /**
     * Création d'une pizza "custom" à partir d'une base et d'une liste d'ingrédients.
     */
    public Pizza(List<Ingredient> ingredients) {
        this();
        this.setCustomName();
        this.ingredients.addAll(ingredients);
        this.setPrice();
    }

    /**
     * Méthode abstraite permettant de différencier les pizzas en fonction de leur base.
     * @return Le nom de la base
     */
    public abstract String getBase();

    /**
     * Méthode abstraite permettant de fixer le prix de la base de la pizza.
     * @return Le prix de la pizza sans ingrédient
     */
    protected abstract float getBasePrice();

    public int getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public List<Ingredient> getIngredients() {
        return ingredients;
    }

    public boolean hasIngredient(String ingredientName) {
        return ingredients.stream().anyMatch(ingredient -> ingredient.getName().equals(ingredientName));
    }

    /**
     * Manipulation de la liste d'ingrédients "à travers" une pizza déjà créée.
     * La pizza change de nom si elle est modifiée.
     * @param ingredient Ingrédient à ajouter à la pizza
     * @return Un booléen qui indique si l'ingrédient a bien été ajouté
     */
    public boolean addIngredient(Ingredient ingredient) {
        if(hasIngredient(ingredient.getName())) {
            return false;
        }
        ingredients.add(ingredient);
        setCustomName();
        setPrice();
        return true;
    }

    /**
     * Manipulation de la liste d'ingrédients "à travers" une pizza déjà créée.
     * La pizza change de nom si elle est modifiée.
     * @param ingredient Ingrédient à enlever de la pizza
     * @return Un booléen qui indique si l'ingrédient a bien été enlevé
     */
    public boolean removeIngredient(Ingredient ingredient) {
        boolean result = ingredients.remove(ingredient);
        if(result) {
            setCustomName();
            setPrice();
        }
        return result;
    }

    /**
     * Mise à jour du prix de la pizza, à partir de ceux de la base et des ingrédients.
     */
    public void setPrice() {
        this.price = getBasePrice() + ingredients.stream().map(Ingredient::getPrice).reduce(0f, Float::sum);
    }

    public float getPrice() {
        return price;
    }

    /**
     * Démarre la préparation de la pizza en fixant la date à laquelle elle sera prête.
     * La pizza sera prête dans PREPARATION_DELAY secondes.
     */
    public void startPreparation() {
        this.readyDate = LocalDateTime.now().plusSeconds(PREPARATION_DELAY);
        logger.info("Pizza {} will be ready at {}.", this.name, this.readyDate);
    }

    /**
     * Setter qui ne permet que d'indiquer que la pizza est prête, et pas de revenir en arrière.
     */
    /**
     * Setter qui ne permet que d'indiquer que la pizza est prête, et pas de revenir en arrière.
     */
    public void setReady() throws IllegalStateException {
        if(readyDate != null && readyDate.isBefore(LocalDateTime.now())) {
            throw new IllegalStateException("La pizza était déjà prête.");
        }
        this.readyDate = LocalDateTime.now();
    }

    public boolean isReady() {
        return readyDate != null && !readyDate.isAfter(LocalDateTime.now());
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (o == null || getClass() != o.getClass()) {
            return false;
        }
        Pizza pizza = (Pizza) o;
        return this.hashCode() == pizza.hashCode();
    }

    /**
     * Tant qu'une pizza n'est pas cuite, deux pizzas de même nom sont équivalentes.
     * Une fois qu'elle est cuite, il faut la distinguer des autres uniquement commandées.
     * @return Un hash générique si la pizza n'est pas cuite, et un hash unique si elle l'est
     */
    @Override
    public int hashCode() {
        return Objects.hash(name, readyDate);
    }

    @Override
    public String toString() {
        return this.getId() + " (" + this.name + ")";
    }

    /**
     * Génère un nom pour une pizza "custom" à partir de sa base et de ses ingrédients.
     * Le nom est unique pour chaque combinaison base+ingrédients.
     * Le nom est recalculé à chaque fois qu'une pizza "custom" est créée ou si on ajoute ou enlève des ingrédients.
     */
    private void setCustomName() {
        // On crée un nom à partir de ce qu'il y a dedans
        this.name = "Custom_" + Objects.hash(
                getBase(),
                ingredients.stream().map(Ingredient::getName).collect(Collectors.joining())
        );
    }
}
