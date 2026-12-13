package pe.vidrieria.facturador.cliente;
public final class RucValidador {private RucValidador(){} public static boolean valido(String r){if(r==null||!r.matches("[0-9]{11}"))return false;int[] p={5,4,3,2,7,6,5,4,3,2};int s=0;for(int i=0;i<10;i++)s+=(r.charAt(i)-'0')*p[i];int d=11-s%11;d=d==11?1:d==10?0:d;return r.charAt(10)-'0'==d;}}
