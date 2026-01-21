/**
* Classe Machine : représente une machine du système distribué.
* Chaque machine gère ses propres ressources et participe aux réactions distribuées via le protocole Two-Phase Commit (2PC).
*
* Les méthodes PREPARE, COMMIT et ABORT sont appelées à distance via RMI. Elles sont synchronisées afin d’éviter les accès concurrents incohérents.
*
* Auteurs: 
*   - BALAN Melousta
*   - BITARI Hajar
*   - DIABIRA Issa
*   - DIAWARA Mohamed
*/

import java.rmi.RemoteException;
import java.rmi.server.UnicastRemoteObject;
import java.util.Map;
import java.util.Set;
import java.util.logging.*;

public class Machine extends UnicastRemoteObject implements IMachine {

    private static final Logger logger = Logger.getLogger(Machine.class.getName());
    private final Map<String, Resource> resources;
    private final Set<String> lockedResources;
    private final String machineName;

    /**
     * Constructeur d’une machine RMI.
     *
     * @param resources ressources locales de départ
     * @param lockedResources ensemble utilisé pour gérer les verrous
     * @param machineName nom d’enregistrement RMI (Machine1, Machine2…)
     */
    public Machine(Map<String, Resource> resources,
                   Set<String> lockedResources,
                   String machineName) throws RemoteException {

        super(); 

        this.resources = resources;
        this.lockedResources = lockedResources;
        this.machineName = machineName;

        configureLogger();
    }

    private void configureLogger() {

        try {
            String filename = machineName + ".log";

            FileHandler fh = new FileHandler(filename, true); 
            fh.setFormatter(new SimpleFormatter());
            logger.addHandler(fh);

            logger.setUseParentHandlers(true); 

            logger.info("\nDÉMARRAGE DE " + machineName + " : ");

        } catch (Exception e) {
            System.err.println("Erreur configuration logger : " + e.getMessage());
        }
    }

    //PHASE PREPARE
    @Override
    public synchronized boolean prepare(Reaction reaction) throws RemoteException {

        logger.info("PREPARE reçu pour réaction : " + reaction);

        Map<String, Integer> required = reaction.getRequiredResources();

        //Vérification quantités disponibles
        for (var entry : required.entrySet()) {

            String name = entry.getKey();
            int needed = entry.getValue();

            Resource local = resources.get(name);
            if (local == null)
                continue;

            if (local.getQuantity() < needed) {
                logger.info("REFUS : quantité insuffisante pour " + name);
                return false;
            }
        }

        //Vérification absence verrous
        for (String name : required.keySet()) {

            if (resources.containsKey(name) && lockedResources.contains(name)) {
                logger.info("REFUS : ressource déjà verrouillée : " + name);
                return false;
            }
        }

        //Verrouillage local
        for (String name : required.keySet()) {

            if (resources.containsKey(name)) {
                lockedResources.add(name);
            }
        }

        logger.info("ACCEPTÉ : ressources verrouillées " + lockedResources);
        return true;
    }

    //PHASE COMMIT
    @Override
    public synchronized void commit(Reaction reaction) throws RemoteException {

        logger.info("COMMIT reçu pour réaction : " + reaction);

        Map<String, Integer> required = reaction.getRequiredResources();
        Map<String, Integer> produced = reaction.getProducedResources();

        //Consommation ressources locales
        for (var entry : required.entrySet()) {

            String name = entry.getKey();
            int amount = entry.getValue();

            Resource local = resources.get(name);
            if (local == null)
                continue;

            int newQty = local.getQuantity() - amount;
            resources.put(name, new Resource(name, newQty));

            logger.info("Consommé : " + amount + name + " : nouvelle quantité = " + newQty);
        }

        //Production de ressources
        for (var entry : produced.entrySet()) {

            String name = entry.getKey();
            int amount = entry.getValue();

            Resource local = resources.get(name);
            if (local == null)
                continue;

            int newQty = local.getQuantity() + amount;
            resources.put(name, new Resource(name, newQty));

            logger.info("Ajouté : " + amount + name + " : total = " + newQty);
        }

        lockedResources.clear();
        logger.info("Verrous libérés.");
    }

    //PHASE ABORT
    @Override
    public synchronized void abort(Reaction reaction) throws RemoteException {

        logger.info("ABORT reçu pour réaction : " + reaction);

        lockedResources.clear();
        logger.info("Verrous libérés.");
    }
}
