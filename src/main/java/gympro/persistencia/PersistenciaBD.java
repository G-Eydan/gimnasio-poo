package gympro.persistencia;

import gympro.excepciones.DatosInvalidosException;
import gympro.excepciones.PersistenciaException;
import gympro.modelo.entrenamiento.Ejercicio;
import gympro.modelo.entrenamiento.Rutina;
import gympro.modelo.membresia.Membresia;
import gympro.modelo.membresia.Pago;
import gympro.modelo.membresia.Plan;
import gympro.modelo.persona.Entrenador;
import gympro.modelo.persona.Miembro;
import gympro.servicio.Gimnasio;

import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;

/**
 * Persistencia del gimnasio contra base de datos JDBC (HU-14).
 *
 * <p>Incluye el método transaccional {@link #registrarContratacionConPago(Membresia, Pago)}
 * con {@code setAutoCommit(false)}, {@code commit()} y {@code rollback()}.</p>
 *
 * @author I3
 */
public class PersistenciaBD implements Persistencia
{
    private final PlanDAO planDAO = new PlanDAO();
    private final EntrenadorDAO entrenadorDAO = new EntrenadorDAO();
    private final MiembroDAO miembroDAO = new MiembroDAO();
    private final MembresiaDAO membresiaDAO = new MembresiaDAO();
    private final PagoDAO pagoDAO = new PagoDAO();
    private final EjercicioDAO ejercicioDAO = new EjercicioDAO();
    private final RutinaDAO rutinaDAO = new RutinaDAO();

    /**
     * Guarda una nueva membresía y su pago en una sola transacción atómica.
     */
    public void registrarContratacionConPago(Membresia membresia, Pago pago) throws PersistenciaException
    {
        if(membresia == null || pago == null)
            throw new PersistenciaException("La membresía y el pago son obligatorios.");

        Connection conn = ConexionBD.getInstancia().getConexion();
        boolean autoCommitAnterior = true;
        try
        {
            autoCommitAnterior = conn.getAutoCommit();
            conn.setAutoCommit(false);

            membresiaDAO.insertar(membresia);
            pagoDAO.insertar(pago);

            conn.commit();
        }
        catch(SQLException | PersistenciaException e)
        {
            try
            {
                conn.rollback();
            }
            catch(SQLException exRollback)
            {
                throw new PersistenciaException("Error al revertir transacción: " + exRollback.getMessage(), exRollback);
            }
            throw (e instanceof PersistenciaException pe) ? pe
                    : new PersistenciaException("Error en transacción de membresía y pago: " + e.getMessage(), e);
        }
        finally
        {
            try
            {
                conn.setAutoCommit(autoCommitAnterior);
            }
            catch(SQLException ignored)
            {
            }
        }
    }

    @Override
    public void guardar(Gimnasio gimnasio) throws PersistenciaException
    {
        if(gimnasio == null) throw new PersistenciaException("No hay datos del gimnasio que guardar.");

        Connection conn = ConexionBD.getInstancia().getConexion();
        boolean autoCommitAnterior = true;
        try
        {
            autoCommitAnterior = conn.getAutoCommit();
            conn.setAutoCommit(false);

            limpiarTablas(conn);

            for(Plan p : gimnasio.listarPlanes()) planDAO.insertar(p);
            for(Entrenador ent : gimnasio.listarEntrenadores()) entrenadorDAO.insertar(ent);
            for(Miembro m : gimnasio.listarMiembros()) miembroDAO.insertar(m);
            for(Membresia mem : gimnasio.getMembresias()) membresiaDAO.insertar(mem);
            for(Pago pago : gimnasio.getPagos()) pagoDAO.insertar(pago);
            for(Ejercicio ej : gimnasio.getCatalogoEjercicios()) ejercicioDAO.insertar(ej);
            for(Miembro m : gimnasio.listarMiembros())
            {
                for(Rutina r : m.getHistorialRutinas())
                {
                    rutinaDAO.insertar(r);
                }
            }

            conn.commit();
        }
        catch(SQLException | PersistenciaException e)
        {
            try
            {
                conn.rollback();
            }
            catch(SQLException ignored)
            {
            }
            throw (e instanceof PersistenciaException pe) ? pe
                    : new PersistenciaException("No se pudo guardar en la base de datos: " + e.getMessage(), e);
        }
        finally
        {
            try
            {
                conn.setAutoCommit(autoCommitAnterior);
            }
            catch(SQLException ignored)
            {
            }
        }
    }

    @Override
    public Gimnasio cargar() throws PersistenciaException
    {
        Gimnasio gimnasio = new Gimnasio("GymPro");
        try
        {
            for(Plan p : planDAO.listarTodos())
            {
                if(gimnasio.buscarPlan(p.getCodigo()) == null) gimnasio.crearPlan(p);
            }
            for(Entrenador ent : entrenadorDAO.listarTodos())
            {
                gimnasio.registrarEntrenador(ent);
            }
            for(Miembro m : miembroDAO.listarTodos())
            {
                gimnasio.registrarMiembro(m);
            }
            for(Ejercicio ej : ejercicioDAO.listarTodos())
            {
                if(!gimnasio.getCatalogoEjercicios().contains(ej)) gimnasio.agregarEjercicioCatalogo(ej);
            }
            return gimnasio;
        }
        catch(DatosInvalidosException e)
        {
            throw new PersistenciaException("Datos inconsistentes al cargar desde la BD: " + e.getMessage(), e);
        }
    }

    private void limpiarTablas(Connection conn) throws SQLException
    {
        String[] orden = {
                "detalle_rutina", "rutina", "pago", "membresia",
                "miembro", "entrenador_disponibilidad", "entrenador_especialidad",
                "entrenador", "persona", "plan", "ejercicio"
        };
        try(Statement st = conn.createStatement())
        {
            for(String tabla : orden)
            {
                st.executeUpdate("DELETE FROM " + tabla);
            }
        }
    }

    /** @return true si la base de datos no tiene ningún miembro ni pago guardado */
    public boolean estaVacia() throws PersistenciaException
    {
        Connection conn = ConexionBD.getInstancia().getConexion();
        try(Statement st = conn.createStatement();
            java.sql.ResultSet rs = st.executeQuery("SELECT (SELECT COUNT(*) FROM miembro) + (SELECT COUNT(*) FROM pago)"))
        {
            return !rs.next() || rs.getInt(1) == 0;
        }
        catch(SQLException e)
        {
            throw new PersistenciaException("No se pudo consultar la base de datos: " + e.getMessage(), e);
        }
    }
}
