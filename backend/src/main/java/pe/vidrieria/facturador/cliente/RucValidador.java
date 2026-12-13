package pe.vidrieria.facturador.cliente;

public final class RucValidador {
    private static final int[] PESOS = {5, 4, 3, 2, 7, 6, 5, 4, 3, 2};

    private RucValidador() { }

    public static boolean valido(String ruc) {
        if (ruc == null || !ruc.matches("[0-9]{11}")) return false;
        int suma = 0;
        for (int indice = 0; indice < PESOS.length; indice++) {
            suma += (ruc.charAt(indice) - '0') * PESOS[indice];
        }
        int digito = 11 - suma % 11;
        if (digito == 11) digito = 1;
        if (digito == 10) digito = 0;
        return ruc.charAt(10) - '0' == digito;
    }
}
