package gympro.persistencia;

import gympro.excepciones.PersistenciaException;
import gympro.servicio.Gimnasio;

/**
 * Forma de guardar y recuperar todos los datos del gimnasio. La implementan
 * {@link PersistenciaObjetos} (archivo .dat) y, más adelante, {@code PersistenciaBD}.
 *
 * @author I3
 */
public interface Persistencia
{
    /**
     * Guarda todos los datos del gimnasio.
     */
    void guardar(Gimnasio gimnasio) throws PersistenciaException;

    /**
     * @return el gimnasio recuperado con todos sus datos
     */
    Gimnasio cargar() throws PersistenciaException;
}