package tiw.is.pizza.repositories;

import jakarta.persistence.EntityManager;
import tiw.is.context.Context;
import tiw.is.pizza.entities.Customer;
import tiw.is.pizza.exceptions.MustBeInTransactionException;
import tiw.is.annotations.data;

import java.util.List;

@data(name = "CustomerRepository", category = "repository-components", componentConfig = "class-name")
public class CustomerRepository {
    protected EntityManager em;

    public CustomerRepository() {}

    public CustomerRepository(Context context) {
        this.em = (EntityManager) context.lookup("/application/persistence/EntityManager");
    }

    /**
     * Cherche un client par son nom.
     * @param login le login du client cherché
     * @return une instance de <code>Customer</code> en base avec le même login
     */
    public Customer findById(String login) {
        return em.find(Customer.class, login);
    }

    public List<Customer> findByName(String name)  {
        return em.createNamedQuery("Customer.findByName", Customer.class).setParameter("custName", name).getResultList();
    }

    public List<Customer> findAll() {
        return em.createQuery("SELECT c FROM Customer c", Customer.class).getResultList();
    }

    /**
     * Sauvegarde un client.
     * @param customer Le client à sauvegarder
     * @return Le client sauvegardé
     */
    public Customer save(Customer customer) {
        if (!em.getTransaction().isActive()) {
            throw new MustBeInTransactionException();
        }
        if (em.contains(customer)) {
            return em.merge(customer);
        } else {
            em.persist(customer);
            return customer;
        }
    }
}
