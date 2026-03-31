package tiw.is.pizza.services;

import tiw.is.context.Context;
import tiw.is.annotations.service;
import tiw.is.annotations.MustBeInTransaction;
import tiw.is.pizza.dto.CommandDto;
import tiw.is.pizza.dto.CustomerDto;
import tiw.is.pizza.dto.PizzaDto;
import tiw.is.pizza.entities.Command;
import tiw.is.pizza.entities.Pizza;
import tiw.is.pizza.exceptions.MustBeInTransactionException;
import tiw.is.pizza.exceptions.PizzaAlreadyCookedException;
import tiw.is.pizza.handlers.CommandHandler;
import tiw.is.pizza.repositories.CommandRepository;
import tiw.is.pizza.repositories.CustomerRepository;
import tiw.is.pizza.repositories.PizzaRepository;

import java.util.List;

/**
 * Réalise les opérations métier liées aux commandes.
 * Création, update et interrogation par le client,
 * et visualisation des commandes en cours par les pizzaiolos.
 * Docs des méthodes : voir docs des contrôleurs.
 */
@service(name = "CommandService", category = "service-components", componentConfig = "class-name")
public class CommandService {
    protected PizzaRepository pizzaRepo;
    protected CustomerRepository customerRepo;
    protected CommandRepository commandRepo;
    static final int PREPARATION_DELAY = 5;
    protected CommandHandler commandHandler;


    public CommandService() {}

    public CommandService(Context context) {
        this.pizzaRepo = (PizzaRepository) context.lookup("/application/beans/PizzaRepository");
        this.customerRepo = (CustomerRepository) context.lookup("/application/beans/CustomerRepository");
        this.commandRepo = (CommandRepository) context.lookup("/application/beans/CommandRepository");
        this.commandHandler = (CommandHandler) context.lookup("/application/beans/CommandHandler");
    }

    /**
     * Pour les clients : création d'une commande.
     * @param customerDto Le client qui crée la commande
     * @return Une instance de <code>CommandDto</code> persistée en base
     */
    @MustBeInTransaction
    public CommandDto createCommand(CustomerDto customerDto) {
        Command command = new Command(customerRepo.findById(customerDto.login()));
        commandRepo.save(command);
        return CommandDto.fromEntity(command);
    }

    /**
     * Pour les clients : ajout d'une pizza à une commande.
     * @param commandDto La commande à mettre à jour
     * @param pizzaDto La pizza à ajouter dans la commande
     * @throws PizzaAlreadyCookedException Si la commande est déjà prête
     */
    @MustBeInTransaction
    public void addPizzaToCommand(CommandDto commandDto, PizzaDto pizzaDto) throws PizzaAlreadyCookedException {
        Command command = commandRepo.findById(commandDto.id());
        Pizza pizza = pizzaRepo.findById(pizzaDto.id());
        if(command.isReady()) {
            throw new PizzaAlreadyCookedException(null);
        }
        command.addPizza(pizza);
        commandRepo.save(command);
    }

    /**
     * Pour les clients : suppression d'une pizza d'une commande.
     * @param commandDto La commande à mettre à jour
     * @param pizzaDto La pizza à supprimer de la commande
     * @throws PizzaAlreadyCookedException Si la commande est déjà prête
     */
    @MustBeInTransaction
    public void removePizzaFromCommand(CommandDto commandDto, PizzaDto pizzaDto) throws PizzaAlreadyCookedException {
        Command command = commandRepo.findById(commandDto.id());
        Pizza pizza = pizzaRepo.findById(pizzaDto.id());
        if(command.isReady()) {
            throw new PizzaAlreadyCookedException(null);
        }
        command.removePizza(pizza);
        commandRepo.save(command);
    }

