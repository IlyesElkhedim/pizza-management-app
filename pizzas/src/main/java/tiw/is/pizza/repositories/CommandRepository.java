package tiw.is.pizza.repositories;

import jakarta.persistence.EntityManager;
import tiw.is.context.Context;
import tiw.is.annotations.data;
import tiw.is.pizza.entities.Command;
import tiw.is.pizza.exceptions.MustBeInTransactionException;

import java.util.List;

@data(name = "CommandRepository", category = "repository-components", componentConfig = "class-name")
public class CommandRepository  {
    protected EntityManager em;

    public CommandRepository() {}

    public CommandRepository(Context context) {
        this.em = (EntityManager) context.lookup("/application/persistence/EntityManager");
    }

    /**
     * Sauvegarde une commande.
     * @param command La commande à sauvegarder
     * @return La commande sauvegardée
     */
    public Command save(Command command) {
        if (!em.getTransaction().isActive()) {
            throw new MustBeInTransactionException();
        }
        if (em.contains(command)) {
            return em.merge(command);
        } else {
            em.persist(command);
            return command;
        }
    }

    /**
     * Cherche une commande par son identifiant.
     * @param id L'identifiant de la commande cherchée
     * @return une instance d'<code>Command</code> en base avec cet identifiant
     */
    public Command findById(Long id) {
        return em.find(Command.class, id);
    }

    public List<Command> findAll() {
        return em.createQuery("SELECT c FROM Command c", Command.class).getResultList();
    }

    public List<Command> findByCustomer(String login) {
        return findAll().stream().filter(c -> c.getCustomer().getLogin().equals(login)).toList();
    }
}
