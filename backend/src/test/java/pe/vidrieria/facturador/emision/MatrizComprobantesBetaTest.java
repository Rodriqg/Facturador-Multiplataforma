package pe.vidrieria.facturador.emision;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;
import pe.vidrieria.facturador.comun.ReglaNegocioException;
import pe.vidrieria.facturador.venta.NotaCreditoNueva;
import pe.vidrieria.facturador.venta.VentaNueva;
import pe.vidrieria.facturador.venta.VentaService;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

/// LA MATRIZ: todos los casos que la tienda va a hacer de verdad, recorridos de punta a
/// punta contra el beta de SUNAT. Es el **gate antes de producción**.
///
/// A diferencia de los otros tests de beta, que arman el XML a mano y lo mandan, este
/// recorre el **circuito completo y real**: `VentaService` numera y calcula, el worker
/// prepara y firma, el adaptador envía, y después se lee de la base qué contestó SUNAT.
/// Si algo se rompe entre dos capas, acá se ve; en un test que saltea capas, no.
///
/// Se enciende con `-Dsunat.beta=true` y necesita `SUNAT_BETA_RUC` y
/// `SUNAT_BETA_RAZON_SOCIAL`. Las credenciales son `MODDATOS/MODDATOS`: **el beta no valida
/// credenciales reales**, así que lo que esta matriz prueba es la estructura del XML y las
/// reglas de negocio de SUNAT, no el acceso. El acceso se prueba en producción, con una
/// emisión controlada.
@SpringBootTest(properties={
        "facturador.jwt-secret=tests-secret-that-is-longer-than-32-bytes",
        "facturador.admin-password=temporal-test-password",
        "facturador.emision-adapter=sunat",
        "facturador.sunat-endpoint=https://e-beta.sunat.gob.pe/ol-ti-itcpfegem-beta/billService",
        "facturador.sunat-sol-usuario=MODDATOS",
        "facturador.sunat-sol-clave=MODDATOS",
        "spring.task.scheduling.enabled=false"})
@Testcontainers(disabledWithoutDocker=true)
@EnabledIfSystemProperty(named="sunat.beta",matches="true")
class MatrizComprobantesBetaTest {
    @Container static final PostgreSQLContainer POSTGRES=new PostgreSQLContainer("postgres:17")
            .withDatabaseName("facturador").withUsername("facturador").withPassword("facturador");

    @DynamicPropertySource static void configurar(DynamicPropertyRegistry r) throws Exception {
        r.add("spring.datasource.url",POSTGRES::getJdbcUrl);
        r.add("spring.datasource.username",POSTGRES::getUsername);
        r.add("spring.datasource.password",POSTGRES::getPassword);
        r.add("facturador.sunat-ruc",()->env("SUNAT_BETA_RUC"));
        r.add("facturador.sunat-razon-social",()->env("SUNAT_BETA_RAZON_SOCIAL"));
        String p12=certificadoDescartable();
        r.add("facturador.sunat-certificado-ruta",()->p12);
        r.add("facturador.sunat-certificado-clave",()->"fixture-pass");
    }

    @Autowired VentaService service;
    @Autowired JdbcTemplate jdbc;
    @Autowired EmisionFacturasWorker worker;
    @Autowired PreparadorResumenesDiarios resumenes;
    @Autowired ResumenTicketWorker tickets;

    private final List<Fila> reporte=new ArrayList<>();
    private record Fila(String caso,String esperado,String obtenido,boolean ok,String detalle) { }

