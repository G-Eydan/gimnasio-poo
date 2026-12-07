package gympro.persistencia;

import gympro.excepciones.GimnasioException;
import gympro.excepciones.PersistenciaException;
import gympro.modelo.entrenamiento.Ejercicio;
import gympro.modelo.enums.DiaSemana;
import gympro.modelo.enums.EstadoMembresia;
import gympro.modelo.enums.MetodoPago;
import gympro.modelo.enums.Objetivo;
import gympro.modelo.entrenamiento.Rutina;
import gympro.modelo.membresia.Membresia;
import gympro.modelo.membresia.Pago;
import gympro.modelo.membresia.Plan;
import gympro.modelo.persona.Entrenador;
import gympro.modelo.persona.Miembro;
import gympro.servicio.Gimnasio;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.HashMap;
import java.util.Map;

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

            Miembro miembro = membresia.getMiembro();
            if(!existeMiembro(conn, miembro.getCodigo())) miembroDAO.insertar(miembro);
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

    /**
     * Reconstruye todo el gimnasio desde la base de datos: planes, entrenadores, miembros
     * (con sus códigos originales), ejercicios, asignaciones miembro-entrenador,
     * membresías con su pago y rutinas con sus ejercicios. Los objetos se enlazan por
     * código con mapas, para que cada miembro, plan o entrenador exista una sola vez.
     * Las filas que apuntan a un registro inexistente se omiten.
     */
    @Override
    public Gimnasio cargar() throws PersistenciaException
    {
        Gimnasio gimnasio = new Gimnasio("GymPro");
        Connection conn = ConexionBD.getInstancia().getConexion();
        try
        {
            HashMap<String, Plan> planes = new HashMap<>();
            for(Plan p : planDAO.listarTodos())
            {
                if(gimnasio.buscarPlan(p.getCodigo()) == null) gimnasio.crearPlan(p);
                planes.put(p.getCodigo(), gimnasio.buscarPlan(p.getCodigo()));
            }

            HashMap<String, Entrenador> entrenadores = new HashMap<>();
            for(Entrenador ent : entrenadorDAO.listarTodos())
            {
                gimnasio.registrarEntrenador(ent);
                entrenadores.put(ent.getCodigo(), ent);
            }

            HashMap<String, Miembro> miembros = new HashMap<>();
            for(Miembro m : miembroDAO.listarTodos())
            {
                gimnasio.registrarMiembro(m);
                miembros.put(m.getCodigo(), m);
            }

            HashMap<String, Ejercicio> ejercicios = new HashMap<>();
            for(Ejercicio ej : gimnasio.getCatalogoEjercicios()) ejercicios.put(ej.getNombre(), ej);
            for(Ejercicio ej : ejercicioDAO.listarTodos())
            {
                if(!ejercicios.containsKey(ej.getNombre()))
                {
                    gimnasio.agregarEjercicioCatalogo(ej);
                    ejercicios.put(ej.getNombre(), ej);
                }
            }

            cargarMembresiasYPagos(conn, gimnasio, miembros, planes);
            cargarAsignaciones(conn, gimnasio, miembros, entrenadores);
            cargarRutinas(conn, gimnasio, miembros, entrenadores, ejercicios);
            return gimnasio;
        }
        catch(SQLException | GimnasioException e)
        {
            throw new PersistenciaException("Datos inconsistentes al cargar desde la BD: " + e.getMessage(), e);
        }
    }

    /** El miembro pudo registrarse después de la última sincronización: se guarda en la misma transacción. */
    private boolean existeMiembro(Connection conn, String codigo) throws SQLException
    {
        try(PreparedStatement ps = conn.prepareStatement("SELECT 1 FROM miembro WHERE codigo = ?"))
        {
            ps.setString(1, codigo);
            try(ResultSet rs = ps.executeQuery())
            {
                return rs.next();
            }
        }
    }

    private void cargarMembresiasYPagos(Connection conn, Gimnasio gimnasio, Map<String, Miembro> miembros,
                                        Map<String, Plan> planes) throws SQLException
    {
        String sql = "SELECT m.codigo, m.cod_miembro, m.cod_plan, m.fecha_inicio, m.estado, "
                     + "p.codigo AS cod_pago, p.fecha AS fecha_pago, p.matricula, p.metodo "
                     + "FROM membresia m LEFT JOIN pago p ON p.cod_membresia = m.codigo ORDER BY m.codigo";
        try(PreparedStatement ps = conn.prepareStatement(sql);
            ResultSet rs = ps.executeQuery())
        {
            while(rs.next())
            {
                Miembro miembro = miembros.get(rs.getString("cod_miembro"));
                Plan plan = planes.get(rs.getString("cod_plan"));
                if(miembro == null || plan == null) continue;

                Membresia membresia = new Membresia(rs.getString("codigo"), miembro, plan,
                        rs.getDate("fecha_inicio").toLocalDate());
                if(EstadoMembresia.CANCELADA.name().equals(rs.getString("estado"))) membresia.cancelar();

                Pago pago = null;
                String codPago = rs.getString("cod_pago");
                if(codPago != null)
                {
                    pago = new Pago(codPago, membresia, MetodoPago.valueOf(rs.getString("metodo")),
                            rs.getDouble("matricula") > 0, rs.getDate("fecha_pago").toLocalDate());
                }
                gimnasio.restaurarMembresia(membresia, pago);
            }
        }
    }

    private void cargarAsignaciones(Connection conn, Gimnasio gimnasio, Map<String, Miembro> miembros,
                                    Map<String, Entrenador> entrenadores) throws SQLException, GimnasioException
    {
        String sql = "SELECT codigo, cod_entrenador FROM miembro WHERE cod_entrenador IS NOT NULL ORDER BY codigo";
        try(PreparedStatement ps = conn.prepareStatement(sql);
            ResultSet rs = ps.executeQuery())
        {
            while(rs.next())
            {
                gimnasio.restaurarAsignacion(miembros.get(rs.getString("codigo")),
                        entrenadores.get(rs.getString("cod_entrenador")));
            }
        }
    }

    private void cargarRutinas(Connection conn, Gimnasio gimnasio, Map<String, Miembro> miembros,
                               Map<String, Entrenador> entrenadores, Map<String, Ejercicio> ejercicios)
            throws SQLException, GimnasioException
    {
        String sqlRutina = "SELECT codigo, nombre, objetivo, cod_miembro, cod_entrenador, fecha_creacion, activa "
                           + "FROM rutina ORDER BY codigo";
        String sqlDetalle = "SELECT nom_ejercicio, dia, series, repeticiones, peso, descanso_seg "
                            + "FROM detalle_rutina WHERE cod_rutina = ? ORDER BY id";
        try(PreparedStatement ps = conn.prepareStatement(sqlRutina);
            PreparedStatement psDet = conn.prepareStatement(sqlDetalle);
            ResultSet rs = ps.executeQuery())
        {
            while(rs.next())
            {
                Miembro miembro = miembros.get(rs.getString("cod_miembro"));
                if(miembro == null) continue;
                java.sql.Date fecha = rs.getDate("fecha_creacion");
                Rutina rutina = new Rutina(rs.getString("codigo"), rs.getString("nombre"),
                        Objetivo.valueOf(rs.getString("objetivo")), miembro,
                        entrenadores.get(rs.getString("cod_entrenador")),
                        fecha == null ? null : fecha.toLocalDate());

                psDet.setString(1, rutina.getCodigo());
                try(ResultSet rsDet = psDet.executeQuery())
                {
                    while(rsDet.next())
                    {
                        Ejercicio ej = ejercicios.get(rsDet.getString("nom_ejercicio"));
                        if(ej == null) continue;
                        rutina.agregarEjercicio(ej, DiaSemana.valueOf(rsDet.getString("dia")),
                                rsDet.getInt("series"), rsDet.getInt("repeticiones"),
                                rsDet.getDouble("peso"), rsDet.getInt("descanso_seg"));
                    }
                }
                if(!rs.getBoolean("activa")) rutina.archivar();
                gimnasio.restaurarRutina(rutina);
            }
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
