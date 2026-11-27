package bo.gob.lapaz.geopatedu.common.config;

import bo.gob.lapaz.geopatedu.common.security.JwtAuthenticationFilter;
import bo.gob.lapaz.geopatedu.seguridad.repository.UsuarioRepository;
import bo.gob.lapaz.geopatedu.seguridad.service.JwtService;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.Ordered;

/**
 * Registra el filtro transversal {@link JwtAuthenticationFilter} cuando el contexto completo
 * dispone de {@link JwtService} y {@link UsuarioRepository}, preservando la compatibilidad
 * con tests de slice {@code @WebMvcTest}.
 */
@Configuration
@ConditionalOnBean({JwtService.class, UsuarioRepository.class})
@ConditionalOnProperty(name = "geopatedu.security.jwt.filter.enabled", havingValue = "true", matchIfMissing = true)
public class WebSecurityFilterConfig {

    @Bean
    public FilterRegistrationBean<JwtAuthenticationFilter> jwtAuthenticationFilterRegistration(
            JwtService jwtService,
            UsuarioRepository usuarioRepository) {
        FilterRegistrationBean<JwtAuthenticationFilter> registration = new FilterRegistrationBean<>();
        registration.setFilter(new JwtAuthenticationFilter(jwtService, usuarioRepository));
        registration.addUrlPatterns("/api/*");
        registration.setName("jwtAuthenticationFilter");
        registration.setOrder(Ordered.HIGHEST_PRECEDENCE + 10);
        return registration;
    }
}
