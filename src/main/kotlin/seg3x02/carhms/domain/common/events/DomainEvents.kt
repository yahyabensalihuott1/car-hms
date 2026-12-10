package seg3x02.carhms.domain.common.events

import java.time.LocalDateTime
import java.util.UUID

/** Un fait du domaine qui s'est produit (changement d'état d'un agrégat). */
interface DomainEvent {
    val eventId: UUID
    val occurredOn: LocalDateTime
}

/**
 * Port de publication des événements de domaine. Son implémentation réelle
 * (livrable 3) sera fournie par l'infrastructure ; un stub est utilisé dans les tests.
 */
interface DomainEventEmitter {
    fun emit(event: DomainEvent)
}
