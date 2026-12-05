package gympro.persistencia;

import gympro.excepciones.DatosInvalidosException;
import gympro.excepciones.PersistenciaException;
import gympro.excepciones.RutinaLlenaException;
import gympro.modelo.entrenamiento.DetalleRutina;
import gympro.modelo.entrenamiento.Ejercicio;
import gympro.modelo.entrenamiento.Rutina;
import gympro.modelo.enums.DiaSemana;
import gympro.modelo.enums.Objetivo;
import gympro.modelo.persona.Entrenador;
import gympro.modelo.persona.Miembro;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;

/**
 * DAO para {@code rutina} y sus filas en {@code detalle_rutina} (HU-14).
 *
 * @author I3
 */
public class RutinaDAO implements DAO<Rutina>
{
    private final MiembroDAO miembroDAO = new MiembroDAO();
    private final EntrenadorDAO entrenadorDAO = new EntrenadorDAO();
    private final EjercicioDAO ejercicioDAO = new EjercicioDAO();

    @Override
    public void insertar(Rutina r) throws PersistenciaException
    {
        String sqlRutina = "INSERT INTO rutina (codigo, nombre, objetivo, cod_miembro, cod_entrenador, fecha_creacion, activa) "
                           + "VALUES (?, ?, ?, ?, ?, ?, ?)";
        String sqlDet = "INSERT INTO detalle_rutina (cod_rutina, nom_ejercicio, dia, series, repeticiones, peso, descanso_seg) "
                        + "VALUES (?, ?, ?, ?, ?, ?, ?)";

        Connection conn = ConexionBD.getInstancia().getConexion();
        try(PreparedStatement psR = conn.prepareStatement(sqlRutina);
            PreparedStatement psD = conn.prepareStatement(sqlDet))
        {
            psR.setString(1, r.getCodigo());
            psR.setString(2, r.getNombre());
            psR.setString(3, r.getObjetivo().name());
            psR.setString(4, r.getMiembro().getCodigo());
            psR.setString(5, r.getEntrenador() == null ? null : r.getEntrenador().getCodigo());
            psR.setDate(6, Date.valueOf(r.getFechaCreacion()));
            psR.setBoolean(7, r.isActiva());
            psR.executeUpdate();

            for(DetalleRutina d : r.getDetalles())
            {
                psD.setString(1, r.getCodigo());
                psD.setString(2, d.getEjercicio().getNombre());
                psD.setString(3, d.getDia().name());
                psD.setInt(4, d.getSeries());
                psD.setInt(5, d.getRepeticiones());
                psD.setDouble(6, d.getPeso());
                psD.setInt(7, d.getDescansoSeg());
                psD.addBatch();
            }
            psD.executeBatch();
        }
        catch(SQLException e)
        {
            throw new PersistenciaException("Error al insertar rutina " + r.getCodigo() + ": " + e.getMessage(), e);
        }
    }

    @Override
    public void actualizar(Rutina r) throws PersistenciaException
    {
        String sql = "UPDATE rutina SET nombre = ?, objetivo = ?, activa = ? WHERE codigo = ?";
        Connection conn = ConexionBD.getInstancia().getConexion();
        try(PreparedStatement ps = conn.prepareStatement(sql))
        {
            ps.setString(1, r.getNombre());
            ps.setString(2, r.getObjetivo().name());
            ps.setBoolean(3, r.isActiva());
            ps.setString(4, r.getCodigo());
            ps.executeUpdate();
        }
        catch(SQLException e)
        {
            throw new PersistenciaException("Error al actualizar rutina " + r.getCodigo() + ": " + e.getMessage(), e);
        }
    }

    @Override
    public void eliminar(String codigo) throws PersistenciaException
    {
        Connection conn = ConexionBD.getInstancia().getConexion();
        try(PreparedStatement ps1 = conn.prepareStatement("DELETE FROM detalle_rutina WHERE cod_rutina = ?");
            PreparedStatement ps2 = conn.prepareStatement("DELETE FROM rutina WHERE codigo = ?"))
        {
            ps1.setString(1, codigo);
            ps1.executeUpdate();
            ps2.setString(1, codigo);
            ps2.executeUpdate();
        }
        catch(SQLException e)
        {
            throw new PersistenciaException("Error al eliminar rutina " + codigo + ": " + e.getMessage(), e);
        }
    }

    @Override
    public Rutina buscarPorId(String codigo) throws PersistenciaException
    {
        String sql = "SELECT codigo, nombre, objetivo, cod_miembro, cod_entrenador, activa FROM rutina WHERE codigo = ?";
        Connection conn = ConexionBD.getInstancia().getConexion();
        try(PreparedStatement ps = conn.prepareStatement(sql))
        {
            ps.setString(1, codigo);
            try(ResultSet rs = ps.executeQuery())
            {
                if(!rs.next()) return null;
                return mapearConDetalles(conn, rs);
            }
        }
        catch(SQLException | DatosInvalidosException | RutinaLlenaException e)
        {
            throw new PersistenciaException("Error al buscar rutina " + codigo + ": " + e.getMessage(), e);
        }
    }

    @Override
    public ArrayList<Rutina> listarTodos() throws PersistenciaException
    {
        String sql = "SELECT codigo, nombre, objetivo, cod_miembro, cod_entrenador, activa FROM rutina ORDER BY codigo";
        ArrayList<Rutina> lista = new ArrayList<>();
        Connection conn = ConexionBD.getInstancia().getConexion();
        try(PreparedStatement ps = conn.prepareStatement(sql);
            ResultSet rs = ps.executeQuery())
        {
            while(rs.next())
            {
                lista.add(mapearConDetalles(conn, rs));
            }
            return lista;
        }
        catch(SQLException | DatosInvalidosException | RutinaLlenaException e)
        {
            throw new PersistenciaException("Error al listar rutinas: " + e.getMessage(), e);
        }
    }

    private Rutina mapearConDetalles(Connection conn, ResultSet rs)
            throws SQLException, PersistenciaException, DatosInvalidosException, RutinaLlenaException
    {
        String codigo = rs.getString("codigo");
        Miembro miembro = miembroDAO.buscarPorId(rs.getString("cod_miembro"));
        String codEnt = rs.getString("cod_entrenador");
        Entrenador entrenador = (codEnt != null) ? entrenadorDAO.buscarPorId(codEnt) : null;

        Rutina r = new Rutina(codigo, rs.getString("nombre"),
                Objetivo.valueOf(rs.getString("objetivo")), miembro, entrenador);
        if(!rs.getBoolean("activa")) r.archivar();

        String sqlDet = "SELECT nom_ejercicio, dia, series, repeticiones, peso, descanso_seg "
                        + "FROM detalle_rutina WHERE cod_rutina = ? ORDER BY id";
        try(PreparedStatement psD = conn.prepareStatement(sqlDet))
        {
            psD.setString(1, codigo);
            try(ResultSet rsD = psD.executeQuery())
            {
                while(rsD.next())
                {
                    Ejercicio ej = ejercicioDAO.buscarPorId(rsD.getString("nom_ejercicio"));
                    if(ej != null)
                    {
                        r.agregarEjercicio(
                                ej,
                                DiaSemana.valueOf(rsD.getString("dia")),
                                rsD.getInt("series"),
                                rsD.getInt("repeticiones"),
                                rsD.getDouble("peso"),
                                rsD.getInt("descanso_seg")
                        );
                    }
                }
            }
        }
        return r;
    }
}