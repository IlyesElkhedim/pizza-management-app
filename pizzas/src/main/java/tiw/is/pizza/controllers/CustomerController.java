package tiw.is.pizza.controllers;

import com.fasterxml.jackson.databind.ObjectMapper;
import tiw.is.annotations.DoPost;
import tiw.is.annotations.controller;
import tiw.is.context.Context;
import tiw.is.pizza.dto.CommandDto;
import tiw.is.pizza.dto.CustomerDto;
import tiw.is.pizza.dto.PizzaDto;
import tiw.is.pizza.exceptions.MustBeInTransactionException;
import tiw.is.pizza.exceptions.PizzaAlreadyCookedException;
import tiw.is.pizza.services.CommandService;
import tiw.is.pizza.services.CustomerService;
import tiw.is.pizza.services.MenuService;

import javax.naming.InvalidNameException;
import javax.naming.NameAlreadyBoundException;
import javax.naming.NameNotFoundException;
import java.util.List;
import java.util.Map;

@controller(name = "CustomerController", contextPath = "/application/")
public class CustomerController implements Controller {
    protected MenuService menuService;
    protected CommandService commandService;
    protected CustomerService customerService;
    private final ObjectMapper mapper = new ObjectMapper();

    public CustomerController() {}

    public CustomerController(Context context) {
        this.menuService = (MenuService) context.lookup("/application/beans/MenuService");
        this.commandService = (CommandService) context.lookup("/application/beans/CommandService");
        this.customerService = (CustomerService) context.lookup("/application/beans/CustomerService");
    }

    // Méthodes liées au compte client (inscription, modification, authentification)
    @DoPost
    protected Object register(final Map<String, Object> parameters) throws NameAlreadyBoundException {
        final String jsonCustomer = (String) parameters.get("customer");
        CustomerDto customerDto = CustomerDto.deserialize(jsonCustomer);
        customerService.registerCustomer(customerDto.login(), customerDto.name());
        return null;
    }

    @DoPost
    protected Object update(final Map<String, Object> parameters) throws InvalidNameException, NameNotFoundException {
        final String jsonCustomer = (String) parameters.get("customer");
        CustomerDto customerDto = CustomerDto.deserialize(jsonCustomer);
        customerService.updateCustomer(customerDto);
        return null;
    }

    private String authenticate(final Map<String, Object> parameters) throws InvalidNameException {
        final String login = (String) parameters.get("login");
        final String name = (String) parameters.get("name");
        CustomerDto customerDto = customerService.authenticateCustomer(login, name);
        return CustomerDto.serialize(customerDto);
    }

    // Méthodes liées au menu (consultation)
    private String listIngredientsFromMenu() {
        return menuService.listIngredientsFromMenu();
    }

    private List<String> listPizzasFromMenu() {
        return menuService.listPizzasFromMenu();
    }

    @DoPost
    protected String createPizzaFromMenu(final Map<String, Object> parameters) {
        final String pizzaTemplateName = (String) parameters.get("pizzaTemplateName");
        PizzaDto pizzaDto = menuService.createPizzaFromMenu(pizzaTemplateName);
        return PizzaDto.serialize(pizzaDto);
    }

    @DoPost
    protected String createCustomPizza(final Map<String, Object> parameters) {
        final String baseName = (String) parameters.get("baseName");
        @SuppressWarnings("unchecked")
        final List<String> ingredientList = (List<String>) parameters.get("ingredientList");
        PizzaDto pizzaDto = menuService.createCustomPizza(baseName, ingredientList);
        return PizzaDto.serialize(pizzaDto);
    }

    @DoPost
    protected String initiateEmptyPizza(final Map<String, Object> parameters) {
        final String baseName = (String) parameters.get("baseName");
        PizzaDto pizzaDto = menuService.initiateEmptyPizza(baseName);
        return PizzaDto.serialize(pizzaDto);
    }

    @DoPost
    protected Object addIngredientToPizza(final Map<String, Object> parameters) {
        final String jsonPizza = (String) parameters.get("pizza");
        final String ingredientName = (String) parameters.get("ingredientName");
        menuService.addIngredientToPizza(PizzaDto.deserialize(jsonPizza), ingredientName);
        return null;
    }

    @DoPost
    protected Object removeIngredientFromPizza(final Map<String, Object> parameters) {
        final String jsonPizza = (String) parameters.get("pizza");
        final String ingredientName = (String) parameters.get("ingredientName");
        menuService.removeIngredientFromPizza(PizzaDto.deserialize(jsonPizza), ingredientName);
        return null;
    }

