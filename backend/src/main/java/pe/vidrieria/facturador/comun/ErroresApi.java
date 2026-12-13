package pe.vidrieria.facturador.comun;
import org.springframework.http.*; import org.springframework.web.bind.annotation.*; import org.springframework.web.bind.MethodArgumentNotValidException; import java.util.*;
@RestControllerAdvice public class ErroresApi {
 @ExceptionHandler(IllegalArgumentException.class) ResponseEntity<Map<String,Object>> bad(IllegalArgumentException e){return res(400,"Datos inv?lidos",e.getMessage(),"DATOS_INVALIDOS");}
 @ExceptionHandler(NoSuchElementException.class) ResponseEntity<Map<String,Object>> missing(NoSuchElementException e){return res(404,"No encontrado",e.getMessage(),"NO_ENCONTRADO");}
 @ExceptionHandler(ConflictoException.class) ResponseEntity<Map<String,Object>> conflict(ConflictoException e){return res(409,"Conflicto",e.getMessage(),"CONFLICTO");}
 @ExceptionHandler(MethodArgumentNotValidException.class) ResponseEntity<Map<String,Object>> validation(MethodArgumentNotValidException e){var es=e.getBindingResult().getFieldErrors().stream().map(x->Map.of("campo",x.getField(),"mensaje",Objects.toString(x.getDefaultMessage(),"Valor inv?lido"))).toList(); var b=new LinkedHashMap<String,Object>();b.put("title","Datos inv?lidos");b.put("status",400);b.put("codigo","DATOS_INVALIDOS");b.put("errores",es);return ResponseEntity.badRequest().contentType(MediaType.valueOf("application/problem+json")).body(b);}
 private ResponseEntity<Map<String,Object>> res(int s,String t,String d,String c){var b=new LinkedHashMap<String,Object>();b.put("title",t);b.put("status",s);b.put("detail",d);b.put("codigo",c);b.put("errores",List.of());return ResponseEntity.status(s).contentType(MediaType.valueOf("application/problem+json")).body(b);}
}
