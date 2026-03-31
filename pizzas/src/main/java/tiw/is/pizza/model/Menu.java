package tiw.is.pizza.model;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.jetbrains.annotations.NotNull;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import tiw.is.annotations.Component;
import tiw.is.pizza.entities.Ingredient;
import tiw.is.pizza.entities.Pizza;
import tiw.is.pizza.entities.PizzaBaseCreme;
import tiw.is.pizza.entities.PizzaBaseTomate;
import tiw.is.pizza.exceptions.NoSuchPizzaBaseException;
import tiw.is.pizza.utils.CsvReader;

import java.io.BufferedReader;
import java.io.IOException;
import java.lang.reflect.InvocationTargetException;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import tiw.is.annotations.data;

/**
 * Classe qui permet d'initialiser les listes d'ingrédients et de <em>templates de pizzas</em> disponibles dans le menu.
 * Le contenu d'un template de pizza est défini au bas de cette classe.
 * Les données sont lues dans des fichiers CSV, dans le répertoire <code>resources</code>.
 */
@Component
public class Menu {
    private final Logger logger = LoggerFactory.getLogger(Menu.class);

    // TODO passer ces constantes en dépendances de la classe Menu
    private static final String COMMA_DELIMITER = ",";
    private static final String INGREDIENT_FILE_NAME = "ingredients.csv";
    private static final String PIZZA_FILE_NAME = "pizzas.csv";

    /**
     * Map des ingrédients disponibles sur le menu.
     */
    private final Map<String, Ingredient> ingredients = new HashMap<>();

    /**
     * Map des pizzas disponibles sur le menu.
     */
    private final Map<String, PizzaTemplate> pizzas = new HashMap<>();

    /**
     * Sous-classe qui représente une pizza du menu, prête à être instanciée en "vraie" pizza (commandée par un client).
     * La méthode <code>toPizza()</code> permet de créer une pizza directement à partir de ce template.
     * @param name Nom de la pizza sur le menu
     * @param baseClass Type de la classe de base à instancier
     * @param ingredients Liste d'ingrédients d'après le menu
     * @param price Le prix (à calculer) de la pizza
     */
    public record PizzaTemplate(String name, Class<Pizza> baseClass, List<Ingredient> ingredients, float price) {
        public Pizza toPizza() {
            try {
                return this.baseClass().getConstructor(String.class, List.class).newInstance(this.name(), this.ingredients());
            } catch (NoSuchMethodException | InvocationTargetException | InstantiationException | IllegalAccessException e) {
                throw new RuntimeException(e);
            }
        }

        @Override
        public @NotNull String toString() {
            ObjectMapper mapper = new ObjectMapper();
            try {
                return mapper.writeValueAsString(this);
            } catch (Exception e) {
                throw new RuntimeException("Error serializing PizzaTemplate", e);
            }
        }
    }

    /**
     * Fonction d'initialisation à appeler AVANT d'utiliser les Maps ingredients et pizzas.
     */
    public void readAllMenu() {
        if(ingredients.isEmpty()) {
            readIngredients();
            readPizzas();
        }
    }

    // Méthode appelée par le BaseProcessor généré : start() tente d'invoquer onStart()
    // Il doit être public sinon getMethod("onStart") ne le trouvera pas.
    public void onStart() {
        try {
            logger.info("Menu.onStart() - initialisation du menu...");
            readAllMenu();
            logger.info("Menu initialisé : ingrédients={} pizzas={}", ingredients.size(), pizzas.size());
        } catch (RuntimeException e) {
            // Ne pas masquer l'erreur mais logguer proprement pour faciliter le debug
            logger.error("Erreur lors de l'initialisation du Menu", e);
            throw e;
        }
    }

    public Map<String, Ingredient> getIngredients() {
        return ingredients;
    }

    public Map<String, PizzaTemplate> getPizzas() {
        return pizzas;
    }

    public void createIngredient(Ingredient ingredient) {
        ingredients.put(ingredient.getName(), ingredient);
    }

    public void removeIngredient(String ingredientName) {
        ingredients.remove(ingredientName);
    }

    public void createPizzaTemplate(PizzaTemplate pizzaTemplate) {
        pizzas.put(pizzaTemplate.name,  pizzaTemplate);
    }

    public void removePizzaTemplate(PizzaTemplate pizzaTemplate) {
        pizzas.remove(pizzaTemplate.name);
    }

    /**
     * Crée une pizza en fonction de son nom dans le menu.
     * @param name Nom de la pizza dans le menu
     * @return une pizza avec la base et les ingrédients indiqués dans le menu
     */
    public Pizza createPizzaFromTemplate(String name) {
        PizzaTemplate tpl = pizzas.get(name);
        if (tpl == null) {
            throw new RuntimeException("Pizza template '" + name + "' not found in menu: " + pizzas.keySet());
        }
        return tpl.toPizza();
    }

