package pe.vidrieria.facturador.emision;

import io.github.project.openubl.xbuilder.signature.XMLSigner;
import io.github.project.openubl.xbuilder.signature.XmlSignatureHelper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.w3c.dom.Document;

import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.KeyStore;
import java.security.PrivateKey;
import java.security.cert.X509Certificate;

@Component
public class FirmadorXmlSunat {
    private final String ruta;
    private final String clave;
    public FirmadorXmlSunat(@Value("${facturador.sunat-certificado-ruta:}") String ruta,
                            @Value("${facturador.sunat-certificado-clave:}") String clave) {
        this.ruta = ruta; this.clave = clave;
    }

    public byte[] firmar(byte[] xml) {
        if (ruta.isBlank() || clave.isBlank()) throw new IllegalStateException("Configure SUNAT_CERTIFICADO_RUTA y SUNAT_CERTIFICADO_CLAVE");
        try (InputStream input = Files.newInputStream(Path.of(ruta))) {
            KeyStore store = KeyStore.getInstance("PKCS12"); store.load(input, clave.toCharArray());
            String alias = store.aliases().nextElement();
            PrivateKey key = (PrivateKey) store.getKey(alias, clave.toCharArray());
            X509Certificate cert = (X509Certificate) store.getCertificate(alias);
            Document parsed = XmlSignatureHelper.convertStringToXMLDocument(new String(xml, java.nio.charset.StandardCharsets.UTF_8));
            Document signed = XMLSigner.signXML(parsed, "PROJECT-OPENUBL-SIGN", cert, key);
            return XmlSignatureHelper.getBytesFromDocument(signed);
        } catch (Exception e) { throw new IllegalStateException("No se pudo firmar el XML SUNAT", e); }
    }
}