    /**
     * Pour les clients : validation de la commande.
     * @param commandDto La commande à valider
     * @throws MustBeInTransactionException Si la méthode n'est pas appelée dans une transaction
     */
    @MustBeInTransaction
    public void validateCommand(CommandDto commandDto, boolean paymentDone) throws MustBeInTransactionException {
        if (!paymentDone) {
            throw new IllegalStateException("Payment must be done before validating the command.");
        }

        // On crée une instance temporaire pour récupérer l'heure de livraison
        Command temp = CommandDto.toEntity(commandDto);
        Command command = commandRepo.findById(commandDto.id());
        command.setDeliveryTime(temp.getDeliveryTime());
        // Supprimé du TP5 : est géré par le workflow
        // command.startPreparation();
        commandRepo.save(command);

        // Patch "temporaire" pour que les anciens tests passent
        if(command.getDeliveryTime() != null) {
            commandHandler.dispatchCommand(command);
        }

    }

    /**
     * Recharge un CommandDto à partir de la base de données.
     * Utile pour s'assurer que les données sont à jour après une modification.
     * Permet d'éviter de manipuler des repositories dans les clients du service (tests, contrôleurs).
     * @param commandDto Le CommandDto à recharger (seul l'id est utilisé)
     * @return Un nouveau CommandDto avec les données à jour
     */
    public CommandDto reloadCommandDto(CommandDto commandDto) {
        return CommandDto.fromEntity(commandRepo.findById(commandDto.id()));
    }

    /**
     * Pour les clients : permet de savoir si une commande est prête.
     * @param commandDto La commande à tester
     * @return Un booléen qui indique si la commande est prête
     */
    public boolean isCommandReady(CommandDto commandDto) {
        return commandRepo.findById(commandDto.id()).isReady();
    }

    /**
     * Pour les clients : récapitule les commandes.
     * @param customerDto Le client dont on veut les commandes
     * @return La liste complète des commandes du client
     */
    public List<CommandDto> getAllCommandsForCustomer(CustomerDto customerDto) {
        return commandRepo.findByCustomer(customerDto.login()).stream().map(CommandDto::fromEntity).toList();
    }

    /**
     * Pour les pizzaiolos : permet d'indiquer qu'une commande est prête.
     * @param commandDto La commande à modifier
     */
    @MustBeInTransaction
    public void markAsFinished(CommandDto commandDto) {
        Command command = commandRepo.findById(commandDto.id());
        command.getPizzas().forEach(Pizza::setReady);
        commandRepo.save(command);
    }

    /**
     * Pour les pizzaiolos : permet d'indiquer qu'une pizza est cuite.
     *
     * @param pizzaDto La pizza à modifier
     */
    @MustBeInTransaction
    public void markAsCooked(PizzaDto pizzaDto) {
        Pizza pizza = pizzaRepo.findById(pizzaDto.id());
        pizza.setReady();
        pizzaRepo.save(pizza);
    }


    /**
     * Pour les pizzaiolos.
     * @return La liste des commandes en préparation
     */
    public List<CommandDto> getUnfinishedCommands() {
        return commandRepo.findAll().stream().filter(c -> !c.isReady())
                .map(CommandDto::fromEntity).toList();
    }

    /**
     * Pour les administrateurs.
     * @return La liste complète des commandes
     */
    public List<CommandDto> getAllCommands() {
        return commandRepo.findAll().stream().map(CommandDto::fromEntity).toList();
    }

    /**
     * /!\ AJOUT TP5.
     * Renvoie simplement le DTO correspondant à l'ID d'une commande.
     * @param id L'ID de la commande à rechercher
     * @return Une instance de <code>CommandDto</code> représentant la commande
     */
    public CommandDto getCommand(Long id) {
        Command command = commandRepo.findById(id);
        return command == null ? null : CommandDto.fromEntity(command);
    }

    @MustBeInTransaction
    public void pickUpCommand(CommandDto commandDto) {
        Command command = commandRepo.findById(commandDto.id());
        command.setPickedUp();
        commandRepo.save(command);
    }

    /**
     * Ferme les connexions AMQP (utilitaire)
     */
    public void closeDay() {
        if (commandHandler != null) {
            commandHandler.close();
        }
    }

    /**
     * Pour les administrateurs : permet de savoir si une commande a été récupérée.
     *
     * @param commandDto La commande à tester
     * @return Un booléen qui indique si la commande a été récupérée
     */
    public boolean isCommandPickedUp(CommandDto commandDto) {
        Command command = commandRepo.findById(commandDto.id());
        return command.isPickedUp();
    }
}
