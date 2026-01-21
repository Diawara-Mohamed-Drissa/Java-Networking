/*Serveur RMI pour une Machine
* 
* Cette classe sert à démarrer une instance de Machine comme service RMI.
* Chaque Machine possède des ressources locales, participe au protocole 2PC, et écrit son propre fichier de log.
*
*
* Désormais, la version distribuée supporte plusieurs ordinateurs : 
*
* Usage :
*     java MachineServer <ip> <port> <id> <Ressource:Quantite>...
*
* Exemple :
*     java MachineServer 192.168.1.10 2002 1 A:50 B:20 C:10
*
* Cela crée :
*   - Machine1 sur l’adresse IP 192.168.1.10 et le port 2002
*   - Ressources locales (A=50, B=20, C=10)
*   - Fichier log : Machine1.log
*   - Publication RMI : rmi://192.168.1.10:2002/Machine1
*
* Auteurs: 
*   - BALAN Melousta
*   - BITARI Hajar
*   - DIABIRA Issa
*   - DIAWARA Mohamed
*/



import java.rmi.Naming;
import java.rmi.registry.LocateRegistry;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.logging.Logger;

/**
 * Serveur RMI pour une Machine.
 *
 * <p>Cette classe sert à démarrer une instance de Machine comme service RMI.
 * Chaque Machine possède des ressources locales, participe au protocole 2PC,
 * et écrit son propre fichier de log.</p>
 *
 * <h3>NOUVEAU FORMAT (exécution sur plusieurs ordinateurs)</h3>
 *
 * <pre>
 *     java MachineServer  &lt;port&gt; &lt;ip&gt; &lt;id&gt; &lt;Ressource:Quantite&gt;...
 * </pre>
 *
 * Exemple :
 *
 * <pre>
 *     java MachineServer 192.168.1.10 2002 1 A:50 B:20 C:10
 * </pre>
 *
 * Cela crée :
 * <ul>
 *   <li>Machine1</li>
 *   <li>Ressources : A=50, B=20, C=10</li>
 *   <li>Publication RMI : rmi://192.168.1.10:2002/Machine1</li>
 *   <li>Fichier log : Machine1.log</li>
 * </ul>
 *
 * <p>L’ancien format :</p>
 * <pre>
 *     java MachineServer 1 A:5 B:3 C:10
 * </pre>
 * n’est plus utilisé.
 *
 * @author BALAN Melousta, BITARI Hajar, DIABIRA Issa, DIAWARA Mohamed
 */
public class MachineServer {

    private static final Logger logger = Logger.getLogger(MachineServer.class.getName());

    public static void main(String[] args) throws Exception {

        /*
         * NOUVEAU FORMAT IMPOSÉ POUR SUPPORTER PLUSIEURS ORDINATEURS :
         *
         *     java MachineServer <ip> <port> <id> <Ressource:Quantite>...
         *
         * Exemple :
         *     java MachineServer 192.168.1.10 2002 1 A:50 B:20 C:10
         *
         * Tous les commentaires existants sont conservés.
         */

        if (args.length < 3) {
            System.out.println("Usage : java MachineServer <ip> <port> <id> <Ressource:Quantite>...");
            System.out.println("Exemple : java MachineServer 192.168.1.10 2002 1 A:5 B:3 C:10");
            return;
        }

        String ip = args[0];
        int port = Integer.parseInt(args[1]);
        int id = Integer.parseInt(args[2]);

        String machineName = "Machine" + id;

        logger.info("Démarrage de " + machineName + " : ");

        Map<String, Resource> ressources = new HashMap<>();
        for (int i = 3; i < args.length; i++) {

            String token = args[i]; 
            String[] parts = token.split(":");

            if (parts.length != 2) {
                System.out.println("Format incorrect pour : " + token + " (attendu : NOM:QTE)");
                continue;
            }

            String name = parts[0];
            int qty = Integer.parseInt(parts[1]);

            ressources.put(name, new Resource(name, qty));
        }

        Set<String> locked = new HashSet<>();

        Machine machine = new Machine(ressources, locked, machineName);

        String url = "rmi://" + ip + ":" + port + "/" + machineName;

        try {
            LocateRegistry.createRegistry(port);
            logger.info("Registre RMI lancé sur le port " + port);
        } catch (Exception e) {
            logger.info("Registre RMI déjà actif sur le port " + port);
        }

        Naming.rebind(url, machine);

        System.out.println(machineName + " démarrée avec les ressources : " + ressources);
        System.out.println("Enregistrée sous : " + url);

        logger.info("Machine " + id + " initialisée correctement.");
        logger.info("Ressources : " + ressources);
        logger.info("Machine publiée sous : " + url);
    }
}
