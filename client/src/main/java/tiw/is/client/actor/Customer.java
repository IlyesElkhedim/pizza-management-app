package tiw.is.client.actor;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.rabbitmq.client.DeliverCallback;
import tiw.is.messaging.AmqpClient;
import tiw.is.server.implementation.Server;

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

import static tiw.is.messaging.AmqpClient.AMQP_MARKER;

/**
 * Acteur représentant un client du système de gestion de pizzeria.
 * Permet d'exécuter des scénarios liés aux opérations qu'un client peut réaliser.
 */
public class Customer extends AActor {
    private static final DateTimeFormatter DELIVERY_TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss a");

    // Constantes dépendant de la classe dérivée
    private final String login;
    // Paramètres des requêtes (-> setters)
    private String ingredientName;
    private String currentPizza;
    private String pizzaName;
    private List<String> ingredientList;

    private boolean currentCommandReady = false; // Variable de contrôle pour la sortie de la boucle d'attente d'une commande
    private int pizzaCount = 0; // Nombre de pizzas dans la commande (pour le message de fin)
    private int deliveryDelay = 0; // Délai (en minutes) avant de venir chercher la pizza

    // Contenus des réponses (-> getters)
    private String customerToken;
    private String currentCommandId;
    private String currentCommand;
    private String currentBaseName;
    private String currentInvoiceId;
    private String currentInvoice;

    private AmqpClient notificationAmqpClient;

    // helper JSON parser (some controllers may return JSON strings)
    private final ObjectMapper jsonMapper = new ObjectMapper();

    public Customer(Server server, String login, String name) {
        super(server, name);
        this.login = login;
    }