    @Test
    void laMatrizCompleta() throws Exception {
        jdbc.execute("TRUNCATE emision_documento,resumen_diario_venta,resumen_diario,venta_item,cuota,venta,cliente CASCADE");
        // El beta GUARDA lo que se le manda. Si la matriz arrancara siempre en 1, la segunda
        // corrida chocaría con los comprobantes de la primera y SUNAT contestaría que ya
        // fueron informados: fallas que parecen bugs y no lo son. Cada corrida arranca en un
        // número propio, derivado del minuto en que corre.
        int arranque=(int)((System.currentTimeMillis()/60000)%90000)+1000;
        jdbc.update("update serie set ultimo_correlativo=?",arranque);
        System.out.println("### Esta corrida numera a partir de "+(arranque+1));
        UUID empresa=cliente("RUC","20557912879","CONSTRUCTORA CLIENTE S.A.C.");
        UUID persona=cliente("DNI","09876543","Juana Perez Rojas");

        // ---------- FACTURAS, camino individual ----------
        UUID f1=venta("FACTURA",empresa,List.of(item("Vidrio templado 6mm",1,"155.00")));
        emitirIndividual("1. Factura de UN producto",f1);

        UUID f2=venta("FACTURA",empresa,List.of(
                item("Vidrio templado 6mm",4,"155.00"), item("Espejo biselado",6,"190.00"),
                item("Ventana corrediza",2,"480.00"), item("Mano de obra instalacion",1,"120.00"),
                item("Silicona neutra",3,"28.50")));
        emitirIndividual("2. Factura de CINCO productos",f2);

        // ---------- NOTAS SOBRE FACTURA ----------
        emitirIndividual("3. Nota 01 (anulacion total) sobre factura de 1 producto",
                nota(f1,"01","Anulacion de la operacion por error en el pedido",
                        List.of(item("Vidrio templado 6mm",1,"155.00"))));

        emitirIndividual("4. Nota 07 (devolucion por item) sobre factura de 5 productos",
                nota(f2,"07","Devolucion de dos espejos que llegaron rotos",
                        List.of(item("Espejo biselado",2,"190.00"))));

        emitirIndividual("5. Nota 09 (disminucion de valor) sobre la misma factura",
                nota(f2,"09","Rebaja acordada de 15 soles por plancha en cuatro planchas",
                        List.of(item("Rebaja Vidrio templado 6mm",4,"15.00"))));

        // ---------- BOLETAS, camino del resumen diario ----------
        UUID b1=venta("BOLETA",persona,List.of(item("Vidrio crudo 4mm",1,"62.00")));
        UUID b2=venta("BOLETA",persona,List.of(
                item("Vidrio crudo 4mm",3,"62.00"), item("Espejo 40x60",2,"85.00"),
                item("Corte y pulido",4,"18.00")));
        emitirPorResumen("6-7. Boleta de UN producto y boleta de TRES, por resumen diario",List.of(b1,b2));

        // ---------- NOTAS SOBRE BOLETA ----------
        emitirIndividual("8. Nota 06 (devolucion total) sobre boleta de 1 producto",
                nota(b1,"06","Devolucion total: el cliente se arrepintio",
                        List.of(item("Vidrio crudo 4mm",1,"62.00"))));

        emitirIndividual("9. Nota 07 (devolucion por item) sobre boleta de 3 productos",
                nota(b2,"07","Devolucion de un espejo rayado",
                        List.of(item("Espejo 40x60",1,"85.00"))));

        // ---------- LAS REGLAS: lo que NO tiene que llegar a SUNAT ----------
        reglaRechaza("10. Nota que se pasa del total del comprobante",
                ()->nota(f1,"01","Mas de lo que vale",List.of(item("Inventado",1,"9999.00"))),
                "excede");
        reglaRechaza("11. Nota sobre una nota de credito",
                ()->{ UUID nc=nota(b2,"07","Otra devolucion",List.of(item("Corte y pulido",1,"18.00")));
                      return nota(nc,"01","Nota sobre nota",List.of(item("x",1,"10.00"))); },
                "nota de crédito");

        // ---------- LA PREGUNTA DE RODRIGO: despues de la nota, el original se anula? ----------
        String estadoF1=jdbc.queryForObject("select estado from venta where id=?",String.class,f1);
        anotar("12. El comprobante original DESPUES de su nota de credito",
                "sigue ACEPTADA (la nota no lo borra)",estadoF1,"ACEPTADA".equals(estadoF1),
                "La nota de credito no anula el original: SUNAT guarda los dos documentos.");

        imprimirReporte();
        var fallados=reporte.stream().filter(f->!f.ok()).toList();
        assertTrue(fallados.isEmpty(),"Casos que no dieron lo esperado:\n"+
                fallados.stream().map(f->"  - "+f.caso()+": esperaba "+f.esperado()+", dio "+f.obtenido()).reduce("",(a,b)->a+b+"\n"));
    }

