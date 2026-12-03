package ucsal.ms_curso.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
public class SecurityConfig {

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                .csrf(csrf -> csrf.disable())
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        // Regras do monolito:
                        // leitura de cursos e disciplinas -> qualquer usuario logado
                        .requestMatchers(HttpMethod.GET, "/api/cursos/**", "/api/disciplinas/**").authenticated()
                        // alterar cursos -> so ADMINISTRADOR
                        .requestMatchers("/api/cursos/**").hasRole("ADMINISTRADOR")
                        // alterar disciplinas -> ADMINISTRADOR ou COLABORADOR
                        .requestMatchers("/api/disciplinas/**").hasAnyRole("ADMINISTRADOR", "COLABORADOR")
                        .requestMatchers("/error").permitAll()
                        .anyRequest().authenticated())
                .oauth2ResourceServer(oauth -> oauth.jwt(Customizer.withDefaults()));
        return http.build();
    }
}