    /**
     * Crée une pizza "custom" complète, avec une base et des ingrédients choisis spécifiquement.
     * @param baseName Le nom de la base ("crème" ou "tomate")
     * @param ingredientNames Liste contenant des noms d'ingrédients qui sont dans le menu
     * @return une pizza avec la base et les ingrédients demandés
     */
    public Pizza createCustomPizza(String baseName, List<String> ingredientNames) {
        Pizza pizza = createEmptyPizza(baseName);
        ingredientNames.stream().map(ingredients::get).forEach(pizza::addIngredient);
        return pizza;
    }

    /**
     * Crée une pizza "custom" vide, avec une base et sans ingrédient.
     * @param baseName Le nom de la base ("crème" ou "tomate")
     * @return Une pizza avec la base demandée et une liste d'ingrédients initialisée mais vide
     */
    public Pizza createEmptyPizza(String baseName) {
        return switch (baseName) {
            case "crème" -> new PizzaBaseCreme();
            case "tomate" -> new PizzaBaseTomate();
            default -> throw new NoSuchPizzaBaseException(baseName);
        };
    }

    /**
     * Permet d'ajouter un ingrédient du menu à une pizza existante.
     * @param pizza La pizza à modifier
     * @param ingredientName L'ingrédient à ajouter
     */
    public void addIngredientToPizza(Pizza pizza, String ingredientName) {
        pizza.addIngredient(ingredients.get(ingredientName));
    }

    /**
     * Permet d'enlever un ingrédient du menu d'une pizza existante.
     * @param pizza La pizza à modifier
     * @param ingredientName L'ingrédient à enlever
     */
    public void removeIngredientFromPizza(Pizza pizza, String ingredientName) {
        pizza.removeIngredient(ingredients.get(ingredientName));
    }

    ///////////// Gestion des fichiers de données en CSV ///////////

    /**
     * Lit la liste d'ingrédients dans le fichier ingredients.
     */
    void readIngredients() {
        try {
            BufferedReader br = CsvReader.readFile(INGREDIENT_FILE_NAME);
            String line;
            while ((line = br.readLine()) != null) {
                String[] fields = line.split(COMMA_DELIMITER);

                String name = fields[0].trim();
                float price = Float.parseFloat(fields[1].trim());
                ingredients.put(name, new Ingredient(name, price));
            }
            logger.info("Finished reading ingredients: {}", Arrays.toString(ingredients.keySet().toArray()));
            br.close();
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    /**
     * Lit la liste de templates de pizzas dans le fichier pizzas.
     */
    @SuppressWarnings("unchecked")
    void readPizzas() {
        try {
            BufferedReader br = CsvReader.readFile(PIZZA_FILE_NAME);
            String line;
            while ((line = br.readLine()) != null) {
                String[] values = line.split(COMMA_DELIMITER);

                // Nom de la pizza (ex: "Reine", "4 fromages")
                String templateName = values[0].trim();
                // Classe de la pizza (ex : tiw.is.pizza.entities.PizzaBaseTomate)
                ClassLoader classloader = Thread.currentThread().getContextClassLoader();
                Class<Pizza> clazz = (Class<Pizza>) classloader.loadClass(values[1].trim());

                // Liste des noms des ingrédients (ex : "jambon", "champignons")
                List<Ingredient> templateIngredients = Arrays.stream(Arrays.copyOfRange(values, 2, values.length))
                        .map(String::trim)
                        .map(ingName -> {
                            Ingredient ing = ingredients.get(ingName);
                            if (ing == null) {
                                throw new RuntimeException("Ingredient '" + ingName + "' not found while reading pizzas.csv for template '" + templateName + "'");
                            }
                            return ing;
                        })
                        .toList();

                // Calcul du prix d'une pizza d'après les données d'une PizzaTemplate (avec l'API Reflection)
                float price = 0f;
                try {
                    // Pas de moyen par l'API Reflection de récupérer la valeur par défaut d'un champ sans instancier la classe.
                    Pizza instance = clazz.getConstructor().newInstance();
                    price = instance.getPrice() + templateIngredients.stream().map(Ingredient::getPrice).reduce(0f, Float::sum);
                } catch (InvocationTargetException | InstantiationException | IllegalAccessException | NoSuchMethodException e) {
                    throw new RuntimeException(e);
                }

                pizzas.put(templateName, new PizzaTemplate(templateName, clazz, templateIngredients, price));
            }
            logger.info("Finished reading pizzas.csv: " +  Arrays.toString(pizzas.keySet().toArray()));
            br.close();
        } catch (IOException | ClassNotFoundException e) {
            throw new RuntimeException(e);
        }
    }
}
