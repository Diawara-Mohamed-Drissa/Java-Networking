/**
 * Classe Test : lanceur global du système distribué
 * 
 * Cette classe a pour objectif de lancer automatiquement l’ensemble du système :
 *      - le registre RMI,
 *      - les différentes machines qui hébergent les ressources,
 *      - plusieurs exécutors chargés d'exécuter les réactions en boucle
 *
 * Elle simule ainsi un environnement distribué complet où chaque composant tourne dans sa propre JVM, comme si le système s’exécutait sur plusieurs ordinateurs.
 *
 * Fonctionnement:
 *      - lancer rmiregistry (nécessaire au fonctionnement de RMI)
 *      - Démarrer plusieurs MachineServer, chacun avec ses ressources locales
 *      - Démarrer plusieurs Executeur, chacun ayant ses propres réactions
 *      - laisser tourner le système pendant la durée spécifiée
 *      - terminer proprement tous les processus
 *
 * Auteurs: 
 *      - BALAN Melousta
 *      - BITARI Hajar
 *      - DIABIRA Issa
 *      - DIAWARA Mohamed
 */

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.List;

public class Test {

    private static final List<Process> processes = new ArrayList<>();

    private static Process launch(String... cmd) throws Exception {
        ProcessBuilder pb = new ProcessBuilder(cmd);

        pb.redirectErrorStream(true);

        Process proc = pb.start();
        processes.add(proc);

        new Thread(() -> {
            try (BufferedReader br =
                         new BufferedReader(new InputStreamReader(proc.getInputStream()))) {

                String line;
                while ((line = br.readLine()) != null) {
                    System.out.println("[PROC] " + line);
                }

            } catch (Exception ignored) {}
        }).start();

        return proc;
    }

    private static void stopAll() {
        System.out.println("ARRÊT DE TOUS LES PROCESSUS");
        for (Process p : processes) {
            p.destroy();
        }
    }

    public static void main(String[] args) throws Exception {

        if (args.length < 2) {
            System.out.println("Usage : java Test <durationSeconds> <Machines...> --exe <pause> <rules...> --exe <pause> <rules...>");
            return;
        }

        int duration = Integer.parseInt(args[0]);
        System.out.println("Lancement du système pour " + duration + " secondes");

        System.out.println("\n[INFO] Lancement de rmiregistry : ");
        launch("rmiregistry");

        Thread.sleep(1000);

        int index = 1;

        while (index < args.length && args[index].contains("/") ) {

            String def = args[index];

            String[] p1 = def.split("/");
            String host = p1[0];
            String[] p2 = p1[1].split(":");

            String machineName = p2[0];
            String resourceList = p2[1];

            String[] hp = host.split(":");
            String ip = hp[0];
            String port = hp[1];

            List<String> cmd = new ArrayList<>();
            cmd.add("java");
            cmd.add("MachineServer");
            cmd.add(ip);
            cmd.add(port);
            cmd.add(machineName.replace("Machine", ""));

            for (String r : resourceList.split(",")) {
                cmd.add(r + ":50");
            }

            System.out.println("\n[INFO] Lancement " + machineName + " : ");
            launch(cmd.toArray(new String[0]));

            index++;
        }

        Thread.sleep(1500);

        while (index < args.length) {

            if (!args[index].equals("--exe")) break;
            index++;

            long pause = Long.parseLong(args[index]);
            index++;

            List<String> exeCmd = new ArrayList<>();
            exeCmd.add("java");
            exeCmd.add("Executeur");
            exeCmd.add(Long.toString(pause));

            int mc = 1;
            for (String a : args) {
                if (a.contains("/") ) {
                    exeCmd.add(a);
                }
            }

            while (index < args.length && !args[index].equals("--exe")) {
                exeCmd.add(args[index]);
                index++;
            }

            System.out.println("\n[INFO] Lancement d'un Executeur : ");
            launch(exeCmd.toArray(new String[0]));
        }

        Thread.sleep(duration * 1000L);

        stopAll();
        System.out.println("\nFIN DU TEST");
    }
}
