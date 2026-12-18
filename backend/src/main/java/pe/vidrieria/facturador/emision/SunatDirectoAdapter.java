package pe.vidrieria.facturador.emision;

import io.github.project.openubl.xsender.Constants;
import io.github.project.openubl.xsender.camel.StandaloneCamel;
import io.github.project.openubl.xsender.camel.utils.CamelData;
import io.github.project.openubl.xsender.camel.utils.CamelUtils;
import io.github.project.openubl.xsender.sunat.BillConsultServiceDestination;
import io.github.project.openubl.xsender.files.xml.XmlContentProvider;
import service.sunat.gob.pe.billconsultservice.StatusResponse;
import io.github.project.openubl.xsender.company.CompanyCredentials;
import io.github.project.openubl.xsender.company.CompanyURLs;
import io.github.project.openubl.xsender.files.BillServiceXMLFileAnalyzer;
import io.github.project.openubl.xsender.models.SunatResponse;
import io.github.project.openubl.xsender.sunat.BillServiceDestination;
import org.apache.camel.CamelContext;
import org.apache.camel.ProducerTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;


@Component
@ConditionalOnProperty(name = "facturador.emision-adapter", havingValue = "sunat")
public class SunatDirectoAdapter implements EmisionPort {
    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(SunatDirectoAdapter.class);
    private final String endpoint;
    private final String consultaEndpoint;
    private final CompanyCredentials credentials;
    private final CompanyURLs urls;
    public SunatDirectoAdapter(@Value("${facturador.sunat-endpoint}") String endpoint,
                               @Value("${facturador.sunat-ruc}") String ruc,
                               @Value("${facturador.sunat-sol-usuario}") String usuario,
                               @Value("${facturador.sunat-sol-clave}") String clave,
                               @Value("${facturador.sunat-consulta-endpoint:}") String consultaEndpoint) {
        if (ruc == null || ruc.isBlank()) throw new IllegalStateException("SUNAT_RUC es obligatorio para el adaptador directo");
        this.endpoint = endpoint;
        this.consultaEndpoint = consultaEndpoint == null ? "" : consultaEndpoint.trim();
        this.credentials = CompanyCredentials.builder().username(ruc + usuario).password(clave).build();
        this.urls = CompanyURLs.builder().invoice(endpoint).build();
    }
    @Override public Respuesta enviarFactura(Documento d) {
        SunatResponse response = ejecutar(d.nombreArchivo(), d.xmlFirmado(), null, false);
        return respuesta(response, null);
    }
    @Override public Respuesta enviarResumen(Resumen r) {
        SunatResponse response = ejecutar(r.nombreArchivo(), r.xmlFirmado(), null, true);
        return respuesta(response, response.getSunat() == null ? null : response.getSunat().getTicket());
    }
    @Override public Respuesta consultarResumen(String ticket) {
        try {
            var dest = BillServiceDestination.builder().url(endpoint).soapOperation(BillServiceDestination.SoapOperation.GET_STATUS).build();
            var data = CamelUtils.getBillServiceCamelData(ticket, dest, credentials);
            SunatResponse response = producir(data);
            return respuesta(response, ticket);
        } catch (Exception e) { throw new EmisionTimeoutException("No se pudo consultar el ticket SUNAT", e); }
    }
    /// `getStatusCdr` NO vive en el mismo servicio que `sendBill`: está en otro
    /// contexto (`ol-it-wsconscpegem`), y en el **beta no existe**. Antes la URL
    /// se derivaba con `endpoint.replace("billService","billConsultService")`,
    /// que contra el beta apunta a `ol-ti-itcpfegem-beta/billConsultService`:
    /// SUNAT responde 200 con cuerpo vacío al `?wsdl` y `SoapFault: Internal
    /// Error` a cada llamada. Por eso hay que configurarla aparte, y si no está
    /// configurada se devuelve `null` —"no pude consultar"— en vez de golpear un
    /// servicio que no existe.
    @Override public Respuesta consultarCdrDocumento(Documento documento) {
        if (consultaEndpoint.isBlank()) {
            log.warn("facturador.sunat-consulta-endpoint (SUNAT_CONSULTA_ENDPOINT) sin configurar: no se consulta el CDR de {}",
                    documento.nombreArchivo());
            return null;
        }
        try {
            var xml = XmlContentProvider.getSunatDocument(new java.io.ByteArrayInputStream(documento.xmlFirmado()));
            String[] serieNumero = xml.getDocumentID().split("-");
            if (serieNumero.length != 2) throw new IllegalArgumentException("El XML no tiene serie y correlativo válidos");
            String tipo = serieNumero[0].startsWith("F") ? "01" : "03";
            var destino = BillConsultServiceDestination.builder().url(consultaEndpoint)
                    .operation(BillConsultServiceDestination.Operation.GET_STATUS_CDR).build();
            var datos = CamelUtils.getBillConsultService(xml.getRuc(), tipo, serieNumero[0],
                    Integer.parseInt(serieNumero[1]), destino, credentials);
            CamelContext context = StandaloneCamel.getInstance().getMainCamel().getCamelContext();
            ProducerTemplate producer = context.createProducerTemplate();
            StatusResponse respuesta = producer.requestBodyAndHeaders(Constants.XSENDER_BILL_CONSULT_SERVICE_URI,
                    datos.getBody(), datos.getHeaders(), StatusResponse.class);
            if (respuesta == null || respuesta.getStatusCode() == null || respuesta.getStatusCode().isBlank()
                    || respuesta.getContent() == null) return null;
            int codigo = Integer.parseInt(respuesta.getStatusCode());
            boolean aceptado = codigo == 0 || codigo >= 4000;
            return new Respuesta(respuesta.getStatusCode(), respuesta.getStatusMessage(), null, respuesta.getContent(), aceptado);
        } catch (Exception e) { throw new EmisionTimeoutException("No se pudo consultar getStatusCdr antes del reintento", e); }
    }
    private SunatResponse ejecutar(String nombre, byte[] xml, String ticket, boolean resumen) {
        try {
            var analyzer = new BillServiceXMLFileAnalyzer(xml, urls);
            var destination = analyzer.getSendFileDestination();
            if (resumen && destination.getSoapOperation() != BillServiceDestination.SoapOperation.SEND_SUMMARY)
                throw new IllegalArgumentException("El XML no corresponde a un resumen diario");
            if (!resumen && destination.getSoapOperation() != BillServiceDestination.SoapOperation.SEND_BILL)
                throw new IllegalArgumentException("El XML no corresponde a una factura o boleta individual");
            return producir(CamelUtils.getBillServiceCamelData(analyzer.getZipFile(), destination, credentials));
        } catch (Exception e) { throw new EmisionTimeoutException("Falló el envío SOAP a SUNAT" + (nombre == null ? "" : " (" + nombre + ")"), e); }
    }
    private SunatResponse producir(CamelData data) throws Exception {
        CamelContext context = StandaloneCamel.getInstance().getMainCamel().getCamelContext();
        ProducerTemplate producer = context.createProducerTemplate();
        return producer.requestBodyAndHeaders(Constants.XSENDER_BILL_SERVICE_URI, data.getBody(), data.getHeaders(), SunatResponse.class);
    }
    private Respuesta respuesta(SunatResponse r, String ticket) {
        var meta = r.getMetadata();
        var status = r.getStatus();
        boolean accepted = status == io.github.project.openubl.xsender.models.Status.ACEPTADO;
        byte[] cdr = r.getSunat() == null ? null : r.getSunat().getCdr();
        String fallback = status == null ? "EN_PROCESO" : status.name();
        return new Respuesta(meta == null || meta.getResponseCode() == null ? fallback : meta.getResponseCode().toString(),
                meta == null || meta.getDescription() == null ? fallback : meta.getDescription(), ticket, cdr, accepted);
    }
}