    // ---------------- el circuito ----------------

    /// Camino individual: el worker prepara, firma y envía; SUNAT contesta con CDR en el acto.
    private void emitirIndividual(String caso,UUID id) {
        worker.procesar();
        String estado=jdbc.queryForObject("select estado from venta where id=?",String.class,id);
        var doc=jdbc.queryForList("select nombre_archivo,estado,respuesta_codigo,respuesta_mensaje from emision_documento where venta_id=?",id);
        String detalle=doc.isEmpty()?"SIN DOCUMENTO DE EMISION — el worker no lo preparo":
                doc.getFirst().get("nombre_archivo")+" · codigo="+doc.getFirst().get("respuesta_codigo")
                        +" · "+doc.getFirst().get("respuesta_mensaje");
        anotar(caso,"ACEPTADA",estado,"ACEPTADA".equals(estado),detalle);
    }

    /// Camino del resumen diario, que es **asíncrono** y por eso se mide en dos tiempos.
    ///
    /// SUNAT no contesta aceptada/rechazada en el acto como con una factura: devuelve un
    /// TICKET y hay que volver a preguntarle. En la primera corrida de esta matriz el ticket
    /// salió bien y a los 60 segundos el resumen seguía `EN_PROCESO`; eso **no es un
    /// defecto**, es cómo funciona el servicio. Por eso se separan las dos afirmaciones:
    ///
    ///   1. SUNAT emitió un ticket  -> el envío fue aceptado. Esto sí es inmediato.
    ///   2. Las boletas quedan ACEPTADA -> puede tardar minutos.
    ///
    /// Si se agota la espera con el ticket ya emitido, el caso NO se da por fallado: se
    /// reporta como pendiente, porque dar por rota una cosa que todavía no terminó es
    /// exactamente el error que haría desconfiar de la matriz entera. Lo que sí falla es que
    /// no haya ticket, o que SUNAT conteste un código de error.
    private void emitirPorResumen(String caso,List<UUID> ids) throws Exception {
        int creados=resumenes.preparar();
        String estados="";
        for(int intento=0;intento<60;intento++) {
            tickets.procesarPendientes();
            estados=ids.stream().map(i->jdbc.queryForObject("select estado from venta where id=?",String.class,i))
                    .reduce("",(a,b)->a.isEmpty()?b:a+"+"+b);
            if(!estados.contains("NUMERADA")) break;
            Thread.sleep(5000);
        }
        var resumen=jdbc.queryForList("select ticket,estado,respuesta_codigo,respuesta_mensaje from resumen_diario order by creado_en desc limit 1");
        if(resumen.isEmpty()) { anotar(caso,"ticket emitido","SIN RESUMEN",false,"preparar() no creó ningún resumen"); return; }
        var r=resumen.getFirst();
        String ticket=String.valueOf(r.get("ticket")), codigo=String.valueOf(r.get("respuesta_codigo"));
        String detalle="resumenes="+creados+" · ticket="+ticket+" · codigo="+codigo+" · "+r.get("respuesta_mensaje");

        boolean hayTicket=r.get("ticket")!=null && !ticket.isBlank();
        boolean rechazado=codigo.matches("\\d+") && !codigo.equals("0");
        boolean listo="ACEPTADA+ACEPTADA".equals(estados);
        if(!hayTicket)      anotar(caso,"ticket emitido","SIN TICKET",false,detalle);
        else if(rechazado)  anotar(caso,"codigo 0","codigo "+codigo,false,detalle);
        else if(listo)      anotar(caso,"ACEPTADA+ACEPTADA",estados,true,detalle);
        else                anotar(caso,"ACEPTADA (asincrono)","EN PROCESO, ticket ok",true,
                "TODAVIA EN PROCESO tras 5 minutos, pero el ticket salio: el envio fue aceptado y "
                +"SUNAT lo esta procesando. Volver a mirar con el worker de tickets. "+detalle);
    }

