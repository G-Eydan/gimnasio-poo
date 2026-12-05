package gympro.persistencia;

import gympro.excepciones.PersistenciaException;
import gympro.modelo.enums.MetodoPago;
import gympro.modelo.membresia.Membresia;
import gympro.modelo.membresia.Pago;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;

/**
 * DAO para la tabla {@code pago} (HU-14).
 *
 * @author I3
 */
public class PagoDAO implements DAO<Pago>
{
    private final MembresiaDAO membresiaDAO = new MembresiaDAO();

    @Override
    public void insertar(Pago p) throws PersistenciaException
    {
        String sql = "INSERT INTO pago (codigo, cod_membresia, fecha, monto_plan, descuento, matricula, recargo, total, metodo) "
                     + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)";
        Connection conn = ConexionBD.getInstancia().getConexion();
        try(PreparedStatement ps = conn.prepareStatement(sql))
        {
            ps.setString(1, p.getCodigo());
            ps.setString(2, p.getMembresia().getCodigo());
            ps.setDate(3, Date.valueOf(p.getFecha()));
            ps.setDouble(4, p.getMontoPlan());
            ps.setDouble(5, p.getDescuento());
            ps.setDouble(6, p.getMatricula());
            ps.setDouble(7, p.getRecargo());
            ps.setDouble(8, p.getTotal());
            ps.setString(9, p.getMetodo().name());
            ps.executeUpdate();
        }
        catch(SQLException e)
        {
            throw new PersistenciaException("Error al insertar pago " + p.getCodigo() + ": " + e.getMessage(), e);
        }
    }

    @Override
    public void actualizar(Pago p) throws PersistenciaException
    {
        String sql = "UPDATE pago SET metodo = ?, fecha = ? WHERE codigo = ?";
        Connection conn = ConexionBD.getInstancia().getConexion();
        try(PreparedStatement ps = conn.prepareStatement(sql))
        {
            ps.setString(1, p.getMetodo().name());
            ps.setDate(2, Date.valueOf(p.getFecha()));
            ps.setString(3, p.getCodigo());
            ps.executeUpdate();
        }
        catch(SQLException e)
        {
            throw new PersistenciaException("Error al actualizar pago " + p.getCodigo() + ": " + e.getMessage(), e);
        }
    }

    @Override
    public void eliminar(String codigo) throws PersistenciaException
    {
        Connection conn = ConexionBD.getInstancia().getConexion();
        try(PreparedStatement ps = conn.prepareStatement("DELETE FROM pago WHERE codigo = ?"))
        {
            ps.setString(1, codigo);
            ps.executeUpdate();
        }
        catch(SQLException e)
        {
            throw new PersistenciaException("Error al eliminar pago " + codigo + ": " + e.getMessage(), e);
        }
    }

    @Override
    public Pago buscarPorId(String codigo) throws PersistenciaException
    {
        String sql = "SELECT codigo, cod_membresia, fecha, matricula, metodo FROM pago WHERE codigo = ?";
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
            throw new PersistenciaException("Error al buscar pago " + codigo + ": " + e.getMessage(), e);
        }
    }

    @Override
    public ArrayList<Pago> listarTodos() throws PersistenciaException
    {
        String sql = "SELECT codigo, cod_membresia, fecha, matricula, metodo FROM pago ORDER BY codigo";
        ArrayList<Pago> lista = new ArrayList<>();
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
            throw new PersistenciaException("Error al listar pagos: " + e.getMessage(), e);
        }
    }

    private Pago mapear(ResultSet rs) throws SQLException, PersistenciaException
    {
        String codigo = rs.getString("codigo");
        Membresia membresia = membresiaDAO.buscarPorId(rs.getString("cod_membresia"));
        LocalDate fecha = rs.getDate("fecha").toLocalDate();
        boolean primeraVez = rs.getDouble("matricula") > 0;
        MetodoPago metodo = MetodoPago.valueOf(rs.getString("metodo"));
        return new Pago(codigo, membresia, metodo, primeraVez, fecha);
    }
}