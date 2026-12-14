package seg3x02.carhms.application.usecases

import seg3x02.carhms.application.dtos.responses.AccountCredentialsDto
import seg3x02.carhms.application.dtos.responses.HikerProfileDto
import seg3x02.carhms.application.dtos.responses.InvitationCodeDto
import seg3x02.carhms.application.dtos.responses.ParticipantDto
import seg3x02.carhms.application.dtos.responses.RegistrationDto
import seg3x02.carhms.application.dtos.responses.SessionDto
import seg3x02.carhms.application.dtos.responses.TrailDto
import seg3x02.carhms.application.dtos.responses.TrailUsageReportDto
import java.time.LocalDate
import java.util.UUID

/** Se connecter / Se déconnecter : données dont l'adaptateur de sécurité a besoin. */
interface AuthenticateUser {
    fun findCredentials(email: String): AccountCredentialsDto?
    fun getSession(userId: UUID): SessionDto?
}

/** Consultation du catalogue local des sentiers (création d'une randonnée, carte). */
interface BrowseTrails {
    fun listTrails(): List<TrailDto>
}

/** Consultations liées aux randonneurs, avec les règles de confidentialité. */
interface ConsultHikers {
    /** Profil complet : le randonneur lui-même ou un administrateur seulement. */
    fun getHikerProfile(requesterId: UUID, hikerId: UUID): HikerProfileDto?

    /** Tous les randonneurs : administrateurs seulement (null sinon). */
    fun listHikers(adminId: UUID): List<HikerProfileDto>?

    /** Inscriptions du randonneur lui-même. */
    fun listRegistrations(hikerId: UUID): List<RegistrationDto>

    /** Participants d'une randonnée : son organisateur ou un administrateur seulement (null sinon). */
    fun listParticipants(requesterId: UUID, hikeId: UUID): List<ParticipantDto>?
}

/** Générer un rapport d'utilisation des sentiers (administrateurs). trailId nul = tous les sentiers. */
interface GenerateTrailUsageReport {
    fun generateTrailUsageReport(adminId: UUID, trailId: UUID?, from: LocalDate, to: LocalDate): List<TrailUsageReportDto>?
}

/** Tâches déclenchées par le planificateur (ou manuellement par un administrateur pour les tests). */
interface RunScheduledTasks {
    /** Fermer une randonnée : toutes celles dont la date limite est atteinte. Retourne le nombre fermé. */
    fun closeDueHikes(): Int

    /** Envoyer un rappel : toutes les randonnées du lendemain. Retourne le nombre de randonnées traitées. */
    fun sendDueReminders(): Int

    /** Réessaie les courriels dont l'envoi a échoué. Retourne le nombre envoyé. */
    fun retryUnsentNotifications(): Int
}

/** Synchronise la copie locale des sentiers avec les données de la CCN. Retourne le nombre de sentiers, -1 si la CCN est indisponible. */
interface SynchronizeTrails {
    fun synchronizeTrails(): Int
}

/** Codes d'invitation, chargés par les administrateurs (H4). */
interface ManageInvitationCodes {
    fun issueInvitationCode(adminId: UUID, code: String?): String?
    fun listInvitationCodes(adminId: UUID): List<InvitationCodeDto>?
}
