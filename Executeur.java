/**
 * Classe Executeur : représentant un exécuteur dans un système distribué avec le protocole
 * Two-Phase Commit (2PC).
 *
 * <p>L’exécuteur agit comme coordinateur :</p>
 * <ul>
 *     <li>il choisit aléatoirement une réaction,</li>
 *     <li>il identifie automatiquement les machines possédant les ressources nécessaires,</li>
 *     <li>il exécute le protocole 2PC (PREPARE → COMMIT ou ABORT),</li>
 *     <li>il enregistre chaque tentative dans un fichier CSV,</li>
 *     <li>il recommence indéfiniment en respectant un délai fixe.</li>
 * </ul>
 *
 * <h3>NOUVEAU FORMAT D’EXÉCUTION (multi-machines, multi-ordinateurs)</h3>
 *
 * L’exécuteur se lance désormais avec une syntaxe permettant de préciser :
 * <ul>
 *     <li>une liste de machines distantes accessibles via RMI,</li>
 *     <li>leurs ressources locales,</li>
 *     <li>les réactions chimiques possibles.</li>
 * </ul>
 *
 * <pre>
 *     java Executeur &lt;pauseMs&gt; &lt;MachineDef1&gt; &lt;MachineDef2&gt; ... &lt;Reaction1&gt; &lt;Reaction2&gt; ...
 * </pre>
 *
 * Format MachineDef :
 *
 * <pre>
 *     ip:port/MachineX:R1,R2,R3
 * </pre>
 *
 * Exemple complet (Linux/Mac) :
 *
 * <pre>
 *     java Executeur 2000 \
 *         192.168.1.10:2001/Machine1:A,B \
 *         192.168.1.11:2002/Machine2:C \
 *         192.168.1.12:2003/Machine3:D,E \
 *         1A+1B->1C 1C+1D->1E
 * </pre>
 *
 * Exemple complet (Windows PowerShell) :
 *
 * <pre>
 *     java Executeur 2000 ^
 *         192.168.1.10:2001/Machine1:A,B ^
 *         192.168.1.11:2002/Machine2:C ^
 *         192.168.1.12:2003/Machine3:D,E ^
 *         1A+1B->1C 1C+1D->1E
 * </pre>
 *
 * <p>Chaque ressource est automatiquement associée à la machine qui l’héberge.
 * L’exécuteur peut donc fonctionner avec 2 machines ou 20 machines, en local ou sur plusieurs ordinateurs.</p>
 *
 * <h3>Fichiers générés</h3>
 * <ul>
 *     <li><code>Executeur_PID.log</code> : journal d’activité textuel</li>
 *     <li><code>Executeur_DATA_PID.csv</code> : enregistrement statistique (timestamp, réaction, issue)</li>
 * </ul>
 *
 * @author BALAN Melousta & BITARI Hajar & DIABIRA Issa & DIAWARA Mohamed
 */



import java.io.FileWriter;
import java.io.PrintWriter;
import java.rmi.Naming;
import java.rmi.RemoteException;
import java.util.*;
import java.util.logging.FileHandler;
import java.util.logging.Logger;
import java.util.logging.SimpleFormatter;

public class Executeur {

    private static final Logger logger = Logger.getLogger(Executeur.class.getName());
    private static PrintWriter csvWriter;

    private long totalTransactions = 0;
    private long committedTransactions = 0;

    private final List<Reaction> reactions;
    private final Map<String, IMachine> resourceLocation;
    private final Random random = new Random();
    private final long pauseMillis;

    public Executeur(List<Reaction> reactions,
                     Map<String, IMachine> resourceLocation,
                     long pauseMillis) {

        this.reactions = reactions;
        this.resourceLocation = resourceLocation;
        this.pauseMillis = pauseMillis;
    }

