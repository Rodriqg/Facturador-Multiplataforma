package pe.vidrieria.facturador.comun;
import java.util.*;
public record Pagina<T>(List<T> items,long total,int page,int size) { public static <T> Pagina<T> de(List<T> todos,int page,int size){int desde=Math.min(todos.size(),page*size),hasta=Math.min(todos.size(),desde+size);return new Pagina<>(todos.subList(desde,hasta),todos.size(),page,size);} }
