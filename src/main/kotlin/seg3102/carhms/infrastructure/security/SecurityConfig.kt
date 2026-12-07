package seg3102.carhms.infrastructure.security

import org.springframework.beans.factory.annotation.Value
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.http.HttpMethod
import org.springframework.security.config.annotation.web.builders.HttpSecurity
import org.springframework.security.config.http.SessionCreationPolicy
import org.springframework.security.web.SecurityFilterChain
import org.springframework.security.web.context.HttpSessionSecurityContextRepository
import org.springframework.security.web.context.SecurityContextHolderFilter
import org.springframework.security.web.context.SecurityContextRepository
import org.springframework.web.cors.CorsConfiguration
import org.springframework.web.cors.CorsConfigurationSource
import org.springframework.web.cors.UrlBasedCorsConfigurationSource
import seg3102.carhms.application.usecases.SignIn

/**
 * Authentification par session HTTP (cookie HttpOnly) et autorisation par rôle sur chaque route de l'API.
 * Seule la consultation des randonnées ouvertes est permise sans connexion.
 */
@Configuration
class SecurityConfig(
    private val signIn: SignIn,
    @Value("\${carhms.cors.allowed-origins}") private val allowedOrigins: List<String>
) {
    @Bean
    fun securityContextRepository(): SecurityContextRepository = HttpSessionSecurityContextRepository()

    @Bean
    fun corsConfigurationSource(): CorsConfigurationSource {
        val cors = CorsConfiguration()
        cors.allowedOrigins = allowedOrigins
        cors.allowedMethods = listOf("GET", "POST", "PUT", "DELETE", "OPTIONS")
        cors.allowedHeaders = listOf("*")
        cors.allowCredentials = true
        val source = UrlBasedCorsConfigurationSource()
        source.registerCorsConfiguration("/api/**", cors)
        return source
    }

    @Bean
    fun securityFilterChain(
        http: HttpSecurity,
        securityContextRepository: SecurityContextRepository
    ): SecurityFilterChain {
        http
            // API JSON consommée par l'application Angular servie sur la même origine (nginx) ;
            // le cookie de session est SameSite=Lax, ce qui bloque les requêtes POST intersites.
            .csrf { it.disable() }
            .securityContext { it.securityContextRepository(securityContextRepository) }
            .cors { }
            .sessionManagement { it.sessionCreationPolicy(SessionCreationPolicy.IF_REQUIRED) }
            .authorizeHttpRequests { auth ->
                auth
                    .requestMatchers(HttpMethod.POST, "/api/auth/login", "/api/auth/register", "/api/auth/logout").permitAll()
                    .requestMatchers(HttpMethod.GET, "/api/health").permitAll()
                    // UC08 Parcourir les randonnées : seule fonctionnalité accessible sans connexion
                    .requestMatchers(HttpMethod.GET, "/api/hikes", "/api/hikes/*").permitAll()
                    .requestMatchers("/api/admin/**").hasRole("ADMIN")
                    .requestMatchers(HttpMethod.POST, "/api/hikes").hasRole("HIKE_LEADER")
                    .requestMatchers(HttpMethod.POST, "/api/hikes/*/cancel").hasAnyRole("HIKE_LEADER", "ADMIN")
                    .requestMatchers("/api/hikes/*/sign-up").hasRole("HIKER")
                    .requestMatchers(HttpMethod.GET, "/api/trails").hasAnyRole("HIKE_LEADER", "ADMIN")
                    .requestMatchers(HttpMethod.GET, "/api/me/hikes").hasAnyRole("HIKE_LEADER", "ADMIN")
                    .requestMatchers("/api/**").authenticated()
                    .anyRequest().permitAll()
            }
            .exceptionHandling { errors ->
                errors.authenticationEntryPoint { _, response, _ ->
                    response.status = 401
                    response.contentType = "application/json"
                    response.characterEncoding = "UTF-8"
                    response.writer.write("""{"message":"Authentification requise"}""")
                }
                errors.accessDeniedHandler { _, response, _ ->
                    response.status = 403
                    response.contentType = "application/json"
                    response.characterEncoding = "UTF-8"
                    response.writer.write("""{"message":"Accès refusé pour ce rôle"}""")
                }
            }
            .formLogin { it.disable() }
            .httpBasic { it.disable() }
            .logout { it.disable() }
            .addFilterAfter(AccountAuthorityReloadFilter(signIn), SecurityContextHolderFilter::class.java)
        return http.build()
    }
}
