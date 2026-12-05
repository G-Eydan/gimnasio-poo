package gympro.persistencia;

import gympro.excepciones.PersistenciaException;
import gympro.modelo.membresia.Pago;
import gympro.servicio.Gimnasio;

import java.util.function.Consumer;

/**
 * Coordina dónde se guardan los datos (HU-13): el respaldo completo
 * {@code respaldo_gympro.dat} ({@link PersistenciaObjetos}) y el registro binario de
 * pagos {@code pagos.bin} ({@link ArchivoBinario}).
 *
 * <ul>
 *   <li><b>Al iniciar</b> ({@link #cargarAlIniciar()}): si existe el respaldo .dat se carga;
 *       si no, se empieza con un gimnasio vacío.</li>
 *   <li><b>Cada pago nuevo</b> ({@link #registrarPago(Pago)}): se agrega a {@code pagos.bin}.</li>
 *   <li><b>Al guardar</b> ({@link #guardarTodo(Gimnasio)}): se escribe el respaldo .dat.</li>
 * </ul>
 *
 * @author I2
 */
public class GestorDatos
{
    private final PersistenciaObjetos respaldo;
    private final ArchivoBinario archivoPagos;
    private String ultimoAviso;
    /** Dónde mostrar avisos (por ejemplo, la barra de estado); puede ser {@code null}. */
    private Consumer<String> avisos;

    /** Usa las rutas por defecto: {@code datos/respaldo_gympro.dat} y {@code datos/pagos.bin}. */
    public GestorDatos()
    {
        this(new PersistenciaObjetos(), new ArchivoBinario());
    }

    public GestorDatos(PersistenciaObjetos respaldo, ArchivoBinario archivoPagos)
    {
        this.respaldo = respaldo;
        this.archivoPagos = archivoPagos;
    }

    public void setAvisos(Consumer<String> avisos)
    {
        this.avisos = avisos;
    }

    /** @return el último aviso (por ejemplo, de dónde se cargaron los datos al iniciar), o {@code null} */
    public String getUltimoAviso()
    {
        return ultimoAviso;
    }

    public PersistenciaObjetos getRespaldo()
    {
        return respaldo;
    }

    public ArchivoBinario getArchivoPagos()
    {
        return archivoPagos;
    }

    /**
     * Carga los datos al abrir el programa: del respaldo .dat si existe; si no, un gimnasio vacío.
     *
     * @return el gimnasio cargado (nunca {@code null})
     */
    public Gimnasio cargarAlIniciar()
    {
        if(respaldo.existeRespaldo())
        {
            try
            {
                Gimnasio g = respaldo.cargar();
                avisar("Datos cargados del respaldo " + respaldo.getRuta() + ".");
                return g;
            }
            catch(PersistenciaException e)
            {
                avisar("No se pudo leer el respaldo: " + e.getMessage());
            }
        }
        return new Gimnasio("GymPro");
    }

    /**
     * Guarda todo en el respaldo .dat.
     *
     * @return un resumen de dónde se guardó
     * @throws PersistenciaException si no se pudo escribir el respaldo .dat
     */
    public String guardarTodo(Gimnasio gimnasio) throws PersistenciaException
    {
        respaldo.guardar(gimnasio);
        return "Datos guardados en " + respaldo.getRuta() + ".";
    }

    /**
     * Registra un pago recién hecho en {@code pagos.bin}. Si falla, se avisa con un mensaje
     * (el pago ya quedó en memoria y se guardará en el .dat).
     */
    public void registrarPago(Pago pago)
    {
        try
        {
            archivoPagos.registrarPago(pago);
            avisar("Pago " + pago.getCodigo() + " registrado en " + archivoPagos.getRuta() + ".");
        }
        catch(PersistenciaException e)
        {
            avisar(e.getMessage());
        }
    }

    private void avisar(String mensaje)
    {
        ultimoAviso = mensaje;
        if(avisos != null) avisos.accept(mensaje);
    }
}
