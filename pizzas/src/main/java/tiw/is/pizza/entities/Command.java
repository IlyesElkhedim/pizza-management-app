package tiw.is.pizza.entities;

import jakarta.persistence.*;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Classe d'association entre une pizza et un client.
 * Cette classe pourra être améliorée dans la suite de l'UE.
 */
@Entity
public class Command {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    private Customer customer;
    @OneToMany(cascade = CascadeType.ALL)
    private List<Pizza> pizzas = new ArrayList<>();

    private final LocalDateTime creationTime;
    private LocalDateTime deliveryTime;
    private float price = 0.0f;
    private boolean pickedUp = false; // Indique si la commande a été récupérée par le client

    /**
     * Pour JPA.
     */
    public Command() {
        this.creationTime = LocalDateTime.now();
    }

    /**
     * Crée une nouvelle commande.
     *
     * @param customer Le client qui a commandé
     */
    public Command(Customer customer) {
        this();
        this.customer = customer;
    }

    public Long getId() {
        return id;
    }

    public Customer getCustomer() {
        return customer;
    }

    public void addPizza(Pizza pizza) {
        this.pizzas.add(pizza);
        this.setPrice();
    }

    public void removePizza(Pizza pizza) {
        this.pizzas.remove(pizza);
        this.setPrice();
    }

    public List<Pizza> getPizzas() {
        return pizzas;
    }

    public void startPreparation() {
        pizzas.forEach(Pizza::startPreparation);
    }

    /**
     * La commande est prête si la (les) pizza(s) de la commande est (sont) prête(s).
     * Une commande vide ne peut pas être considérée comme être prête.
     *
     * @return Un booléen qui indique si la commande peut être récupérée par le client.
     */
    public boolean isReady() {
        return !pizzas.isEmpty() && pizzas.stream().allMatch(Pizza::isReady);
    }

    /**
     * La date et l'heure de création de la commande (pour la facturation).
     *
     * @return la date et l'heure de création de la commande
     */
    public LocalDateTime getCreationTime() {
        return creationTime;
    }

    /**
     * Calcule le prix total de la commande en sommant le prix des pizzas.
     */
    public void setPrice() {
        this.price = pizzas.stream().map(Pizza::getPrice).reduce(0f, Float::sum);
    }

    /**
     * @return le prix total de la commande
     */
    public float getPrice() {
        return price;
    }

    @Override
    public String toString() {
        return this.id == null ? "Unregistered command" : this.id.toString();
    }


    public LocalDateTime getDeliveryTime() {
        return deliveryTime;
    }

    public void setDeliveryTime(LocalDateTime deliveryTime) {
        this.deliveryTime = deliveryTime;
    }

    /**
     * Marque la commande comme récupérée par le client.
     * Ne doit pas être appelée si la commande n'est pas prête.
     *
     * @throws IllegalStateException si la commande n'est pas prête
     */
    public void setPickedUp() throws IllegalStateException {
        if (!isReady()) {
            throw new IllegalStateException("Cannot pick a command that is not ready.");
        }
        this.pickedUp = true;
    }

    public boolean isPickedUp() {
        return pickedUp;
    }
}
