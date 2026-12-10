# Identité et accès

**Classification :** Générique

Responsabilités :
- authentification par courriel et mot de passe (haché) ;
- sessions, rôles (HIKER, ORGANIZER, ADMINISTRATOR) et autorisation ;
- tout accès autre que la consultation des randonnées exige une authentification.

Concepts : `UserAccount` (agrégat), `PasswordHash`, `Role` ; façade `IdentityFacade`. Hachage via `application.services.PasswordHasher` (Spring Security au livrable 3).
