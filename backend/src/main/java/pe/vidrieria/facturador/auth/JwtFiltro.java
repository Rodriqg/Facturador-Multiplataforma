package pe.vidrieria.facturador.auth;

import java.io.IOException;
import java.util.List;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

@Component
public class JwtFiltro extends OncePerRequestFilter {
    private final JwtServicio jwt;
    public JwtFiltro(JwtServicio jwt) { this.jwt=jwt; }
    @Override protected void doFilterInternal(HttpServletRequest req, HttpServletResponse res, FilterChain chain) throws ServletException, IOException {
        String auth=req.getHeader("Authorization");
        if(auth!=null && auth.startsWith("Bearer ") && jwt.valido(auth.substring(7))) {
            var autenticacion=new UsernamePasswordAuthenticationToken("usuario",null,List.of(new SimpleGrantedAuthority("ROLE_VENDEDOR")));
            SecurityContextHolder.getContext().setAuthentication(autenticacion);
        }
        chain.doFilter(req,res);
    }
}
