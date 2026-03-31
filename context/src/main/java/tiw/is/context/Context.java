package tiw.is.context;

import java.util.List;

public interface Context {
    void bind(String name, Object obj);      // ajouter un objet
    void rebind(String name, Object obj);    // remplacer un objet existant
    void unbind(String name);                // supprimer un objet
    void rename(String oldName, String newName); // changer le nom
    Object lookup(String name);              // récupérer un objet
    <T> List<T> getComponents(Class<T> type); // récupérer tous les composants d'un type
}

