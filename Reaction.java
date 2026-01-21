/**
 * Une Reaction représente une règle de transformation de ressources.
 * Exemple : 2A + 3C -> 2B
 *
 * Rôle :
 *  Description:
 *      - Ressources nécessaires (côté gauche),
 *      - Ressources produites (côté droit),
 *  avec leurs quantités respectives.
 *
 *  Responsabilités de la classe :
 *      - Stocker les ressources nécessaires sous forme d’un Map<String,Integer>
 *      - Stocker les ressources produites sous le même format
 *      - Fournir des méthodes d’accès utilisées par les machines et les exécutors
 *
 * Décisions de conception :
 *      - Les maps sont immutables une fois construites, garantissant la sécurité dans un contexte multithread
 *      - La classe est Serializable car les objets Reaction sont transmis via RMI
 *      - Le toString() produit une représentation lisible pour le logging
 *
 * Exemple d'utilisation :
 *  Le parseur dans Executeur peut convertir un texte ("2A+1B->3C") en Reaction.
 *
 * Atomicité :
 *  Une Reaction n'est qu'un modèle donc elle ne modifie rien. La modification des ressources a lieu uniquement dans Machine.commit().
 *
 * Auteurs: 
 *      - BALAN Melousta
 *      - BITARI Hajar
 *      - DIABIRA Issa
 *      - DIAWARA Mohamed
 */

import java.io.Serializable;
import java.util.Collections;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.logging.Logger;
import java.util.stream.Collectors;

public class Reaction implements Serializable {

    private static final Logger logger = Logger.getLogger(Reaction.class.getName());
    private final Map<String, Integer> requiredResources;
    private final Map<String, Integer> producedResources;

    public Reaction(Map<String, Integer> required, Map<String, Integer> produced) {
        this.requiredResources = Collections.unmodifiableMap(required);
        this.producedResources = Collections.unmodifiableMap(produced);

        logger.info("Nouvelle réaction créée : " + this);
    }

    //MÉTHODES UTILISÉES PAR Machine.java 
    public Map<String, Integer> getRequiredResources() {
        return requiredResources;
    }

    public Map<String, Integer> getProducedResources() {
        return producedResources;
    }

    public Set<String> getAllInvolvedResourceNames() {
        Set<String> set = new HashSet<>(requiredResources.keySet());
        set.addAll(producedResources.keySet());
        return set;
    }

    @Override
    public String toString() {
        String req = requiredResources.entrySet()
                .stream()
                .map(e -> e.getValue() + e.getKey())
                .collect(Collectors.joining(" + "));

        String prod = producedResources.entrySet()
                .stream()
                .map(e -> e.getValue() + e.getKey())
                .collect(Collectors.joining(" + "));

        return req + " -> " + prod;
    }
}
