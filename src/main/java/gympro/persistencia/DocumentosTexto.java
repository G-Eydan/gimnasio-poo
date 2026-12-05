package gympro.persistencia;

import gympro.excepciones.PersistenciaException;
import gympro.modelo.entrenamiento.DetalleRutina;
import gympro.modelo.entrenamiento.Rutina;
import gympro.modelo.enums.DiaSemana;
import gympro.modelo.membresia.Pago;
import gympro.modelo.persona.Miembro;

import java.time.format.DateTimeFormatter;
import java.util.Locale;

/**
 * Documentos de texto para el miembro (HU-15): el comprobante de cada pago
 * ({@code reportes/comprobante_Pxxxx.txt}) y su rutina
 * ({@code reportes/rutina_Mxxxx.txt}), escritos con {@link ArchivoTexto}.
 *
 * @author I2
 */
public final class DocumentosTexto
{
    /** Carpeta donde se guardan los documentos. */
    public static final String CARPETA = "reportes";
    private static final DateTimeFormatter FORMATO = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private DocumentosTexto()
    {
    }

    /**
     * Escribe el comprobante del pago en {@code reportes/comprobante_<código>.txt}.
     *
     * @return la ruta del archivo creado
     * @throws PersistenciaException si no se pudo escribir
     */
    public static String guardarComprobante(Pago pago) throws PersistenciaException
    {
        if(pago == null) throw new PersistenciaException("No hay pago para generar el comprobante.");
        String ruta = CARPETA + "/comprobante_" + pago.getCodigo() + ".txt";
        ArchivoTexto.escribirTexto(pago.generarComprobante(), ruta);
        return ruta;
    }

    /**
     * Escribe la rutina en {@code reportes/rutina_<código del miembro>.txt}, agrupada por día.
     *
     * @return la ruta del archivo creado
     * @throws PersistenciaException si no hay rutina o no se pudo escribir
     */
    public static String guardarRutina(Rutina rutina) throws PersistenciaException
    {
        if(rutina == null) throw new PersistenciaException("El miembro no tiene una rutina para exportar.");
        String codigo = rutina.getMiembro() == null ? rutina.getCodigo() : rutina.getMiembro().getCodigo();
        String ruta = CARPETA + "/rutina_" + codigo + ".txt";
        ArchivoTexto.escribirTexto(textoRutina(rutina), ruta);
        return ruta;
    }

    /** Texto legible de la rutina: datos generales y ejercicios agrupados por día. */
    public static String textoRutina(Rutina rutina)
    {
        String linea = "=".repeat(60);
        StringBuilder sb = new StringBuilder();
        sb.append(linea).append('\n');
        sb.append("            GYMPRO - RUTINA DE ENTRENAMIENTO\n");
        sb.append(linea).append('\n');
        Miembro m = rutina.getMiembro();
        if(m != null)
        {
            sb.append(String.format("Miembro    : %s (%s)%n", m.getNombreCompleto(), m.getCodigo()));
        }
        sb.append(String.format("Rutina     : %s  [%s]%n", rutina.getNombre(), rutina.getCodigo()));
        sb.append(String.format("Objetivo   : %s%n", capitalizar(rutina.getObjetivo().name())));
        sb.append(String.format("Entrenador : %s%n",
                rutina.getEntrenador() == null ? "-" : rutina.getEntrenador().getNombreCompleto()));
        sb.append(String.format("Creada el  : %s%n", FORMATO.format(rutina.getFechaCreacion())));
        sb.append(String.format("Ejercicios : %d   (series totales: %d)%n", rutina.getNumDetalles(), rutina.getTotalSeries()));

        for(DiaSemana dia : DiaSemana.values())
        {
            DetalleRutina[] delDia = rutina.getDetallesPorDia(dia);
            if(delDia.length == 0) continue;
            sb.append('\n').append(capitalizar(dia.name())).append('\n');
            sb.append(String.format(Locale.US, "  %-24s %7s %8s %9s%n", "Ejercicio", "Series", "Peso", "Descanso"));
            for(DetalleRutina d : delDia)
            {
                sb.append(String.format(Locale.US, "  %-24s %3d x %-3d %5.1f kg %7d s%n", d.getEjercicio().getNombre(),
                        d.getSeries(), d.getRepeticiones(), d.getPeso(), d.getDescansoSeg()));
            }
        }
        if(rutina.getNumDetalles() == 0) sb.append("\n(La rutina aún no tiene ejercicios)\n");
        sb.append(linea).append('\n');
        return sb.toString();
    }

    private static String capitalizar(String texto)
    {
        String t = texto.replace('_', ' ').toLowerCase();
        return t.isEmpty() ? t : Character.toUpperCase(t.charAt(0)) + t.substring(1);
    }
}
