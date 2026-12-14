package seg3x02.carhms.infrastructure.security

import jakarta.servlet.FilterChain
import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.http.HttpMethod
import org.springframework.http.HttpStatus
import org.springframework.security.authentication.AuthenticationManager
import org.springframework.security.authentication.ProviderManager
import org.springframework.security.authentication.dao.DaoAuthenticationProvider
import org.springframework.security.config.annotation.web.builders.HttpSecurity
import org.springframework.security.core.GrantedAuthority
import org.springframework.security.core.authority.SimpleGrantedAuthority
import org.springframework.security.core.userdetails.UserDetails
import org.springframework.security.core.userdetails.UserDetailsService
import org.springframework.security.core.userdetails.UsernameNotFoundException
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder
import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.security.web.SecurityFilterChain
import org.springframework.security.web.authentication.HttpStatusEntryPoint
import org.springframework.security.web.authentication.logout.HttpStatusReturningLogoutSuccessHandler
import org.springframework.security.web.authentication.www.BasicAuthenticationFilter
import org.springframework.security.web.context.HttpSessionSecurityContextRepository
import org.springframework.security.web.context.SecurityContextRepository
import org.springframework.security.web.csrf.CookieCsrfTokenRepository
import org.springframework.security.web.csrf.CsrfToken
import org.springframework.security.web.csrf.CsrfTokenRequestAttributeHandler
import org.springframework.security.web.csrf.XorCsrfTokenRequestAttributeHandler
import org.springframework.stereotype.Component
import org.springframework.util.StringUtils
import org.springframework.web.filter.OncePerRequestFilter
import seg3x02.carhms.application.usecases.AuthenticateUser
import java.util.UUID
import java.util.function.Supplier

/** Utilisateur authentifié : l'identifiant vient toujours de la session, jamais du client. */
class CarHmsUser(
    val userId: UUID,
    private val email: String,
    private val passwordHash: String,
    roles: Set<String>
) : UserDetails {
    private val authorities = roles.map { SimpleGrantedAuthority("ROLE_$it") }
    override fun getAuthorities(): Collection<GrantedAuthority> = authorities
    override fun getPassword() = passwordHash
    override fun getUsername() = email
}

/** Charge les comptes par la commande d'application AuthenticateUser (jamais par un dépôt). */
@Component
class CarHmsUserDetailsService(private val authenticateUser: AuthenticateUser) : UserDetailsService {
    override fun loadUserByUsername(username: String): UserDetails {
        val c = authenticateUser.findCredentials(username.trim())
            ?: throw UsernameNotFoundException("Identifiants invalides")
        return CarHmsUser(c.userId, c.email, c.passwordHash, c.roles)
    }
}

@Configuration
class SecurityConfig {

    @Bean
    fun passwordEncoder(): PasswordEncoder = BCryptPasswordEncoder()

    @Bean
    fun securityContextRepository(): SecurityContextRepository = HttpSessionSecurityContextRepository()

    @Bean
    fun authenticationManager(users: UserDetailsService, encoder: PasswordEncoder): AuthenticationManager {
        val provider = DaoAuthenticationProvider(encoder).apply { setUserDetailsService(users) }
        return ProviderManager(provider)
    }

    @Bean
    fun securityFilterChain(http: HttpSecurity, contextRepository: SecurityContextRepository): SecurityFilterChain {
        http
            .csrf {
                it.csrfTokenRepository(CookieCsrfTokenRepository.withHttpOnlyFalse())
                    .csrfTokenRequestHandler(SpaCsrfTokenRequestHandler())
            }
            .addFilterAfter(CsrfCookieFilter(), BasicAuthenticationFilter::class.java)
            .securityContext { it.securityContextRepository(contextRepository) }
            .authorizeHttpRequests {
                it
                    // Seule la consultation des randonnées ouvertes est permise sans connexion.
                    .requestMatchers(HttpMethod.GET, "/api/hikes", "/api/hikes/search", "/api/hikes/{id}").permitAll()
                    // Se connecter, connaître sa session, s'enregistrer avec un code d'invitation.
                    .requestMatchers(HttpMethod.POST, "/api/auth/login", "/api/hikers/register").permitAll()
                    .requestMatchers(HttpMethod.GET, "/api/auth/session").permitAll()
                    .requestMatchers("/actuator/health").permitAll()
                    // Fonctions par rôle (vérifiées aussi dans les commandes d'application).
                    .requestMatchers("/api/admin/**").hasRole("ADMINISTRATOR")
                    .requestMatchers(HttpMethod.POST, "/api/hikes").hasRole("ORGANIZER")
                    .requestMatchers("/api/organizer/**").hasRole("ORGANIZER")
                    .requestMatchers(HttpMethod.POST, "/api/hikes/{id}/cancel").hasAnyRole("ORGANIZER", "ADMINISTRATOR")
                    .requestMatchers(HttpMethod.GET, "/api/hikes/{id}/participants").hasAnyRole("ORGANIZER", "ADMINISTRATOR")
                    .requestMatchers("/api/me/**", "/api/registrations/**", "/api/hikes/{id}/registrations").hasRole("HIKER")
                    .requestMatchers("/api/**").authenticated()
                    .anyRequest().permitAll()
            }
            .exceptionHandling { it.authenticationEntryPoint(HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED)) }
            .formLogin { it.disable() }
            .httpBasic { it.disable() }
            .logout {
                it.logoutUrl("/api/auth/logout")
                    .invalidateHttpSession(true)
                    .deleteCookies("JSESSIONID")
                    .logoutSuccessHandler(HttpStatusReturningLogoutSuccessHandler(HttpStatus.NO_CONTENT))
            }
        return http.build()
    }
}

/**
 * Protection CSRF pour une application monopage (documentation Spring Security) :
 * le jeton est lu dans l'en-tête X-XSRF-TOKEN envoyé par Angular à partir du témoin XSRF-TOKEN.
 */
class SpaCsrfTokenRequestHandler : CsrfTokenRequestAttributeHandler() {
    private val delegate = XorCsrfTokenRequestAttributeHandler()

    override fun handle(request: HttpServletRequest, response: HttpServletResponse, csrfToken: Supplier<CsrfToken>) {
        delegate.handle(request, response, csrfToken)
    }

    override fun resolveCsrfTokenValue(request: HttpServletRequest, csrfToken: CsrfToken): String? =
        if (StringUtils.hasText(request.getHeader(csrfToken.headerName))) {
            super.resolveCsrfTokenValue(request, csrfToken)
        } else {
            delegate.resolveCsrfTokenValue(request, csrfToken)
        }
}

/** Force la création du témoin XSRF-TOKEN à chaque réponse. */
class CsrfCookieFilter : OncePerRequestFilter() {
    override fun doFilterInternal(request: HttpServletRequest, response: HttpServletResponse, chain: FilterChain) {
        (request.getAttribute("_csrf") as CsrfToken?)?.token
        chain.doFilter(request, response)
    }
}
