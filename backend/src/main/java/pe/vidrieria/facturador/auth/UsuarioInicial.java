package pe.vidrieria.facturador.auth;

import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;

@Configuration
public class UsuarioInicial {
    @Bean ApplicationRunner crearAdministrador(JdbcTemplate jdbc, PasswordEncoder encoder,
            @Value("${facturador.admin-user}") String usuario,
            @Value("${facturador.admin-password}") String password,
            @Value("${facturador.admin-name}") String nombre) {
        return args -> {
            if (password == null || password.isBlank()) return;
            Integer n=jdbc.queryForObject("select count(*) from usuario where usuario=?",Integer.class,usuario);
            if (n==0) jdbc.update("insert into usuario(id,nombre,usuario,password_hash,rol) values(?,?,?,?,?)", UUID.randomUUID(),nombre,usuario,encoder.encode(password),"ADMIN");
        };
    }
}
