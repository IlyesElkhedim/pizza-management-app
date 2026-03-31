package tiw.is.client.actor;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import tiw.is.server.implementation.Server;

import java.util.List;

/**
 * Acteur administrateur capable de gérer le menu
 * et de lister les clients et commandes.
 */
public final class Admin extends AActor {
    private String ingredientName;
    private final ObjectMapper mapper = new ObjectMapper();
    private List<String> allCommands;

    public Admin(Server server) {
        super(server, "Admin");
    }

    protected void initAtoms() {
        atoms.put("initializeMenu", () -> {
            params.put("transactional", true);
            server.processRequest("admin", "initializeMenu", params);
            logger.info("Menu initialized.");
            params.clear();
        });
        atoms.put("addIngredient", () -> {
            params.put("transactional", true);
            params.put("ingredient", ingredientName);
            server.processRequest("admin", "addIngredient", params);
            logger.info("Ingredient {} added.", ingredientName);
            params.clear();
        });
        atoms.put("removeIngredient", () -> {
            params.put("transactional", true);
            params.put("ingredient", ingredientName);
            server.processRequest("admin", "removeIngredient", params);
            logger.info("Ingredient {} removed.", ingredientName);
            params.clear();
        });
        atoms.put("listAllCustomers", () -> {
            @SuppressWarnings("unchecked")
            List<String> customers = (List<String>) server.processRequest("admin", "listAllCustomers", params);
            logger.info("All customers:");
            customers.forEach(logger::info);
            params.clear();
        });
        atoms.put("listAllCommands", () -> {
            String jsonCommands = (String) server.processRequest("admin", "listAllCommands", params);
            try {
                @SuppressWarnings("unchecked")
                List<String> commands = (List<String>) mapper.readValue(jsonCommands, List.class);
                allCommands = commands; // juste pour permettre le @SuppressWarnings
                logger.warn(processingMarker, "Admin retrieves all commands:");
                allCommands.forEach(c-> logger.warn(processingMarker, c));
            } catch (JsonProcessingException e) {
                throw new RuntimeException(e);
            }
            params.clear();
        });
        atoms.put("waitForAllCommandPickUps", () -> {
            for (String command: allCommands) {
                boolean pickedUp = false;
                logger.warn(processingMarker, "Admin waiting for all commands to be picked up...");
                while (!pickedUp) {
                    params.put("command", command);
                    pickedUp = (boolean) server.processRequest("admin", "isCommandPickedUp", params);
                    try {
                        Thread.sleep(1000);
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                        throw new RuntimeException(e);
                    }
                }
            }
            params.clear();
            logger.warn(processingMarker, "Admin checked that all commands have been picked up. Can close the day.");
        });
        atoms.put("closeDay", () -> {
            server.processRequest("admin", "closeDay", params);
            logger.warn(processingMarker, "Admin actually closed the day. Good night.");
        });
    }

    /**
     * Définit le nom de l'ingrédient à ajouter ou supprimer.
     * //TODO prendre en compte le prix de l'ingrédient pour l'ajout
     * @param ingredientName le nom de l'ingrédient
     */
    public void setIngredientName(String ingredientName) {
        this.ingredientName = ingredientName;
    }
}
