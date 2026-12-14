package seg3x02.carhms.domain.hiker.repositories

import seg3x02.carhms.domain.hiker.entities.Hiker
import seg3x02.carhms.domain.hiker.entities.InvitationCode
import seg3x02.carhms.domain.hiker.valueobjects.Email
import java.util.UUID

interface HikerRepository {
    fun find(id: UUID): Hiker?
    fun findByEmail(email: Email): Hiker?
    fun findByCertificateNumber(certificateNumber: String): Hiker?
    fun findAll(): List<Hiker>
    fun save(hiker: Hiker): Hiker
}

interface InvitationCodeRepository {
    fun find(code: String): InvitationCode?
    fun findAll(): List<InvitationCode>
    fun save(code: InvitationCode): InvitationCode
}
