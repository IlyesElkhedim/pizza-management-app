package tiw.is.pizza.services;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import tiw.is.annotations.MustBeInTransaction;
import tiw.is.context.Context;
import tiw.is.pizza.dto.IngredientDto;
import tiw.is.pizza.dto.PizzaDto;
import tiw.is.pizza.entities.Ingredient;
import tiw.is.pizza.entities.Pizza;
import tiw.is.pizza.model.Menu;
import tiw.is.pizza.repositories.CustomerRepository;
import tiw.is.pizza.repositories.IngredientRepository;
import tiw.is.pizza.repositories.PizzaRepository;

import java.util.List;
import tiw.is.annotations.service;

/**
 * Réalise les opérations métier des cas d'utilisation en lien avec le menu.
 * Initialisation et mise à jour du menu (administrateurs du site),
 * Visualisation de la liste des pizzas au menu et des ingrédients disponibles (clients),
 * Création d'une pizza à partir d'une pizza au manu ou d'une base, et ajout ou suppression d'ingrédients (clients).
 * Docs des méthodes : voir docs des contrôleurs.
 */
@service(name = "MenuService", category = "service-components", componentConfig = "class-name")
public class MenuService {
    private final Logger logger = LoggerFactory.getLogger(this.getClass());
    protected PizzaRepository pizzaRepository;
    protected IngredientRepository ingredientRepository;
    protected Menu menu;

    public MenuService() {}

    public MenuService(Context context) {
        this.pizzaRepository = (PizzaRepository) context.lookup("/application/beans/PizzaRepository");
        this.ingredientRepository = (IngredientRepository) context.lookup("/application/beans/IngredientRepository");
        this.menu = (Menu) context.lookup("/application/beans/Menu");
    }

    //////// Opérations réservées à l'administrateur de l'application ///////

    @MustBeInTransaction
    public void initMenu() {
        menu.readAllMenu();
        ingredientRepository.saveAll(menu.getIngredients().values());
        logger.info("Menu loaded:");
        menu.getPizzas().values().stream()
                .map(Menu.PizzaTemplate::toString)
                .forEach(logger::info);
    }

    @MustBeInTransaction
    public void addIngredientToMenu(IngredientDto ingredientDto) {
        // On utilise toEntity car l'ingrédient n'est pas encore en base
        Ingredient ingredient = IngredientDto.toEntity(ingredientDto);
        menu.createIngredient(ingredient);
        ingredientRepository.save(ingredient);
    }

    @MustBeInTransaction
    public void removeIngredientFromMenu(String ingredientName) {
        menu.removeIngredient(ingredientName);
        ingredientRepository.removeByName(ingredientName);
    }

    /////// Opérations ouvertes aux clients ///////////

    public String listIngredientsFromMenu() {
        return menu.getIngredients().toString();
    }

    public List<String> listPizzasFromMenu() {
        return menu.getPizzas().values().stream().map(Menu.PizzaTemplate::toString).toList();
    }

    @MustBeInTransaction
    public PizzaDto createPizzaFromMenu(String pizzaTemplateName) {
        Pizza pizza = menu.createPizzaFromTemplate(pizzaTemplateName);
        pizzaRepository.save(pizza);
        return PizzaDto.fromEntity(pizza);
    }

    @MustBeInTransaction
    public PizzaDto createCustomPizza(String baseName, List<String> ingredientList) {
        Pizza pizza = menu.createCustomPizza(baseName, ingredientList);
        pizzaRepository.save(pizza);
        return PizzaDto.fromEntity(pizza);
    }

    @MustBeInTransaction
    public PizzaDto initiateEmptyPizza(String baseName) {
        Pizza pizza = menu.createEmptyPizza(baseName);
        pizzaRepository.save(pizza);
        return PizzaDto.fromEntity(pizza);
    }

    @MustBeInTransaction
    public void addIngredientToPizza(PizzaDto pizzaDto, String ingredientName) {
        Pizza pizza = pizzaRepository.findById(pizzaDto.id());
        menu.addIngredientToPizza(pizza,  ingredientName);
        pizzaRepository.save(pizza);
    }

    @MustBeInTransaction
    public void removeIngredientFromPizza(PizzaDto pizzaDto, String ingredientName) {
        Pizza pizza = pizzaRepository.findById(pizzaDto.id());
        menu.removeIngredientFromPizza(pizza, ingredientName);
        pizzaRepository.save(pizza);
    }

    public List<IngredientDto> getIngredients() {
        return ingredientRepository.findAll().stream().map(IngredientDto::fromEntity).toList();
    }

    /**
     * Recharge un IngredientDto à partir de la base de données.
     * Utile pour s'assurer que les données sont à jour après une modification.
     * Permet d'éviter de manipuler des repositories dans les clients du service (tests, contrôleurs).
     * @param ingredientDto L'IngredientDto à recharger (seul l'id est utilisé)
     * @return Un nouvel IngredientDto avec les données à jour
     */
    public IngredientDto reloadIngredient(IngredientDto ingredientDto) {
        Ingredient ingredient = ingredientRepository.findById(ingredientDto.name());
        return IngredientDto.fromEntity(ingredient);
    }

    /**
     * Recharge un PizzaDto à partir de la base de données.
     * Utile pour s'assurer que les données sont à jour après une modification.
     * Permet d'éviter de manipuler des repositories dans les clients du service (tests, contrôleurs).
     * @param pizzaDto Le PizzaDto à recharger (seul l'id est utilisé)
     * @return Un nouveau PizzaDto avec les données à jour
     */
    public PizzaDto reloadPizza(PizzaDto pizzaDto) {
        Pizza pizza = pizzaRepository.findById(pizzaDto.id());
        return PizzaDto.fromEntity(pizza);
    }
}
