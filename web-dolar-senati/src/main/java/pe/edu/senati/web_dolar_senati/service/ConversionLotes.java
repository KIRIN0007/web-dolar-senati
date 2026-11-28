
package pe.edu.senati.web_dolar_senati.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import java.util.function.UnaryOperator;
import java.util.regex.Pattern;

public final class ConversionLotes {
    public static final int MAX_MONTOS = 20;
    private static final int MAX_TEXTO = 800;
    private static final BigDecimal MAX_MONTO = new BigDecimal("1000000000.00");
    private static final BigDecimal CERO = new BigDecimal("0.00");
    private static final Pattern MONTO = Pattern.compile("[0-9]{1,10}([.,][0-9]{1,2})?");

    private ConversionLotes() {}

    public record Fila(int numero, BigDecimal soles, BigDecimal dolares) {}

    public record Paso(
            String rango, String operacion, int nivel,
            BigDecimal soles, BigDecimal dolares) {}

    public record Resultado(
            List<Fila> filas, BigDecimal totalSoles, BigDecimal totalDolares,
            List<Paso> traza) {}

    private record Nodo(
            BigDecimal soles, BigDecimal dolares, Nodo izquierda, Nodo derecha) {}

    public static BigDecimal leerMonto(String texto) {
        String limpio = texto.strip();
        if (!MONTO.matcher(limpio).matches()) {
            throw new IllegalArgumentException(
                    "Use un monto mayor o igual que cero, con hasta dos decimales.");
        }
        BigDecimal monto = new BigDecimal(limpio.replace(',', '.')).setScale(2);
        if (monto.compareTo(MAX_MONTO) > 0) {
            throw new IllegalArgumentException("El monto máximo por operación es S/ 1 000 000 000,00.");
        }
        return monto;
    }

    public static List<BigDecimal> leerLote(String texto) {
        if (texto.length() > MAX_TEXTO) {
            throw new IllegalArgumentException("La lista es demasiado larga. Ingrese hasta 20 montos.");
        }
        List<BigDecimal> montos = new ArrayList<>();
        String[] lineas = texto.split("\\R", -1);
        for (int i = 0; i < lineas.length; i++) {
            if (lineas[i].isBlank()) {
                continue;
            }
            if (montos.size() == MAX_MONTOS) {
                throw new IllegalArgumentException("Ingrese hasta 20 montos por lote.");
            }
            try {
                montos.add(leerMonto(lineas[i]));
            } catch (IllegalArgumentException error) {
                throw new IllegalArgumentException("Línea " + (i + 1) + ". " + error.getMessage(), error);
            }
        }
        return List.copyOf(montos);
    }

    public static Resultado convertir(List<BigDecimal> montos, UnaryOperator<BigDecimal> convertir) {
        List<Fila> filas = new ArrayList<>(montos.size());
        Nodo raiz = dividir(montos, 0, montos.size(), convertir, filas);
        List<Paso> traza = new ArrayList<>();
        registrarTraza(raiz, 0, montos.size(), 0, traza);
        return new Resultado(List.copyOf(filas), raiz.soles(), raiz.dolares(), List.copyOf(traza));
    }

    private static Nodo dividir(List<BigDecimal> montos, int inicio, int fin,
                                UnaryOperator<BigDecimal> convertir, List<Fila> filas) {
        int cantidad = fin - inicio;
        if (cantidad == 0) {
            return new Nodo(CERO, CERO, null, null);
        }
        if (cantidad == 1) {
            BigDecimal soles = montos.get(inicio);
            BigDecimal dolares = convertir.apply(soles).setScale(2, RoundingMode.HALF_UP);
            filas.add(new Fila(inicio + 1, soles, dolares));
            return new Nodo(soles, dolares, null, null);
        }

        int mitad = inicio + cantidad / 2;
        Nodo izquierda = dividir(montos, inicio, mitad, convertir, filas);
        Nodo derecha = dividir(montos, mitad, fin, convertir, filas);
        return new Nodo(izquierda.soles().add(derecha.soles()),
                        izquierda.dolares().add(derecha.dolares()), izquierda, derecha);
    }

    private static void registrarTraza(Nodo nodo, int inicio, int fin, int nivel, List<Paso> pasos) {
        int cantidad = fin - inicio;
        if (cantidad == 0) {
            pasos.add(new Paso("Sin montos", "Caso base vacío", nivel, nodo.soles(), nodo.dolares()));
            return;
        }
        if (cantidad == 1) {
            pasos.add(new Paso("Monto " + (inicio + 1), "Conversión individual", nivel,
                    nodo.soles(), nodo.dolares()));
            return;
        }

        pasos.add(new Paso("Montos " + (inicio + 1) + " a " + fin, "Suma de dos subtotales", nivel,
                nodo.soles(), nodo.dolares()));
        int mitad = inicio + cantidad / 2;
        registrarTraza(nodo.izquierda(), inicio, mitad, nivel + 1, pasos);
        registrarTraza(nodo.derecha(), mitad, fin, nivel + 1, pasos);
    }
}

