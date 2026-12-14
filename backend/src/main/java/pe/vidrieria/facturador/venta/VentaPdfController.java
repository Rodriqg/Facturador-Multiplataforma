package pe.vidrieria.facturador.venta;

import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.nio.charset.StandardCharsets;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/ventas")
public class VentaPdfController {
    private final VentaPdfService pdf;
    public VentaPdfController(VentaPdfService pdf) { this.pdf=pdf; }

    @GetMapping(value="/{id}/pdf",produces=MediaType.APPLICATION_PDF_VALUE)
    public ResponseEntity<byte[]> obtener(@PathVariable UUID id,@RequestParam(defaultValue="A4") String formato) {
        byte[] contenido=pdf.generar(id,formato);
        return ResponseEntity.ok().contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION,ContentDisposition.inline()
                        .filename("comprobante-"+id+".pdf",StandardCharsets.UTF_8).build().toString())
                .body(contenido);
    }
}
