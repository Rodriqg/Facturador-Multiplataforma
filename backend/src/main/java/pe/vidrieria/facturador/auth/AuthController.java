package pe.vidrieria.facturador.auth;

import java.time.OffsetDateTime;
import java.util.Map;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {
    private final JdbcTemplate jdbc; private final JwtServicio jwt; private final PasswordEncoder encoder;
    public AuthController(JdbcTemplate jdbc, JwtServicio jwt, PasswordEncoder encoder) { this.jdbc=jdbc;this.jwt=jwt;this.encoder=encoder; }
    @PostMapping("/login") public Map<String,Object> login(@RequestBody Login entrada) {
        var users=jdbc.query("select id,nombre,usuario,password_hash,rol from usuario where usuario=? and activo=true",(rs,n)->new Usuario(rs.getObject(1,UUID.class),rs.getString(2),rs.getString(3),rs.getString(4),rs.getString(5)),entrada.usuario());
        if(users.isEmpty() || !encoder.matches(entrada.password(),users.getFirst().hash())) throw new ResponseStatusException(HttpStatus.UNAUTHORIZED,"Usuario o contraseña incorrectos");
        var u=users.getFirst(); return Map.of("token",jwt.emitir(u.usuario()),"expira_en",OffsetDateTime.now().plusHours(8),"usuario",Map.of("id",u.id(),"nombre",u.nombre(),"usuario",u.usuario(),"rol",u.rol()));
    }
    public record Login(String usuario,String password) { }
    private record Usuario(UUID id,String nombre,String usuario,String hash,String rol) { }
}
