package seg3x02.carhms.application.usecases

/**
 * Raison du dernier refus d'une commande sur le fil d'exécution courant.
 * Les commandes gardent les signatures des livrables 1 et 2 (null ou false en cas de refus) ;
 * l'adaptateur Web lit cette raison pour l'afficher à l'utilisateur.
 */
object UseCaseOutcome {
    private val reason = ThreadLocal<String?>()

    fun lastRefusalReason(): String? = reason.get()

    /** Remis à zéro au début de chaque requête Web et de chaque commande. */
    fun clear() = reason.remove()

    internal fun refused(message: String?) = reason.set(message ?: "Opération refusée")
}
