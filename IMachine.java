/**
*Interface IMachine (RMI)
* Cette interface définit les méthodes distantes exposées par un objet Machine à travers Java RMI.
*
* Rôle :
*  Permet à un Executeur distant d'ordonner :
*  - prepare(reaction)
*  - commit(reaction)
*  - abort(reaction)
*
* C’est une implémentation fidèle du protocole Two-Phase Commit dans un environnement distribué.
*
* Considérations importantes :
*  - toutes les méthodes doivent être RemoteException, obligatoire RMI
*  - la synchronisation des accès aux ressources est implémentée dans Machine, pas dans l’interface
*  - l'interface assure l'indépendance : toutes les Machines peuvent être déployées sur des machines physiques différentes
*
* Auteurs: 
*   - BALAN Melousta
*   - BITARI Hajar
*   - DIABIRA Issa
*   - DIAWARA Mohamed
*/

import java.rmi.Remote;
import java.rmi.RemoteException;

public interface IMachine extends Remote {
    boolean prepare(Reaction r) throws RemoteException;
    void commit(Reaction r) throws RemoteException;
    void abort(Reaction r) throws RemoteException;
}
