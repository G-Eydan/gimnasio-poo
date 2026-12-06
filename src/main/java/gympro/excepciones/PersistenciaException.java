package gympro.excepciones;

/**
 * Error al guardar o cargar datos (archivos o base de datos). Guarda la causa original
 * para poder mostrar un mensaje claro sin perder el detalle técnico.
 *
 * @author I3
 */
public class PersistenciaException extends GimnasioException
{
    private static final long serialVersionUID = 1L;

    public PersistenciaException(String mensaje)
    {
        super(mensaje);
    }

    public PersistenciaException(String mensaje, Throwable causa)
    {
        super(mensaje);
        initCause(causa);
    }
}