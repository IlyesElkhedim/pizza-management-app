package tiw.is.web.server;

import org.picocontainer.PicoContainer;

/**
 * Interface générique d'un annuaire.
 * Cette interface dérive de <code>PicoContainer</code> par _convenience_ pour lancer le serveur,
 * mais vous pouvez faire autrement...
 */
public interface IDirectory extends PicoContainer {
    /**
     * Permet de retrouver un objet bindé avec le nom donné.
     * @param name Le nom à rechercher
     * @return un composant bindé avec ce nom ou null
     */
    Object lookup(String name);

    /**
     * Enregistre un composant avec un nom donné.
     * @param component Le composant à binder
     * @param name Le nom du composant dans l'annuaire
     */
    void bind(Object component, String name);

    /**
     * (Ré-)enregistre un composant avec un nom donné.
     * Si un composant est déjà bindé avec ce nom, le remplace,
     * Sinon, même effet que <code>bind()</code>
     * @param component Le composant à binder
     * @param name Le nom du composant dans l'annuaire
     */
    void rebind(Object component, String name);

    /**
     * Supprime de l'annuaire un composant bindé avec un nom donné.
     * Si aucun composant n'est bindé avec ce nom, ne fait rien.
     * @param name Le nom du composant à supprimer
     */
    void unbind(String name);
}
