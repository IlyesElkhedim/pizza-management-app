package tiw.is.pizza.utils;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import tiw.is.pizza.entities.Command;
import tiw.is.pizza.entities.Customer;
import tiw.is.pizza.entities.Ingredient;
import tiw.is.pizza.entities.Pizza;
import tiw.is.pizza.entities.PizzaBaseCreme;
import tiw.is.pizza.entities.PizzaBaseTomate;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Classe utilitaire de génération de données pour les tests.
 */
public class DataGenerator {
    private static final Logger logger = LoggerFactory.getLogger(DataGenerator.class);
    // Nombre de différentes listes d'ingrédients générés
    // Le nombre de pizzas générées sera 4 fois ce nombre
    public static int NB_INGREDIENTS = 6;
    // Nombre de suites de commandes successives d'un même client
    // Attention, nécessite un nombre de pizzas de n(n+1)/2
    public static int NB_COMMANDS = 6;

    // Nombre de listes d'ingrédients générées
    // On va générer n+1 listes d'ingrédients : une liste vide, une avec 1 ingrédient, etc.
    public static int NB_INGREDIENT_LISTS = getMaxIngredientListsSize();
    // Nombre de pizzas différentes générées
    // On va générer 4 fois : une pizza sans ingredient, une avec 1 ingrédient, etc.
    public static int NB_PIZZAS = getMaxPizzasSize();
    // Nombre de clients générés
    // Les autres constantes en dépendent
    public static int NB_CUSTOMERS = getMaxCustomersSize();

    public static Customer[] customers = null;
    public static Ingredient[] ingredients = null;
    public static List<Ingredient>[] ingredientLists = null;
    public static Pizza[] pizzas = null;
    public static Command[] commands = null;


    /**
     * Génère un tableau de clients. 
     * @return un tableau de clients de taille <code>MAX_CUSTOMERS</code>
     */
    public static Customer[] generateCustomers() {
        Customer[] customers = new Customer[NB_CUSTOMERS];
        for (int i = 0; i < NB_CUSTOMERS; i++) {
            customers[i] = new Customer("cstmr-" + i, "Customer #" + i);
            logger.info("Created customer " + customers[i].getLogin() + " with name " + customers[i].getName());
        }
        return customers;
    }

    public static Ingredient[] generateIngredients() {
        Ingredient[] ingredients = new Ingredient[NB_INGREDIENTS];
        for (int i = 0; i < NB_INGREDIENTS; i++) {
            ingredients[i] = new Ingredient("ingrdt-" + i, i + 0.5f);
            logger.info("Created ingredient {}", ingredients[i].toString());
        }
        return ingredients;
    }

    /**
     * Génère un tableau de listes d'ingrédients avec des tailles croissantes.
     * @return un tableau de listes d'ingrédients de taille <code>MAX_INGREDIENT_LIST_SIZE</code>
     */
    public static List<Ingredient>[] generateIngredientLists() {
        if(ingredients == null) {
            ingredients = generateIngredients();
        }

        List<Ingredient>[] ingredientLists = new List[NB_INGREDIENT_LISTS]; // rappel : NB_INGREDIENTS + 1
        for (int i = 0; i < NB_INGREDIENT_LISTS; i++) {
            ingredientLists[i] = new ArrayList<>();
            for (int j = 0; j < i; j++) {
                ingredientLists[i].add(ingredients[j]);
            }
            logger.info("Completed ingredient list[{}] with {} elements.", i, ingredientLists[i].size());
        }
        return ingredientLists;
    }

    /**
     * Renvoie un tableau de pizzas avec différentes caractéristiques :<br>
     * - Pizza crème avec nom<br>
     * - Pizza crème sans nom<br>
     * - Pizza tomate avec nom<br>
     * - Pizza tomate sans nom<br>
     * @return un tableau de pizzas avec 4 fois la taille de la liste d'ingrédients
     */
    public static Pizza[] generatePizzas() {
        if(ingredientLists == null) {
            ingredientLists = generateIngredientLists();
        }

        Pizza[] pizzas = new Pizza[NB_PIZZAS]; // rappel : 4 * NB_INGREDIENTS
        for (int i = 0; i < NB_INGREDIENT_LISTS; i++) {
            pizzas[i] = new PizzaBaseCreme("pizza-creme-" + i, ingredientLists[i]);
            pizzas[NB_INGREDIENT_LISTS + i] = new PizzaBaseCreme(ingredientLists[i]);
            pizzas[2 * NB_INGREDIENT_LISTS + i] = new PizzaBaseTomate("pizza-tomate-" + i, ingredientLists[i]);
            pizzas[3 * NB_INGREDIENT_LISTS + i] = new PizzaBaseTomate(ingredientLists[i]);
        }
        for(int j=0; j < NB_PIZZAS ; j++) {
            logger.info("Created pizza[{}] : {}", j, pizzas[j].toString());
        }
        return pizzas;
    }

    /**
     * Génère un tableau de commandes de tailles croissantes, à partir des données générées ici :<br>
     * le premier client en commande 1, le deuxième 2, etc. jusqu'à <code>MAX_COMMANDS</code>.
     * @return Un tableau de commandes avec les caractéristiques ci-dessus
     */
    public static Command[] generateCommands() {
        if (customers == null) {
            customers = generateCustomers();
        }
        if (pizzas == null) {
            pizzas = generatePizzas();
        }
        return generateCommands(customers, pizzas);
    }

    /**
     * Génère un tableau de commandes de tailles croissantes, à partir de données passées en paramètres :<br>
     * le premier client en commande 1, le deuxième 2, etc. jusqu'à <code>MAX_COMMANDS</code>.
     * @param customers Le tableau de clients qui effectuent les commandes
     * @param pizzas Le tableau de pizzas à commander
     * @return Un tableau de commandes avec les caractéristiques ci-dessus
     */
    public static Command[] generateCommands(Customer[] customers, Pizza[] pizzas) {
        if(pizzas == null) {
            pizzas = generatePizzas();
        }
        Command[] commands = new Command[NB_COMMANDS];
        int pizzaIndex = 0;
        for (int i = 0; i < NB_COMMANDS; i++) {
            Customer customer = customers[i % customers.length];
            commands[i] = new Command(customer);
            for(int j = 0; j <= i; j++) {
                commands[i].addPizza(pizzas[pizzaIndex]);
                logger.info("(i={}, j={}, pizzaIndex={}) - Created command[{}] with pizza[{}]", i, j, pizzaIndex, commands[i], pizzas[pizzaIndex]);
                pizzaIndex++;
            }
            commands[i].setDeliveryTime(LocalDateTime.now().plusMinutes(5L*i));
        }
        return commands;
    }

    private static int getMaxIngredientListsSize() {
        return NB_INGREDIENTS + 1;
    }

    private static int getMaxPizzasSize() {
        return 4 * getMaxIngredientListsSize();
    }

    private static int getMaxCustomersSize() {
        return NB_PIZZAS;
    }

    private static int getMaxCommandsSize() {
        return NB_INGREDIENT_LISTS * (NB_INGREDIENT_LISTS +1) / 2;
    }
}
