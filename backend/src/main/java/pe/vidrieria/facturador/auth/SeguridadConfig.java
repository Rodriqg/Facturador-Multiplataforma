package pe.vidrieria.facturador.auth;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

@Configuration
@EnableWebSecurity
public class SeguridadConfig {
    @Bean PasswordEncoder passwordEncoder() { return new BCryptPasswordEncoder(); }
    @Bean SecurityFilterChain securityFilterChain(HttpSecurity http, JwtFiltro filtro) throws Exception {
        return http.csrf(csrf -> csrf.disable())
            .authorizeHttpRequests(auth -> auth.requestMatchers("/api/v1/auth/login").permitAll().anyRequest().authenticated())
            // Sin esto, a quien no se autentica Spring le responde 403, igual que a
            // quien se autentico pero no tiene permiso. Para la app son cosas
            // distintas: con 401 sabe que el token vencio y pide iniciar sesion de
            // nuevo; un 403 lo tomaba como "el servidor rechazo esta venta" y la
            // daba por muerta. 401 queda para "no se quien sos", 403 para "se quien
            // sos y no podes".
            .exceptionHandling(ex -> ex.authenticationEntryPoint(new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED)))
            .addFilterBefore(filtro, UsernamePasswordAuthenticationFilter.class).build();
    }
}
