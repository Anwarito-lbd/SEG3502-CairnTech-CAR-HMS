package seg3102.carhms.infrastructure.security

import jakarta.servlet.http.HttpServletResponse
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.http.HttpMethod
import org.springframework.http.MediaType
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity
import org.springframework.security.config.annotation.web.builders.HttpSecurity
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity
import org.springframework.security.config.http.SessionCreationPolicy
import org.springframework.security.web.SecurityFilterChain
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter
import org.springframework.web.cors.CorsConfiguration
import org.springframework.web.cors.CorsConfigurationSource
import org.springframework.web.cors.UrlBasedCorsConfigurationSource

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
class SecurityConfig(
    private val jwtAuthenticationFilter: JwtAuthenticationFilter
) {

    @Bean
    fun securityFilterChain(http: HttpSecurity): SecurityFilterChain {
        http
            .csrf { it.disable() }
            .cors { it.configurationSource(corsConfigurationSource()) }
            .sessionManagement { it.sessionCreationPolicy(SessionCreationPolicy.STATELESS) }
            .exceptionHandling { ex ->
                ex.authenticationEntryPoint { _, response, _ ->
                    response.status = HttpServletResponse.SC_UNAUTHORIZED
                    response.contentType = MediaType.APPLICATION_JSON_VALUE
                    response.characterEncoding = "UTF-8"
                    response.writer.write("""{"error":"Authentification requise pour accéder à cette ressource."}""")
                }
                ex.accessDeniedHandler { _, response, _ ->
                    response.status = HttpServletResponse.SC_FORBIDDEN
                    response.contentType = MediaType.APPLICATION_JSON_VALUE
                    response.characterEncoding = "UTF-8"
                    response.writer.write("""{"error":"Accès refusé : rôle insuffisant pour cette opération."}""")
                }
            }
            .authorizeHttpRequests { auth ->
                auth
                    // Points d'accès publics (uniquement consultation des randonnées ouvertes, sentiers, connexion, inscription)
                    .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()
                    .requestMatchers(HttpMethod.GET, "/api/health").permitAll()
                    .requestMatchers(HttpMethod.GET, "/api/hikes").permitAll()
                    // /api/hikes/manage doit précéder /api/hikes/{id} afin de ne pas correspondre au motif {id}
                    .requestMatchers(HttpMethod.GET, "/api/hikes/manage").hasAnyRole("HIKE_LEADER", "ADMIN")
                    .requestMatchers(HttpMethod.GET, "/api/hikes/{id}").permitAll()
                    .requestMatchers(HttpMethod.GET, "/api/trails").permitAll()
                    .requestMatchers(HttpMethod.POST, "/api/auth/signin").permitAll()
                    .requestMatchers(HttpMethod.POST, "/api/members/register").permitAll()

                    // Opérations réservées aux organisateurs et administrateurs
                    .requestMatchers(HttpMethod.POST, "/api/hikes").hasAnyRole("HIKE_LEADER", "ADMIN")
                    .requestMatchers(HttpMethod.POST, "/api/hikes/{id}/cancel").hasAnyRole("HIKE_LEADER", "ADMIN")

                    // Opérations strictement réservées aux administrateurs
                    .requestMatchers(HttpMethod.GET, "/api/members").hasRole("ADMIN")
                    .requestMatchers(HttpMethod.PUT, "/api/members/{id}/status").hasRole("ADMIN")
                    .requestMatchers(HttpMethod.POST, "/api/members/{id}/certification").hasRole("ADMIN")
                    .requestMatchers("/api/reports/**").hasRole("ADMIN")
                    .requestMatchers("/api/invitations/**").hasRole("ADMIN")
                    .requestMatchers("/api/admin/**").hasRole("ADMIN")
                    .requestMatchers(HttpMethod.POST, "/api/hikes/{id}/close").hasRole("ADMIN")
                    .requestMatchers(HttpMethod.POST, "/api/hikes/{id}/reminder").hasRole("ADMIN")

                    // Tout le reste requiert un compte authentifié
                    .anyRequest().authenticated()
            }
            .addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter::class.java)

        return http.build()
    }

    @Bean
    fun corsConfigurationSource(): CorsConfigurationSource {
        val config = CorsConfiguration()
        config.allowedOriginPatterns = listOf("http://localhost:*", "http://127.0.0.1:*")
        config.allowedMethods = listOf("GET", "POST", "PUT", "DELETE", "OPTIONS")
        config.allowedHeaders = listOf("Authorization", "Content-Type", "Accept")
        config.allowCredentials = true
        val source = UrlBasedCorsConfigurationSource()
        source.registerCorsConfiguration("/**", config)
        return source
    }
}
