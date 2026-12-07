package gympro.servicio;

import gympro.modelo.enums.EstadoInscripcion;
import gympro.modelo.membresia.Membresia;
import gympro.modelo.membresia.Pago;
import gympro.modelo.persona.Miembro;

import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Reportes del administrador (HU-10 y HU-11): ingresos entre dos fechas, ingresos por mes,
 * la matriz de 12 meses × 3 tipos de plan, los planes más solicitados y las cifras del
 * dashboard. Solo lee los datos de {@link Gimnasio}; no modifica nada.
 *
 * @author I2
 */
public class ServicioReportes
{
    /** Columnas de la matriz de ingresos, en este orden. */
    public static final String[] TIPOS_PLAN = {"MENSUAL", "TRIMESTRAL", "ANUAL"};
    /** Nombres cortos de los meses para tablas y gráficos. */
    public static final String[] MESES = {"Ene", "Feb", "Mar", "Abr", "May", "Jun",
            "Jul", "Ago", "Sep", "Oct", "Nov", "Dic"};
    /** Días de anticipación con que una membresía se considera «por vencer». */
    public static final int DIAS_POR_VENCER = 7;

    private static final DateTimeFormatter FORMATO = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private final Gimnasio gimnasio;

    public ServicioReportes(Gimnasio gimnasio)
    {
        if(gimnasio == null) throw new IllegalArgumentException("El gimnasio no puede ser nulo");
        this.gimnasio = gimnasio;
    }

    // ------------------------------------------------------------------
    // HU-10: ingresos
    // ------------------------------------------------------------------

    /**
     * Pagos con fecha entre {@code desde} y {@code hasta} (ambas incluidas), ordenados por fecha.
     *
     * @throws IllegalArgumentException si falta una fecha o {@code desde} es posterior a {@code hasta}
     */
    public ArrayList<Pago> pagosEntre(LocalDate desde, LocalDate hasta)
    {
        validarRango(desde, hasta);
        ArrayList<Pago> lista = new ArrayList<>();
        for(Pago p : gimnasio.getPagos())
        {
            if(!p.getFecha().isBefore(desde) && !p.getFecha().isAfter(hasta)) lista.add(p);
        }
        lista.sort((a, b) -> a.getFecha().compareTo(b.getFecha()));
        return lista;
    }

    /** Suma de los pagos entre las dos fechas (incluidas). */
    public double ingresosEntre(LocalDate desde, LocalDate hasta)
    {
        double total = 0;
        for(Pago p : pagosEntre(desde, hasta)) total += p.getTotal();
        return total;
    }

    /** Ingresos de un mes concreto (por ejemplo, noviembre de 2026). */
    public double ingresosDelMes(int anio, int mes)
    {
        YearMonth ym = YearMonth.of(anio, mes);
        return ingresosEntre(ym.atDay(1), ym.atEndOfMonth());
    }

    /** @return arreglo de 12 posiciones (0 = enero) con los ingresos de cada mes del año */
    public double[] ingresosPorMes(int anio)
    {
        double[] meses = new double[12];
        for(Pago p : gimnasio.getPagos())
        {
            if(p.getFecha().getYear() == anio) meses[p.getFecha().getMonthValue() - 1] += p.getTotal();
        }
        return meses;
    }

    /**
     * Matriz de ingresos del año: fila = mes (0 = enero), columna = tipo de plan en el orden
     * de {@link #TIPOS_PLAN}. Es el arreglo 2D de HU-10.
     */
    public double[][] matrizIngresos(int anio)
    {
        double[][] matriz = new double[12][TIPOS_PLAN.length];
        for(Pago p : gimnasio.getPagos())
        {
            if(p.getFecha().getYear() != anio) continue;
            int col = indiceTipo(p.getMembresia().getPlan().getTipo());
            if(col >= 0) matriz[p.getFecha().getMonthValue() - 1][col] += p.getTotal();
        }
        return matriz;
    }

    /** @return total de cada columna (tipo de plan) de la matriz */
    public static double[] totalesPorTipo(double[][] matriz)
    {
        double[] totales = new double[TIPOS_PLAN.length];
        for(double[] fila : matriz)
        {
            for(int c = 0; c < totales.length; c++) totales[c] += fila[c];
        }
        return totales;
    }

    /** @return suma de una fila de la matriz (total del mes) */
    public static double totalFila(double[] fila)
    {
        double total = 0;
        for(double v : fila) total += v;
        return total;
    }

    // ------------------------------------------------------------------
    // HU-11: planes más solicitados
    // ------------------------------------------------------------------

    /**
     * Cuenta cuántas membresías se contrataron de cada plan (por nombre) con un
     * {@link HashMap} y devuelve el ranking de mayor a menor.
     *
     * @return mapa ordenado: nombre del plan → cantidad de membresías
     */
    public LinkedHashMap<String, Integer> planesMasSolicitados()
    {
        HashMap<String, Integer> conteo = new HashMap<>();
        for(Membresia m : gimnasio.getMembresias())
        {
            String plan = m.getPlan().getNombre();
            conteo.put(plan, conteo.getOrDefault(plan, 0) + 1);
        }

        List<Map.Entry<String, Integer>> entradas = new ArrayList<>(conteo.entrySet());
        entradas.sort((a, b) -> b.getValue() != a.getValue().intValue()
                ? Integer.compare(b.getValue(), a.getValue())
                : a.getKey().compareTo(b.getKey()));

        LinkedHashMap<String, Integer> ranking = new LinkedHashMap<>();
        for(Map.Entry<String, Integer> e : entradas) ranking.put(e.getKey(), e.getValue());
        return ranking;
    }

