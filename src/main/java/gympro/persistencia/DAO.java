package gympro.persistencia;

import gympro.excepciones.PersistenciaException;
import java.util.ArrayList;

/**
 * Operaciones CRUD básicas para los objetos de acceso a datos (HU-14).
 *
 * @author I3
 */
public interface DAO<T>
{
    void insertar(T entidad) throws PersistenciaException;

    void actualizar(T entidad) throws PersistenciaException;

    void eliminar(String id) throws PersistenciaException;

    T buscarPorId(String id) throws PersistenciaException;

    ArrayList<T> listarTodos() throws PersistenciaException;
}