    @SuppressWarnings("MethodLength")
    protected void initAtoms() {
        atoms.put("register", () -> {
            params.put("transactional", true);
            params.put("customer", "{\"login\":\"" + login + "\",\"name\":\"" + name + "\"}");
            server.processRequest("customer", "register", params);
            logger.info("Customer Valentin registered.");
            params.clear();
        });
        atoms.put("update",  () -> {
            params.put("customer", "{\"login\":\"" + login + "\",\"name\":\"" + name + "\"}");
            server.processRequest("customer", "update", params);
            logger.info("Customer {} updated their name to: {}", login, name);
            params.clear();
        });
        atoms.put("authenticate",  () -> {
            params.put("login", login);
            params.put("name", name);
            customerToken = (String) server.processRequest("customer", "authenticate", params);
            logger.info("Customer {} authenticated; token: {}", name, customerToken);
            params.clear();
        });
        atoms.put("listIngredientsFromMenu",  () -> {
            Object raw = server.processRequest("customer", "listIngredientsFromMenu", params);
            String menuStr;
            if (raw instanceof String) {
                menuStr = (String) raw;
            } else if (raw instanceof List) {
                @SuppressWarnings("unchecked")
                List<Object> tmp = (List<Object>) raw;
                menuStr = String.join("\n", tmp.stream().map(String::valueOf).toList());
            } else {
                menuStr = String.valueOf(raw);
            }
            logger.info("Ingredients: {}", menuStr);
            params.clear();
        });

        atoms.put("listPizzasFromMenu",  () -> {
            Object raw = server.processRequest("customer", "listPizzasFromMenu", params);
            List<String> menu;
            if (raw instanceof List) {
                @SuppressWarnings("unchecked")
                List<Object> tmp = (List<Object>) raw;
                menu = tmp.stream().map(String::valueOf).toList();
            } else if (raw instanceof String) {
                String s = (String) raw;
                // si c'est du JSON tableau, parser, sinon split lignes
                try {
                    menu = jsonMapper.readValue(s, new TypeReference<List<String>>() {});
                } catch (Exception e) {
                    menu = s.lines().toList();
                }
            } else {
                menu = List.of(String.valueOf(raw));
            }
            logger.info("Menu :");
            menu.forEach(logger::info);
            params.clear();
        });
        atoms.put("createPizza",  () -> {
            params.put("customer", customerToken);
            params.put("transactional", true);
            // Le contrôleur attend la clé "pizzaTemplateName"
            params.put("pizzaTemplateName", pizzaName);
            currentPizza = (String) server.processRequest("customer", "createPizzaFromMenu", params);
            logger.info("Customer {} chose a pizza on the menu: {}.", name, currentPizza);
            params.clear();
        });
        atoms.put("createCustomPizza",  () -> {
            params.put("customer", customerToken);
            params.put("transactional", true);
            params.put("baseName", currentBaseName);
            params.put("ingredientList", ingredientList);
            currentPizza = (String) server.processRequest("customer", "createCustomPizza", params);
            logger.info("Customer {} created custom pizza: {}.", name, currentPizza);
            params.clear();
            currentBaseName = null;
            ingredientList = null;
        });
        atoms.put("initiateEmptyPizza",  () -> {
            params.put("customer", customerToken);
            params.put("transactional", true);
            params.put("baseName", currentBaseName);
            // Le contrôleur expose la commande "initiateEmptyPizza"
            currentPizza = (String) server.processRequest("customer", "initiateEmptyPizza", params);
            logger.info("Customer {} created empty pizza: {}.", name, currentPizza);
            params.clear();
            currentBaseName = null;
        });
        atoms.put("addIngredientToPizza",  () -> {
            params.put("customer", customerToken);
            params.put("transactional", true);
            params.put("pizza", currentPizza);
            params.put("ingredientName", ingredientName);
            server.processRequest("customer", "addIngredientToPizza", params);
            logger.info("Customer {} added ingredient: {}.", name, ingredientName);
            params.clear();
        });
        atoms.put("removeIngredientFromPizza",  () -> {
            params.put("customer", customerToken);
            params.put("transactional", true);
            params.put("pizza", currentPizza);
            params.put("ingredientName", ingredientName);
            server.processRequest("customer", "removeIngredientFromPizza", params);
            logger.info("Customer {} removed ingredient: {}.", name, ingredientName);
            params.clear();
        });
        atoms.put("createCommand",  () -> {
            params.put("customer", customerToken);
            params.put("transactional", true);
            currentCommand = (String) server.processRequest("customer", "createCommand", params);
            currentCommandId = jsonMapper.readTree(currentCommand).get("id").asText();
            logger.info("Customer {} created command {}", name, currentCommandId);
            params.clear();
        });
        atoms.put("getCommand",  () -> {
            params.put("customer", customerToken);
            params.put("commandId", currentCommandId);
            currentCommand = (String) server.processRequest("customer", "getCommand", params);
            logger.info("Customer {} retrieved command {}:", name, currentCommandId);
            logger.info(currentCommand);
            params.clear();
        });
        atoms.put("addPizzaToCommand",  () -> {
            params.put("customer", customerToken);
            params.put("transactional", true);
            params.put("command", currentCommand);
            params.put("pizza", currentPizza);
            server.processRequest("customer", "addPizzaToCommand", params);
            logger.info("{} added pizza {} to command {}.", name, currentPizza, currentCommandId);
            params.clear();
            pizzaCount++;
        });
        atoms.put("removePizzaFromCommand",  () -> {
            params.put("customer", customerToken);
            params.put("transactional", true);
            params.put("command", currentCommand);
            params.put("pizza", currentPizza);
            server.processRequest("customer", "removePizzaFromCommand", params);
            logger.info("{} removed pizza {} from command {}.", name, currentPizza, currentCommandId);
            params.clear();
            pizzaCount--;
        });
        atoms.put("validateCommand",  () -> {
            params.put("customer", customerToken);
            params.put("transactional", true);
            params.put("command", currentCommand);
            params.put("paymentDone", true);
            server.processRequest("customer", "validateCommand", params);
            logger.warn(processingMarker, "{} validated command {}:", name, currentCommandId);
            logger.warn(processingMarker, currentCommand);
            params.clear();
        });
        atoms.put("isCommandReady",  () -> {
            params.put("customer", customerToken);
            params.put("command", currentCommand);
            boolean result = (boolean) server.processRequest("customer", "isCommandReady", params);
            logger.warn(processingMarker, "{} checked if command {} is ready: {}", name, currentCommandId, result);
            params.clear();
        });
        atoms.put("getAllCommandsForCustomer",  () -> {
            params.put("customer", customerToken);
            Object raw = server.processRequest("customer", "getAllCommandsForCustomer", params);
            List<String> allCommands;
            if (raw instanceof List) {
                @SuppressWarnings("unchecked")
                List<Object> tmp = (List<Object>) raw;
                allCommands = tmp.stream().map(String::valueOf).toList();
            } else if (raw instanceof String) {
                try {
                    allCommands = jsonMapper.readValue((String) raw, new TypeReference<List<String>>() {});
                } catch (Exception e) {
                    allCommands = List.of(String.valueOf(raw));
                }
            } else {
                allCommands = List.of(String.valueOf(raw));
            }
            logger.info("All commands:");
            allCommands.forEach(logger::info);
            params.clear();
        });
        atoms.put("createInvoice",  () -> {
            params.put("customer", customerToken);
            params.put("transactional", true);
            params.put("command", currentCommand);
            currentInvoiceId = (String) server.processRequest("customer", "createInvoice", params);
            logger.info("Customer {} created invoice {} for command {}", name, currentInvoiceId, currentCommandId);
            params.clear();
        });
        atoms.put("printInvoice",  () -> {
            params.put("customer", customerToken);
            params.put("invoiceId", currentInvoiceId);
            String printedInvoice = (String) server.processRequest("customer", "printInvoice", params);
            logger.info("Customer {} printing invoice {} for command {}:", name, currentInvoiceId, currentCommandId);
            logger.info(printedInvoice);
            params.clear();
        });
        atoms.put("getInvoice",  () -> {
            params.put("customer", customerToken);
            params.put("invoiceId", currentInvoiceId);
            currentInvoice = (String) server.processRequest("customer", "getInvoice", params);
            logger.info("Customer {} retrieved invoice {} for command {}:", name, currentInvoiceId, currentCommandId);
            logger.info(currentInvoice);
            params.clear();
        });
        // Création d'un client AMQP dédié pour la notification de commande prête +
        // Récupération de la commande +
        // Fermeture du client AMQP
        atoms.put("waitForCommandPickup", () -> {
          // Subscribe to shared exchange and bind to routing key customerName_commandId
            notificationAmqpClient = AmqpClient.startSharedExchangeClient("commands_exchange");
            String bindingKey = name + "_" + currentCommandId;
            notificationAmqpClient.receiveFromExchange("commands_exchange", bindingKey, commandCompleteCallback());

             while (!currentCommandReady) {
                 try {
                     logger.warn("Customer {} is waiting for command {}.", name, currentCommandId);
                     Thread.sleep(1000);
                 } catch (InterruptedException e) {
                     Thread.currentThread().interrupt();
                     throw new RuntimeException(e);
                 }
             }
             params.put("customer", customerToken);
             params.put("transactional", true);
             params.put("command", currentCommand);
             server.processRequest("customer", "pickUpCommand", params);
             logger.warn(processingMarker, "Customer {} picked up command {}!", name, currentCommandId);
             logger.warn(processingMarker, "{} starts eating {} pizza(s)...", name, pizzaCount);
             params.clear();
             currentCommandReady = false;
             pizzaCount = 0;
             // After picking up the command, clean up notification client and stop the actor
             if (atoms.containsKey("stopActor")) {
                 try {
                     atoms.get("stopActor").apply();
                 } catch (Exception e) {
                     logger.error("Error while stopping actor {}", name, e);
                 }
             }
         });

        // Atom to stop this actor: close AMQP client and log
        atoms.put("stopActor", () -> {
            logger.warn(processingMarker, "Stopping Customer actor {} and closing notification client.", name);
            if (notificationAmqpClient != null) {
                notificationAmqpClient = null;
            }
        });
     }

