package gympro.persistencia;

import gympro.excepciones.PersistenciaException;
import gympro.modelo.enums.EstadoMembresia;
import gympro.modelo.membresia.Membresia;
import gympro.modelo.membresia.Plan;
import gympro.modelo.persona.Miembro;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;

/**
 * DAO para la tabla {@code membresia} (HU-14).
 *
 * @author I3
 */
public class MembresiaDAO implements DAO<Membresia>
{
    private final MiembroDAO miembroDAO = new MiembroDAO();
    private final PlanDAO planDAO = new PlanDAO();

    @Override
    public void insertar(Membresia m) throws PersistenciaException
    {
        String sql = "INSERT INTO membresia (codigo, cod_miembro, cod_plan, fecha_inicio, fecha_fin, estado) VALUES (?, ?, ?, ?, ?, ?)";
        Connection conn = ConexionBD.getInstancia().getConexion();
        try(PreparedStatement ps = conn.prepareStatement(sql))
        {
            ps.setString(1, m.getCodigo());
            ps.setString(2, m.getMiembro().getCodigo());
            ps.setString(3, m.getPlan().getCodigo());
            ps.setDate(4, Date.valueOf(m.getFechaInicio()));
            ps.setDate(5, Date.valueOf(m.getFechaFin()));
            ps.setString(6, m.getEstado().name());
            ps.executeUpdate();
        }
        catch(SQLException e)
        {
            throw new PersistenciaException("Error al insertar membresía " + m.getCodigo() + ": " + e.getMessage(), e);
        }
    }

    @Override
    public void actualizar(Membresia m) throws PersistenciaException
    {
        String sql = "UPDATE membresia SET estado = ? WHERE codigo = ?";
        Connection conn = ConexionBD.getInstancia().getConexion();
        try(PreparedStatement ps = conn.prepareStatement(sql))
        {
            ps.setString(1, m.getEstado().name());
            ps.setString(2, m.getCodigo());
            ps.executeUpdate();
        }
        catch(SQLException e)
        {
            throw new PersistenciaException("Error al actualizar membresía " + m.getCodigo() + ": " + e.getMessage(), e);
        }
    }

    @Override
    public void eliminar(String codigo) throws PersistenciaException
    {
        Connection conn = ConexionBD.getInstancia().getConexion();
        try(PreparedStatement ps = conn.prepareStatement("DELETE FROM membresia WHERE codigo = ?"))
        {
            ps.setString(1, codigo);
            ps.executeUpdate();
        }
        catch(SQLException e)
        {
            throw new PersistenciaException("Error al eliminar membresía " + codigo + ": " + e.getMessage(), e);
        }
    }

    @Override
    public Membresia buscarPorId(String codigo) throws PersistenciaException
    {
        String sql = "SELECT codigo, cod_miembro, cod_plan, fecha_inicio, estado FROM membresia WHERE codigo = ?";
        Connection conn = ConexionBD.getInstancia().getConexion();
        try(PreparedStatement ps = conn.prepareStatement(sql))
        {
            ps.setString(1, codigo);
            try(ResultSet rs = ps.executeQuery())
            {
                return rs.next() ? mapear(rs) : null;
            }
        }
        catch(SQLException e)
        {
            throw new PersistenciaException("Error al buscar membresía " + codigo + ": " + e.getMessage(), e);
        }
    }

    @Override
    public ArrayList<Membresia> listarTodos() throws PersistenciaException
    {
        String sql = "SELECT codigo, cod_miembro, cod_plan, fecha_inicio, estado FROM membresia ORDER BY codigo";
        ArrayList<Membresia> lista = new ArrayList<>();
        Connection conn = ConexionBD.getInstancia().getConexion();
        try(PreparedStatement ps = conn.prepareStatement(sql);
            ResultSet rs = ps.executeQuery())
        {
            while(rs.next())
            {
                lista.add(mapear(rs));
            }
            return lista;
        }
        catch(SQLException e)
        {
            throw new PersistenciaException("Error al listar membresías: " + e.getMessage(), e);
        }
    }

    private Membresia mapear(ResultSet rs) throws SQLException, PersistenciaException
    {
        String codMembresia = rs.getString("codigo");
        Miembro miembro = miembroDAO.buscarPorId(rs.getString("cod_miembro"));
        Plan plan = planDAO.buscarPorId(rs.getString("cod_plan"));
        LocalDate inicio = rs.getDate("fecha_inicio").toLocalDate();
        EstadoMembresia estado = EstadoMembresia.valueOf(rs.getString("estado"));

        Membresia m = new Membresia(codMembresia, miembro, plan, inicio);
        if(estado == EstadoMembresia.CANCELADA) m.cancelar();
        else m.actualizarEstado(LocalDate.now());
        return m;
    }
}