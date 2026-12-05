package gympro.persistencia;

import gympro.excepciones.PersistenciaException;
import gympro.modelo.membresia.Pago;
import gympro.servicio.Gimnasio;

import java.util.function.Consumer;

/**
 * Coordina dónde se guardan los datos (HU-13 y HU-14): la base de datos SQLite
 * ({@link PersistenciaBD}) cuando hay conexión y, siempre, el respaldo
 * {@code respaldo_gympro.dat} ({@link PersistenciaObjetos}).
 *
 * <ul>
 *   <li><b>Al iniciar</b> ({@link #cargarAlIniciar()}): si la BD responde y tiene datos se
 *       carga de ahí; si no, del respaldo .dat. Si la BD no está disponible el sistema
 *       trabaja en <b>modo sin conexión</b> con el .dat y lo avisa.</li>
 *   <li><b>Cada pago nuevo</b> ({@link #registrarPago(Pago)}): se agrega a {@code pagos.bin},
 *       se genera su comprobante en {@code reportes/} (HU-15) y, con conexión, se guarda la
 *       membresía y el pago en una transacción.</li>
 *   <li><b>Al guardar</b> ({@link #guardarTodo(Gimnasio)}): .dat y, con conexión, la BD.</li>
 * </ul>
 *
 * @author I2
 */
public class GestorDatos
{
    private final PersistenciaObjetos respaldo;
    private final PersistenciaBD baseDatos = new PersistenciaBD();
    private final ArchivoBinario archivoPagos;
    private boolean conectado;
    private String ultimoError;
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

    /** @return true si la base de datos está conectada; false en modo sin conexión */
    public boolean isConectado()
    {
        return conectado;
    }

    /** @return el último error de la base de datos, o {@code null} */
    public String getUltimoError()
    {
        return ultimoError;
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
     * Intenta conectarse a la base de datos (crea las tablas si no existen).
     *
     * @return true si quedó conectada
     */
    public boolean conectar()
    {
        try
        {
            ConexionBD.getInstancia().getConexion();
            conectado = true;
            ultimoError = null;
        }
        catch(PersistenciaException e)
        {
            pasarASinConexion(e);
        }
        return conectado;
    }

    /** Cierra la conexión y sigue trabajando solo con el respaldo .dat. */
    public void desconectar()
    {
        try
        {
            ConexionBD.getInstancia().cerrar();
        }
        catch(PersistenciaException ignorada)
        {
            // al cerrar no hay nada más que hacer
        }
        conectado = false;
    }

    /**
     * Carga los datos al abrir el programa: de la BD si responde y tiene datos, si no del
     * respaldo .dat, y si tampoco existe, un gimnasio vacío.
     *
     * @return el gimnasio cargado (nunca {@code null})
     */
    public Gimnasio cargarAlIniciar()
    {
        if(conectar())
        {
            try
            {
                if(!baseDatos.estaVacia())
                {
                    Gimnasio g = baseDatos.cargar();
                    avisar("Datos cargados desde la base de datos.");
                    return g;
                }
            }
            catch(PersistenciaException e)
            {
                pasarASinConexion(e);
            }
        }
        if(respaldo.existeRespaldo())
        {
            try
            {
                Gimnasio g = respaldo.cargar();
                avisar("Datos cargados del respaldo " + respaldo.getRuta()
                        + (conectado ? "." : " (modo sin conexión)."));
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
     * Guarda todo en el respaldo .dat y, si hay conexión, en la base de datos.
     *
     * @return un resumen de dónde se guardó
     * @throws PersistenciaException si no se pudo escribir el respaldo .dat
     */
    public String guardarTodo(Gimnasio gimnasio) throws PersistenciaException
    {
        respaldo.guardar(gimnasio);
        if(!conectado) return "Datos guardados en " + respaldo.getRuta() + " (sin conexión a la BD).";
        try
        {
            baseDatos.guardar(gimnasio);
            return "Datos guardados en la base de datos y en " + respaldo.getRuta() + ".";
        }
        catch(PersistenciaException e)
        {
            pasarASinConexion(e);
            return "Datos guardados en " + respaldo.getRuta() + ". La base de datos falló: " + e.getMessage();
        }
    }

    /**
     * Sincroniza la BD con los datos en memoria (borra y vuelve a escribir todo).
     *
     * @throws PersistenciaException si no hay conexión o la transacción falla
     */
    public void sincronizarBD(Gimnasio gimnasio) throws PersistenciaException
    {
        exigirConexion();
        baseDatos.guardar(gimnasio);
    }

    /**
     * @return el gimnasio leído de la base de datos
     * @throws PersistenciaException si no hay conexión o los datos no se pueden leer
     */
    public Gimnasio cargarDesdeBD() throws PersistenciaException
    {
        exigirConexion();
        return baseDatos.cargar();
    }

    /**
     * Registra un pago recién hecho: lo agrega a {@code pagos.bin}, genera su comprobante
     * .txt y, con conexión, guarda membresía y pago en una sola transacción. Un fallo en
     * uno de los pasos no impide los demás; se avisa con un mensaje.
     */
    public void registrarPago(Pago pago)
    {
        StringBuilder problemas = new StringBuilder();
        try
        {
            archivoPagos.registrarPago(pago);
        }
        catch(PersistenciaException e)
        {
            problemas.append(e.getMessage()).append(' ');
        }

        String comprobante = null;
        try
        {
            comprobante = DocumentosTexto.guardarComprobante(pago);
        }
        catch(PersistenciaException e)
        {
            problemas.append(e.getMessage()).append(' ');
        }

        if(conectado)
        {
            try
            {
                baseDatos.registrarContratacionConPago(pago.getMembresia(), pago);
            }
            catch(PersistenciaException e)
            {
                pasarASinConexion(e);
                problemas.append("La BD no guardó el pago (se guardará en el .dat). ");
            }
        }

        if(problemas.length() > 0) avisar(problemas.toString().trim());
        else avisar("Pago " + pago.getCodigo() + " registrado. Comprobante: " + comprobante);
    }

    private void exigirConexion() throws PersistenciaException
    {
        if(!conectado && !conectar())
            throw new PersistenciaException("No hay conexión con la base de datos: " + ultimoError);
    }

    private void pasarASinConexion(PersistenciaException e)
    {
        conectado = false;
        ultimoError = e.getMessage();
        avisar("Base de datos no disponible: se trabaja con el respaldo .dat.");
    }

    private void avisar(String mensaje)
    {
        ultimoAviso = mensaje;
        if(avisos != null) avisos.accept(mensaje);
    }
}
