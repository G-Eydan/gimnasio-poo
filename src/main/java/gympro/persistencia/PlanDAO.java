package gympro.persistencia;

import gympro.excepciones.DatosInvalidosException;
import gympro.excepciones.PersistenciaException;
import gympro.modelo.membresia.Plan;
import gympro.modelo.membresia.PlanAnual;
import gympro.modelo.membresia.PlanMensual;
import gympro.modelo.membresia.PlanTrimestral;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;

/**
 * DAO para la tabla {@code plan} (HU-14).
 *
 * @author I3
 */
public class PlanDAO implements DAO<Plan>
{
    @Override
    public void insertar(Plan p) throws PersistenciaException
    {
        String sql = "INSERT INTO plan (codigo, nombre, tipo, precio_mensual, descripcion, activo) VALUES (?, ?, ?, ?, ?, ?)";
        Connection conn = ConexionBD.getInstancia().getConexion();
        try(PreparedStatement ps = conn.prepareStatement(sql))
        {
            ps.setString(1, p.getCodigo());
            ps.setString(2, p.getNombre());
            ps.setString(3, p.getTipo());
            ps.setDouble(4, p.getPrecioMensual());
            ps.setString(5, p.getDescripcion());
            ps.setBoolean(6, p.isActivo());
            ps.executeUpdate();
        }
        catch(SQLException e)
        {
            throw new PersistenciaException("Error al insertar plan " + p.getCodigo() + ": " + e.getMessage(), e);
        }
    }

    @Override
    public void actualizar(Plan p) throws PersistenciaException
    {
        String sql = "UPDATE plan SET nombre = ?, tipo = ?, precio_mensual = ?, descripcion = ?, activo = ? WHERE codigo = ?";
        Connection conn = ConexionBD.getInstancia().getConexion();
        try(PreparedStatement ps = conn.prepareStatement(sql))
        {
            ps.setString(1, p.getNombre());
            ps.setString(2, p.getTipo());
            ps.setDouble(3, p.getPrecioMensual());
            ps.setString(4, p.getDescripcion());
            ps.setBoolean(5, p.isActivo());
            ps.setString(6, p.getCodigo());
            ps.executeUpdate();
        }
        catch(SQLException e)
        {
            throw new PersistenciaException("Error al actualizar plan " + p.getCodigo() + ": " + e.getMessage(), e);
        }
    }

    @Override
    public void eliminar(String codigo) throws PersistenciaException
    {
        String sql = "DELETE FROM plan WHERE codigo = ?";
        Connection conn = ConexionBD.getInstancia().getConexion();
        try(PreparedStatement ps = conn.prepareStatement(sql))
        {
            ps.setString(1, codigo);
            ps.executeUpdate();
        }
        catch(SQLException e)
        {
            throw new PersistenciaException("Error al eliminar plan " + codigo + ": " + e.getMessage(), e);
        }
    }

    @Override
    public Plan buscarPorId(String codigo) throws PersistenciaException
    {
        String sql = "SELECT codigo, nombre, tipo, precio_mensual, descripcion, activo FROM plan WHERE codigo = ?";
        Connection conn = ConexionBD.getInstancia().getConexion();
        try(PreparedStatement ps = conn.prepareStatement(sql))
        {
            ps.setString(1, codigo);
            try(ResultSet rs = ps.executeQuery())
            {
                return rs.next() ? mapear(rs) : null;
            }
        }
        catch(SQLException | DatosInvalidosException e)
        {
            throw new PersistenciaException("Error al buscar plan " + codigo + ": " + e.getMessage(), e);
        }
    }

    @Override
    public ArrayList<Plan> listarTodos() throws PersistenciaException
    {
        String sql = "SELECT codigo, nombre, tipo, precio_mensual, descripcion, activo FROM plan ORDER BY codigo";
        ArrayList<Plan> lista = new ArrayList<>();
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
        catch(SQLException | DatosInvalidosException e)
        {
            throw new PersistenciaException("Error al listar planes: " + e.getMessage(), e);
        }
    }

    private Plan mapear(ResultSet rs) throws SQLException, DatosInvalidosException
    {
        String codigo = rs.getString("codigo");
        String nombre = rs.getString("nombre");
        String tipo = rs.getString("tipo");
        double precio = rs.getDouble("precio_mensual");
        String desc = rs.getString("descripcion");

        Plan plan = switch(tipo)
        {
            case "MENSUAL" -> new PlanMensual(codigo, nombre, precio, desc);
            case "TRIMESTRAL" -> new PlanTrimestral(codigo, nombre, precio, desc);
            case "ANUAL" -> new PlanAnual(codigo, nombre, precio, desc);
            default -> throw new DatosInvalidosException("Tipo de plan desconocido en BD: " + tipo);
        };
        plan.setActivo(rs.getBoolean("activo"));
        return plan;
    }
}