    public void runLoop() {

        while (true) {

            Reaction chosen = reactions.get(random.nextInt(reactions.size()));
            logger.info("Réaction choisie : " + chosen);

            Set<IMachine> participants = new HashSet<>();

            for (String resName : chosen.getAllInvolvedResourceNames()) {

                IMachine m = resourceLocation.get(resName);

                if (m != null) {
                    participants.add(m);
                } else {
                    logger.warning("Aucune machine trouvée pour la ressource : " + resName);
                }
            }

            boolean allOk = true;

            for (IMachine m : participants) {
                try {
                    boolean ok = m.prepare(chosen);

                    if (!ok) {
                        logger.info("PREPARE refusé -> passage en ABORT");
                        allOk = false;
                    }

                } catch (RemoteException e) {
                    logger.warning("Erreur PREPARE : " + e.getMessage());
                    allOk = false;
                }
            }

            for (IMachine m : participants) {
                try {
                    if (allOk) {
                        logger.info("COMMIT envoyé");
                        m.commit(chosen);
                    } else {
                        logger.info("ABORT envoyé");
                        m.abort(chosen);
                    }

                } catch (RemoteException e) {
                    logger.warning("Erreur COMMIT/ABORT : " + e.getMessage());
                }
            }

            totalTransactions++;
            if (allOk) {
                committedTransactions++;
            }

            long now = System.currentTimeMillis();
            String outcome = allOk ? "COMMIT" : "ABORT";

            synchronized (Executeur.class) {
                if (csvWriter != null) {
                    csvWriter.println(now + ";" + chosen.toString() + ";" + outcome);
                    csvWriter.flush();
                }
            }

            logger.info("STAT: committed=" + committedTransactions + " / total=" + totalTransactions);

            try {
                Thread.sleep(pauseMillis);
            } catch (InterruptedException ignored) {}
        }
    }

    private static Reaction parseReaction(String rule) {
        String[] parts = rule.split("->");
        return new Reaction(parseSide(parts[0]), parseSide(parts[1]));
    }

    private static Map<String, Integer> parseSide(String side) {

        Map<String, Integer> m = new HashMap<>();
        String[] tokens = side.split("\\+");

        for (String t : tokens) {

            t = t.trim();
            if (t.isEmpty()) continue;

            int i = 0;
            while (i < t.length() && Character.isDigit(t.charAt(i))) {
                i++;
            }

            int qty = (i == 0) ? 1 : Integer.parseInt(t.substring(0, i));
            String name = t.substring(i);

            m.put(name, qty);
        }

        return m;
    }

    public static void main(String[] args) throws Exception {

        if (args.length < 3) {
            System.out.println("Usage : java Executeur <pauseMs> <MachineDef1> <MachineDef2> ... <Reaction1> <Reaction2> ...");
            System.out.println("Format MachineDef : ip:port/MachineX:R1,R2,R3");
            return;
        }

        long pause = Long.parseLong(args[0]);

        int pid = new Random().nextInt(10000);

        FileHandler fh = new FileHandler("Executeur_" + pid + ".log", false);
        fh.setFormatter(new SimpleFormatter());
        logger.addHandler(fh);
        logger.info("Démarrage Executeur (PID = " + pid + ")");

        csvWriter = new PrintWriter(new FileWriter("Executeur_DATA_" + pid + ".csv", false));
        csvWriter.println("timestamp;reaction;outcome");

        Map<String, IMachine> resourceLocation = new HashMap<>();
        List<Reaction> reactions = new ArrayList<>();

        int index = 1;

        while (index < args.length && args[index].contains(":") && args[index].contains("/")) {

            String def = args[index];

            String[] hostParts = def.split("/");
            String hostPart = hostParts[0];
            String machinePart = hostParts[1];

            String[] machineParts = machinePart.split(":");
            String machineName = machineParts[0];
            String resourceList = machineParts[1];

            String url = "rmi://" + hostPart + "/" + machineName;
            IMachine machine = (IMachine) Naming.lookup(url);

            logger.info("Connecté à " + url);

            for (String res : resourceList.split(",")) {
                resourceLocation.put(res.trim(), machine);
            }

            index++;
        }

        for (int i = index; i < args.length; i++) {
            reactions.add(parseReaction(args[i]));
        }

        Executeur exe = new Executeur(reactions, resourceLocation, pause);
        exe.runLoop();
    }
}
