package tiw.is.pizza.controllers;

import com.fasterxml.jackson.databind.ObjectMapper;
import tiw.is.annotations.DoPost;
import tiw.is.annotations.controller;
import tiw.is.context.Context;
import tiw.is.pizza.dto.CommandDto;
import tiw.is.pizza.dto.PizzaDto;
import tiw.is.pizza.services.CommandService;

import java.util.List;
import java.util.Map;

@controller(name = "PizzaioloController", contextPath = "/application/")
public class PizzaioloController implements Controller  {
    protected CommandService commandService;
    private final ObjectMapper objectMapper = new ObjectMapper();

    public PizzaioloController() {}

    public PizzaioloController(Context context) {
        this.commandService = (CommandService) context.lookup("/application/beans/CommandService");
    }

    public String listUnfinishedCommands() {
        List<String> commands = commandService.getUnfinishedCommands().stream()
                .map(CommandDto::serialize)
                .toList();
        try {
            return objectMapper.writeValueAsString(commands);
        } catch (Exception e) {
            throw new RuntimeException("Error serializing pending commands", e);
        }
    }

    @DoPost
    public void markCommandAsReady(String jsonCommand) {
        commandService.markAsFinished(CommandDto.deserialize(jsonCommand));
    }

    @DoPost
    public Object markPizzaAsCooked(final Map<String, Object> parameters) {
        final String jsonPizza = (String) parameters.get("pizza");
        commandService.markAsCooked(PizzaDto.deserialize(jsonPizza));
        return null;
    }


    public Object process(String command, Map<String, Object> parameters) throws ClassNotFoundException, java.lang.reflect.InvocationTargetException, IllegalAccessException {
        return switch (command) {
            case "markCommandAsReady" -> {
                this.markCommandAsReady((String) parameters.get("command"));
                yield "Commande prête";
            }
            case "listUnfinishedCommands" -> this.listUnfinishedCommands();
            case "markPizzaAsCooked" -> markPizzaAsCooked(parameters);
            default -> "Commande invalide";
        };
    }
}
