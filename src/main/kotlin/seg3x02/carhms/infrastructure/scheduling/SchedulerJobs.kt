package seg3x02.carhms.infrastructure.scheduling

import org.slf4j.LoggerFactory
import org.springframework.scheduling.annotation.Scheduled
import org.springframework.stereotype.Component
import seg3x02.carhms.application.usecases.RunScheduledTasks
import seg3x02.carhms.application.usecases.SynchronizeTrails

/**
 * Planificateur interne (H23). Il déclenche les commandes de la couche application ;
 * les mêmes commandes sont accessibles aux administrateurs pour les tests (/api/admin/scheduler/…).
 */
@Component
class SchedulerJobs(
    private val runScheduledTasks: RunScheduledTasks,
    private val synchronizeTrails: SynchronizeTrails
) {
    private val log = LoggerFactory.getLogger(javaClass)

    /** Fermer une randonnée : dès que la date limite est atteinte (vérifié chaque minute). */
    @Scheduled(cron = "\${carhms.scheduler.close-cron}", zone = "\${carhms.time-zone}")
    fun closeDueHikes() {
        val n = runScheduledTasks.closeDueHikes()
        if (n > 0) log.info("Planificateur : {} randonnée(s) fermée(s)", n)
    }

    /** Envoyer un rappel : la veille de la randonnée, à 8 h. */
    @Scheduled(cron = "\${carhms.scheduler.reminder-cron}", zone = "\${carhms.time-zone}")
    fun sendDueReminders() {
        log.info("Planificateur : rappels envoyés pour {} randonnée(s)", runScheduledTasks.sendDueReminders())
    }

    /** File de réessai des courriels non envoyés (H22). */
    @Scheduled(cron = "\${carhms.scheduler.retry-cron}", zone = "\${carhms.time-zone}")
    fun retryUnsentNotifications() {
        val n = runScheduledTasks.retryUnsentNotifications()
        if (n > 0) log.info("Planificateur : {} courriel(s) en attente envoyé(s)", n)
    }

    /** Synchronisation périodique de la copie locale des sentiers de la CCN (H18). */
    @Scheduled(cron = "\${carhms.scheduler.trail-sync-cron}", zone = "\${carhms.time-zone}")
    fun synchronizeTrails() {
        log.info("Planificateur : {} sentier(s) synchronisé(s)", synchronizeTrails.synchronizeTrails())
    }
}
