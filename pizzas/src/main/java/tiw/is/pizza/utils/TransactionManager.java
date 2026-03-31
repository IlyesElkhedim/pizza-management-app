package tiw.is.pizza.utils;

import jakarta.persistence.EntityManager;
import tiw.is.annotations.Component;
import tiw.is.context.Context;

/**
 * Composant responsable de la gestion des transactions.
 * Encapsule la logique de démarrage, validation et rollback des transactions
 * pour éviter de mélanger cette responsabilité technique avec la logique métier
 * des services et contrôleurs.
 */
@Component
public class TransactionManager {
    protected EntityManager em;

    public TransactionManager() {}

    public TransactionManager(Context context) {
        this.em = (EntityManager) context.lookup("/application/beans/EntityManager");
    }

    /**
     * Démarre une nouvelle transaction.
     * À appeler avant d'exécuter des opérations nécessitant une transaction.
     */
    public void beginTransaction() {
        if (!em.getTransaction().isActive()) {
            em.getTransaction().begin();
        }
    }

    /**
     * Valide (commit) la transaction en cours.
     * À appeler après la réussite des opérations transactionnelles.
     */
    public void commitTransaction() {
        if (em.getTransaction().isActive()) {
            em.getTransaction().commit();
        }
    }

    /**
     * Annule (rollback) la transaction en cours.
     * À appeler en cas d'erreur lors des opérations transactionnelles.
     */
    public void rollbackTransaction() {
        if (em.getTransaction().isActive()) {
            em.getTransaction().rollback();
        }
    }

    /**
     * Vérifie si une transaction est actuellement active.
     * @return true si une transaction est en cours, false sinon
     */
    public boolean isTransactionActive() {
        return em.getTransaction().isActive();
    }

}