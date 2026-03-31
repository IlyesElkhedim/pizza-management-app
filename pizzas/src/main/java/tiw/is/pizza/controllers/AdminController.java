package tiw.is.pizza.controllers;

import com.fasterxml.jackson.databind.ObjectMapper;
import tiw.is.annotations.controller;
import tiw.is.annotations.ControllerMethod;
import tiw.is.annotations.DoPost;
import tiw.is.context.Context;
import tiw.is.pizza.dto.CommandDto;
import tiw.is.pizza.dto.CustomerDto;
import tiw.is.pizza.dto.IngredientDto;
import tiw.is.pizza.services.CommandService;
import tiw.is.pizza.services.CustomerService;

import tiw.is.pizza.services.MenuService;

import java.util.List;
import java.util.Map;

@controller(name = "AdminController", contextPath = "/application/", url = "/admin")
public class AdminController implements Controller {
    protected MenuService menuService;
    protected CommandService commandService;
    protected CustomerService customerService;
    private final ObjectMapper mapper = new ObjectMapper();
    // private final InvoiceService invoiceService;

    public AdminController() {}

    public AdminController(Context context) {
        this.menuService = (MenuService) context.lookup("/application/beans/MenuService");
        this.commandService = (CommandService) context.lookup("/application/beans/CommandService");
        this.customerService = (CustomerService) context.lookup("/application/beans/CustomerService");
        // this.invoiceService = (InvoiceService) context.lookup("/application/beans/InvoiceService");
    }

    @ControllerMethod(path = "/initMenu", httpMethod = "POST")
    @DoPost
    protected void initializeMenu() {
        menuService.initMenu();
    }

    @ControllerMethod(path = "/addIngredient", httpMethod = "POST")
    @DoPost
    protected void addIngredient(String jsonIngredient) {
        menuService.addIngredientToMenu(IngredientDto.deserialize(jsonIngredient));
    }

    @ControllerMethod(path = "/removeIngredient", httpMethod = "POST")
    @DoPost
    protected void removeIngredient(String jsonIngredient) {
        menuService.removeIngredientFromMenu(IngredientDto.deserialize(jsonIngredient).name());
    }

    @ControllerMethod(path = "/customers", httpMethod = "GET")
    private String listAllCustomers() {
        List<String> customers = customerService.getAllCustomers().stream().map(CustomerDto::serialize).toList();
        try {
            return mapper.writeValueAsString(customers);
        } catch (Exception e) {
            throw new RuntimeException("Error serializing customer list", e);
        }
    }

    @ControllerMethod(path = "/commands", httpMethod = "GET")
    private String listAllCommands() {
        List<String> commands = commandService.getAllCommands().stream().map(CommandDto::serialize).toList();
        try {
            return mapper.writeValueAsString(commands);
        } catch (Exception e) {
            throw new RuntimeException("Error serializing command list", e);
        }
    }

    // Renvoie un Boolean indiquant si la commande (JSON) a été récupérée
    private boolean isCommandPickedUp(final String jsonCommand) {
        CommandDto commandDto = CommandDto.deserialize(jsonCommand);
        return commandService.isCommandPickedUp(commandDto);
    }

    public Object process(String command, Map<String, Object> parameters) throws ClassNotFoundException, java.lang.reflect.InvocationTargetException, IllegalAccessException {
        return switch (command) {
            case "listAllCommands" -> this.listAllCommands();
            case "listAllCustomers" -> this.listAllCustomers();
            case "isCommandPickedUp" -> this.isCommandPickedUp((String) parameters.get("command"));
            case "removeIngredient" -> {
                this.removeIngredient((String) parameters.get("id"));
                yield "Ingrédient retiré";
            }
            case "addIngredient" -> {
                this.addIngredient((String) parameters.get("id"));
                yield "Ingrédient ajouté";
            }
            case "initializeMenu" -> {
                this.initializeMenu();
                yield "Menu initialisé";
            }
            default -> "Commande inconnue";
        };
    }

//    public List<String> listAllInvoices() {
//        return invoiceService.getAllInvoices().stream().map(invoiceDto -> {
//            try {
//                return mapper.writeValueAsString(invoiceDto);
//            } catch (Exception e) {
//                throw new RuntimeException("Error serializing invoice", e);
//            }
//        }).toList();
//    }
}