    /** Porcentaje (0-100) que representa {@code cantidad} sobre el total del ranking. */
    public static double porcentaje(int cantidad, Map<String, Integer> ranking)
    {
        int total = 0;
        for(int v : ranking.values()) total += v;
        return total == 0 ? 0 : cantidad * 100.0 / total;
    }

    // ------------------------------------------------------------------
    // Dashboard
    // ------------------------------------------------------------------

    /** Miembros (no dados de baja) con membresía activa hoy. */
    public int contarMiembrosActivos(LocalDate hoy)
    {
        return gimnasio.listarMiembrosActivos(hoy).size();
    }

    /** Miembros cuyo estado de inscripción hoy es el indicado (por ejemplo, POR_VENCER). */
    public int contarPorEstado(EstadoInscripcion estado, LocalDate hoy)
    {
        int n = 0;
        for(Miembro m : gimnasio.listarMiembros())
        {
            if(m.isActivo() && m.getEstadoInscripcion(hoy) == estado) n++;
        }
        return n;
    }

    /** Membresías que vencen en los próximos {@link #DIAS_POR_VENCER} días. */
    public int contarPorVencer(LocalDate hoy)
    {
        return gimnasio.getMembresiasProximasAVencer(DIAS_POR_VENCER, hoy).size();
    }

    // ------------------------------------------------------------------
    // Texto exportable (.txt)
    // ------------------------------------------------------------------

    /**
     * Reporte de texto con los pagos entre dos fechas, la matriz del año de {@code hasta}
     * y el ranking de planes. Se guarda en un .txt desde la pestaña Reportes.
     */
    public String generarReporteIngresos(LocalDate desde, LocalDate hasta)
    {
        String linea = "=".repeat(64);
        StringBuilder sb = new StringBuilder();
        sb.append(linea).append('\n');
        sb.append("  ").append(gimnasio.getNombre()).append(" - REPORTE DE INGRESOS\n");
        sb.append("  Periodo: ").append(FORMATO.format(desde)).append(" al ").append(FORMATO.format(hasta)).append('\n');
        sb.append("  Generado: ").append(FORMATO.format(LocalDate.now())).append('\n');
        sb.append(linea).append('\n');

        ArrayList<Pago> pagos = pagosEntre(desde, hasta);
        double total = 0;
        for(Pago p : pagos)
        {
            sb.append(p.generarLineaReporte()).append('\n');
            total += p.getTotal();
        }
        sb.append("-".repeat(64)).append('\n');
        sb.append(String.format(Locale.US, "Pagos: %d    TOTAL DEL PERIODO: S/ %.2f%n", pagos.size(), total));

        int anio = hasta.getYear();
        double[][] matriz = matrizIngresos(anio);
        sb.append('\n').append("INGRESOS ").append(anio).append(" POR MES Y TIPO DE PLAN (S/)\n");
        sb.append(String.format(Locale.US, "%-5s %12s %12s %12s %12s%n", "Mes", "Mensual", "Trimestral", "Anual", "Total"));
        for(int i = 0; i < 12; i++)
        {
            sb.append(String.format(Locale.US, "%-5s %12.2f %12.2f %12.2f %12.2f%n", MESES[i],
                    matriz[i][0], matriz[i][1], matriz[i][2], totalFila(matriz[i])));
        }
        double[] totales = totalesPorTipo(matriz);
        sb.append(String.format(Locale.US, "%-5s %12.2f %12.2f %12.2f %12.2f%n", "Total",
                totales[0], totales[1], totales[2], totalFila(totales)));

        LinkedHashMap<String, Integer> ranking = planesMasSolicitados();
        sb.append('\n').append("PLANES MÁS SOLICITADOS\n");
        int puesto = 1;
        for(Map.Entry<String, Integer> e : ranking.entrySet())
        {
            sb.append(String.format(Locale.US, "%d. %-20s %4d  (%.1f %%)%n", puesto++, e.getKey(), e.getValue(),
                    porcentaje(e.getValue(), ranking)));
        }
        sb.append(linea).append('\n');
        return sb.toString();
    }

    private static int indiceTipo(String tipo)
    {
        for(int i = 0; i < TIPOS_PLAN.length; i++)
        {
            if(TIPOS_PLAN[i].equals(tipo)) return i;
        }
        return -1;
    }

    private static void validarRango(LocalDate desde, LocalDate hasta)
    {
        if(desde == null || hasta == null) throw new IllegalArgumentException("Debe indicar las dos fechas.");
        if(desde.isAfter(hasta))
            throw new IllegalArgumentException("La fecha inicial no puede ser posterior a la final.");
    }
}