     /// //////////////////////////////////////// ///
     /// Mise à jour des paramètres des scénarios ///
     /// //////////////////////////////////////// ///

     /**
      * Définit le nom de l'ingrédient à ajouter ou supprimer.
      * @param ingredientName le nom de l'ingrédient
      */
     public void setIngredientName(String ingredientName) {
         this.ingredientName = ingredientName;
     }

     /**
      * Définit le nom de la pizza à créer à partir du menu.
      * @param pizzaName le nom de la pizza
      */
     public void setPizzaName(String pizzaName) {
         this.pizzaName = pizzaName;
     }

     /**
      * Définit le nom de la base pour la création d'une pizza personnalisée ou vide.
      * @param currentBaseName le nom de la base
      */
     public void setCurrentBaseName(String currentBaseName) {
         this.currentBaseName = currentBaseName;
     }

     /**
      * Définit la liste des ingrédients pour la création d'une pizza personnalisée.
      * @param ingredientList la liste des ingrédients
      */
     public void setIngredientList(List<String> ingredientList) {
         this.ingredientList = ingredientList;
     }

     /// ////////////////////////////////////// ///
     /// Récupération des résultats des scénarios ///
     /// ////////////////////////////////////// ///

     /**
      * Récupère le token du client après authentification.
      * @return Le token du client
      */
     public String getCustomerToken() {
         return customerToken;
     }