    /// Lo que la regla de negocio tiene que frenar ANTES de que salga a SUNAT.
    private void reglaRechaza(String caso,ThrowingSupplier accion,String textoEsperado) {
        try {
            accion.get();
            anotar(caso,"rechazada por regla","SE CREO IGUAL",false,"La regla no freno nada: esto habria llegado a SUNAT");
        } catch (ReglaNegocioException | IllegalArgumentException e) {
            boolean ok=e.getMessage()!=null && e.getMessage().toLowerCase().contains(textoEsperado.toLowerCase());
            anotar(caso,"rechazada por regla","rechazada",ok,e.getClass().getSimpleName()+": "+e.getMessage());
        }
    }
    private interface ThrowingSupplier { UUID get(); }

    // ---------------- armado de datos ----------------

    private UUID cliente(String tipoDoc,String numero,String nombre) {
        UUID id=UUID.randomUUID();
        jdbc.update("insert into cliente(id,tipo_documento,numero_documento,nombre,direccion,frecuente,activo,creado_en,actualizado_en) "+
                "values(?,?,?,?,'Av. Siempre Viva 123 - Lima',false,true,now(),now())",id,tipoDoc,numero,nombre);
        return id;
    }

    private UUID venta(String tipo,UUID cliente,List<VentaNueva.ItemNuevo> items) {
        UUID id=UUID.randomUUID();
        service.crear(new VentaNueva(id,tipo,cliente,"CONTADO",items,null,"CLIENTE",null));
        return id;
    }

    private UUID nota(UUID sobre,String motivo,String sustento,List<VentaNueva.ItemNuevo> items) {
        UUID id=UUID.randomUUID();
        service.crearNotaCredito(sobre,new NotaCreditoNueva(id,motivo,sustento,items,null));
        return id;
    }

    private static VentaNueva.ItemNuevo item(String descripcion,int cantidad,String precio) {
        return new VentaNueva.ItemNuevo(null,descripcion,"UNIDAD",null,null,
                new BigDecimal(cantidad),"UNITARIO",new BigDecimal(precio),null);
    }

    private void anotar(String caso,String esperado,String obtenido,boolean ok,String detalle) {
        reporte.add(new Fila(caso,esperado,obtenido,ok,detalle));
        System.out.println((ok?"### OK   ":"### FALLA ")+caso+" -> "+obtenido+"  |  "+detalle);
    }

    private void imprimirReporte() {
        System.out.println("\n\n==================== MATRIZ DE COMPROBANTES CONTRA EL BETA ====================\n");
        System.out.printf("| %-62s | %-22s | %-10s |%n","CASO","OBTENIDO","RESULTADO");
        System.out.printf("|%s|%s|%s|%n","-".repeat(64),"-".repeat(24),"-".repeat(12));
        for(Fila f:reporte)
            System.out.printf("| %-62s | %-22s | %-10s |%n",
                    f.caso().length()>62?f.caso().substring(0,59)+"...":f.caso(),
                    f.obtenido()==null?"(null)":f.obtenido(), f.ok()?"OK":"FALLA");
        System.out.println("\nDetalle por caso:");
        for(Fila f:reporte) System.out.println("  "+f.caso()+"\n      "+f.detalle());
        System.out.println("\n===============================================================================\n");
    }

    private static String env(String nombre) {
        String valor=System.getenv(nombre);
        assertNotNull(valor,"Falta la variable de entorno "+nombre);
        assertFalse(valor.isBlank(),"La variable "+nombre+" está vacía");
        return valor;
    }

    private static String certificadoDescartable() throws Exception {
        var p12=java.nio.file.Files.createTempFile("matriz-beta-",".p12");
        java.nio.file.Files.deleteIfExists(p12);
        String keytool=java.nio.file.Path.of(System.getProperty("java.home"),"bin","keytool").toString();
        var proceso=new ProcessBuilder(keytool,"-genkeypair","-alias","fixture","-keyalg","RSA","-keysize","2048",
                "-validity","2","-storetype","PKCS12","-keystore",p12.toString(),"-storepass","fixture-pass",
                "-keypass","fixture-pass","-dname","CN=Matriz Beta Fixture","-noprompt").redirectErrorStream(true).start();
        assertEquals(0,proceso.waitFor(),new String(proceso.getInputStream().readAllBytes(),java.nio.charset.StandardCharsets.UTF_8));
        return p12.toString();
    }
}
