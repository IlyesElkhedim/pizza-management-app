package tiw.is.pizza.entities;

import jakarta.persistence.*;

/**
 * Un client qui commande des pizzas.
 */
@Entity
@NamedQuery(name = "Customer.findByName", query = "SELECT c FROM Customer c WHERE c.name = :custName")
public class Customer {
    @Id
    private String login;
    private String name;

    /**
     * Pour JPA.
     */
    public Customer() {
    }

    public Customer(String login, String name) {
        this.login = login;
        this.name = name;
    }

    public String getLogin() {
        return login;
    }

    public void setLogin(String login) {
        this.login = login;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (o == null || getClass() != o.getClass()) {
            return false;
        }
        Customer customer = (Customer) o;
        return login.equals(customer.login) && name.equals(customer.name);
    }

    @Override
    public int hashCode() {
        return login.hashCode();
    }

    @Override
    public String toString() {
        return login;
    }
}