     /**
      * Récupère l'identifiant de la commande courante.
      * @return L'identifiant de la commande courante
      */
     public String getCurrentCommandId() {
         return currentCommandId;
     }

     /**
      * Récupère la pizza courante.
      * @return La pizza courante
      */
     public String getCurrentPizza() {
         return currentPizza;
     }

     /**
      * Récupère la commande courante.
      * @return La commande courante
      */
     public String getCurrentCommand() {
         return currentCommand;
     }

     /**
      * Récupère l'identifiant de la facture courante.
      * @return L'identifiant de la facture courante
      */
     public String getCurrentInvoiceId() {
         return currentInvoiceId;
     }

     /**
      * Récupère la facture courante.
      * @return La facture courante
      */
     public String getCurrentInvoice() {
         return currentInvoice;
     }

     /// ////////////////////////////////////// ///
     /// Scénarios supplémentaires (dynamiques) ///
     /// ////////////////////////////////////// ///

     /**
      * Définit le temps de livraison de la commande courante en le mettant à
      * un certain nombre de minutes dans le futur.
      * @param minutesFromNow Nombre de minutes à ajouter à l'heure actuelle pour définir le temps de livraison
      */
     public void setDeliveryDelay(int minutesFromNow) {
         this.deliveryDelay = minutesFromNow;
         LocalDateTime deliveryTime = LocalDateTime.now().plusMinutes(minutesFromNow);
         String deliveryTimeStr = deliveryTime.format(DELIVERY_TIME_FORMATTER);
         atoms.put("setDeliveryTime", () -> {
             currentCommand = currentCommand.replace("\"delivery\":null", "\"delivery\":\"" + deliveryTimeStr + "\"");
             logger.info("Set delivery time of command {} to {}", currentCommandId, deliveryTime);
             logger.info(currentCommand);
             params.clear();
         });
         this.runScenario("setDeliveryTime", true);
     }

     DeliverCallback commandCompleteCallback() {
         return (consumerTag, delivery) -> {
             String message = new String(delivery.getBody(), StandardCharsets.UTF_8);
             logger.info(AMQP_MARKER, " [x] Customer {} received command completion message on channel {}: '{}'",
                     name, delivery.getEnvelope().getRoutingKey(), message);
             if(message.contains(currentCommandId) && message.contains("\"customer\":" + this.customerToken) && !currentCommandReady) {
                 logger.info("Customer {} received something...", name);
                 this.atoms.get("isCommandReady").apply();
                 logger.warn(processingMarker, "Customer {} verified that command {} is ready.", name, currentCommandId);
                 try {
                     Thread.sleep(5000); // Le temps qu'il vienne chercher la pizza
                 } catch (InterruptedException e) {
                     Thread.currentThread().interrupt();
                     throw new RuntimeException(e);
                 }
                 currentCommandReady = true;
             }
         };
     }
 }