    @DoPost
    // Méthodes liées aux commandes (création, modification, consultation)
    public String createCommand(final Map<String, Object> parameters) {
        final String jsonCustomer = (String) parameters.get("customer");
        CustomerDto customerDto = CustomerDto.deserialize(jsonCustomer);
        CommandDto commandDto = commandService.createCommand(customerDto);
        // On "triche" et renvoie seulement l'ID
        return CommandDto.serialize(commandDto);
    }

    // NOUVELLE METHODE
    public String getCommand(final Map<String, Object> parameters) {
        final String id = (String) parameters.get("commandId");
        return CommandDto.serialize(commandService.getCommand(Long.valueOf(id)));
    }

    @DoPost
    protected Object addPizzaToCommand(final Map<String, Object> parameters) throws PizzaAlreadyCookedException {
        final String jsonCommand = (String) parameters.get("command");
        final String jsonPizza = (String) parameters.get("pizza");
        CommandDto commandDto = CommandDto.deserialize(jsonCommand);
        PizzaDto pizzaDto = PizzaDto.deserialize(jsonPizza);
        commandService.addPizzaToCommand(commandDto, pizzaDto);
        return null;
    }

    @DoPost
    protected Object removePizzaFromCommand(final Map<String, Object> parameters) throws PizzaAlreadyCookedException {
        final String jsonCommand = (String) parameters.get("command");
        final String jsonPizza = (String) parameters.get("pizza");
        CommandDto commandDto = CommandDto.deserialize(jsonCommand);
        PizzaDto pizzaDto = PizzaDto.deserialize(jsonPizza);
        commandService.removePizzaFromCommand(commandDto, pizzaDto);
        return null;
    }

    @DoPost
    protected Object validateCommand(final Map<String, Object> parameters) throws MustBeInTransactionException {
        final String jsonCommand = (String) parameters.get("command");
        final boolean paymentDone = (boolean) parameters.get("paymentDone");
        CommandDto commandDto = CommandDto.deserialize(jsonCommand);
        commandService.validateCommand(commandDto, paymentDone);
        return null;
    }

    private boolean isCommandReady(final Map<String, Object> parameters) {
        final String jsonCommand = (String) parameters.get("command");
        CommandDto commandDto = CommandDto.deserialize(jsonCommand);
        return commandService.isCommandReady(commandDto);
    }

    private List<String> getAllCommandsForCustomer(final Map<String, Object> parameters) {
        final String jsonCustomer = (String) parameters.get("customer");
        CustomerDto customerDto = CustomerDto.deserialize(jsonCustomer);
        return commandService.getAllCommandsForCustomer(customerDto).stream()
                .map(CommandDto::serialize)
                .toList();
    }

    @DoPost
    protected Object pickUpCommand(final Map<String, Object> parameters) {
        final String jsonCommand = (String) parameters.get("command");
        CommandDto commandDto = CommandDto.deserialize(jsonCommand);
        commandService.pickUpCommand(commandDto);
        return null;
    }

    public Object process(final String commande, final Map<String, Object> parameters)
            throws ClassNotFoundException, java.lang.reflect.InvocationTargetException, IllegalAccessException {
        try {
            return switch (commande) {
                case "register" -> register(parameters);
                case "update" -> update(parameters);
                case "authenticate" -> authenticate(parameters);
                case "listIngredientsFromMenu" -> listIngredientsFromMenu();
                case "listPizzasFromMenu" -> listPizzasFromMenu();
                case "createPizzaFromMenu" -> createPizzaFromMenu(parameters);
                case "createCustomPizza" -> createCustomPizza(parameters);
                case "initiateEmptyPizza" -> initiateEmptyPizza(parameters);
                case "addIngredientToPizza" -> addIngredientToPizza(parameters);
                case "removeIngredientFromPizza" -> removeIngredientFromPizza(parameters);
                case "createCommand" -> createCommand(parameters);
                case "addPizzaToCommand" -> addPizzaToCommand(parameters);
                case "removePizzaFromCommand" -> removePizzaFromCommand(parameters);
                case "validateCommand" -> validateCommand(parameters);
                case "getCommand" -> getCommand(parameters);
                case "isCommandReady" -> isCommandReady(parameters);
                case "getAllCommandsForCustomer" -> getAllCommandsForCustomer(parameters);
                case "pickUpCommand" -> pickUpCommand(parameters);
                default -> null;
            };
        } catch (Exception e) {
            throw new java.lang.reflect.InvocationTargetException(e);
        }
    }


}
