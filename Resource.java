/**
 * Cette classe représente une ressource locale d’une machine.
 *
 * Exemple : ("A", 5) signifie qu’il y a 5 unités de ressource A.
 *
 * Décisions de conception :
 *  - La classe est immuable :
 *      - Tous les attributs sont final
 *      - Modifier une ressource pour créer un nouvel objet
 *   Cela évite les problèmes de concurrence, même sans synchronisation.
 *
 *  - Serializable :
 *      Les ressources peuvent être transmises dans des structures partagées.
 *
 * Rôle dans le système :
 *  - Stockée dans les maps de Machine (locales)
 *  - Utilisée pour afficher les états et calculer les quantités disponibles
 *
 * Auteurs: 
 *      - BALAN Melousta
 *      - BITARI Hajar
 *      - DIABIRA Issa
 *      - DIAWARA Mohamed
 */

import java.io.Serializable;

public class Resource implements Serializable {

    private static final long serialVersionUID = 1L;
    private final String name;
    private final int quantity;

    public Resource(String name, int quantity) {
        this.name = name;
        this.quantity = quantity;
    }

    public String getName() {
        return name;
    }

    public int getQuantity() {
        return quantity;
    }

    @Override
    public String toString() {
        return "(" + name + "," + quantity + ")";
    }
}
