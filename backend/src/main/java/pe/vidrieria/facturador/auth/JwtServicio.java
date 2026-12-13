package pe.vidrieria.facturador.auth;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Base64;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class JwtServicio {
    private final byte[] secret;
    private final long minutos;
    public JwtServicio(@Value("${facturador.jwt-secret}") String secret,
                       @Value("${facturador.jwt-expiration-minutes}") long minutos) {
        if (secret == null || secret.getBytes(StandardCharsets.UTF_8).length < 32)
            throw new IllegalStateException("JWT_SECRET debe tener al menos 32 bytes");
        this.secret=secret.getBytes(StandardCharsets.UTF_8); this.minutos=minutos;
    }
    public String emitir(String usuario) {
        long exp=Instant.now().plusSeconds(minutos*60).getEpochSecond();
        String header=codificar("{\"alg\":\"HS256\",\"typ\":\"JWT\"}");
        String payload=codificar("{\"sub\":\""+usuario+"\",\"exp\":"+exp+"}");
        String contenido=header+"."+payload;
        return contenido+"."+Base64.getUrlEncoder().withoutPadding().encodeToString(firma(contenido));
    }
    public boolean valido(String token) {
        try {
            String[] p=token.split("\\."); if(p.length!=3) return false;
            byte[] firma=Base64.getUrlDecoder().decode(p[2]);
            if(!java.security.MessageDigest.isEqual(firma,firma(p[0]+"."+p[1]))) return false;
            String json=new String(Base64.getUrlDecoder().decode(p[1]),StandardCharsets.UTF_8);
            var exp=Long.parseLong(json.replaceAll(".*\\\"exp\\\":([0-9]+).*", "$1"));
            return exp>Instant.now().getEpochSecond();
        } catch(Exception e) { return false; }
    }
    private String codificar(String s) { return Base64.getUrlEncoder().withoutPadding().encodeToString(s.getBytes(StandardCharsets.UTF_8)); }
    private byte[] firma(String s) {
        try { Mac mac=Mac.getInstance("HmacSHA256"); mac.init(new SecretKeySpec(secret,"HmacSHA256")); return mac.doFinal(s.getBytes(StandardCharsets.UTF_8)); }
        catch(Exception e) { throw new IllegalStateException(e); }
    }
}
