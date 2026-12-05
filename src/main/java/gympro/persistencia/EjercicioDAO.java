package gympro.persistencia;

import gympro.excepciones.PersistenciaException;
import gympro.modelo.entrenamiento.Ejercicio;
import gympro.modelo.enums.GrupoMuscular;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;

/**
 * DAO para la tabla {@code ejercicio} (HU-14).
 *
 * @author I3
 */
public class EjercicioDAO implements DAO<Ejercicio>
{
    @Override
    public void insertar(Ejercicio ej) throws PersistenciaException
    {
        String sql = "INSERT OR IGNORE INTO ejercicio (nombre, grupo_muscular) VALUES (?, ?)";
        Connection conn = ConexionBD.getInstancia().getConexion();
        try(PreparedStatement ps = conn.prepareStatement(sql))
        {
            ps.setString(1, ej.getNombre());
            ps.setString(2, ej.getGrupoMuscular().name());
            ps.executeUpdate();
        }
        catch(SQLException e)
        {
            throw new PersistenciaException("Error al insertar ejercicio " + ej.getNombre() + ": " + e.getMessage(), e);
        }
    }

    @Override
    public void actualizar(Ejercicio ej) throws PersistenciaException
    {
        String sql = "UPDATE ejercicio SET grupo_muscular = ? WHERE nombre = ?";
        Connection conn = ConexionBD.getInstancia().getConexion();
        try(PreparedStatement ps = conn.prepareStatement(sql))
        {
            ps.setString(1, ej.getGrupoMuscular().name());
            ps.setString(2, ej.getNombre());
            ps.executeUpdate();
        }
        catch(SQLException e)
        {
            throw new PersistenciaException("Error al actualizar ejercicio " + ej.getNombre() + ": " + e.getMessage(), e);
        }
    }

    @Override
    public void eliminar(String nombre) throws PersistenciaException
    {
        Connection conn = ConexionBD.getInstancia().getConexion();
        try(PreparedStatement ps = conn.prepareStatement("DELETE FROM ejercicio WHERE nombre = ?"))
        {
            ps.setString(1, nombre);
            ps.executeUpdate();
        }
        catch(SQLException e)
        {
            throw new PersistenciaException("Error al eliminar ejercicio " + nombre + ": " + e.getMessage(), e);
        }
    }

    @Override
    public Ejercicio buscarPorId(String nombre) throws PersistenciaException
    {
        String sql = "SELECT nombre, grupo_muscular FROM ejercicio WHERE nombre = ?";
        Connection conn = ConexionBD.getInstancia().getConexion();
        try(PreparedStatement ps = conn.prepareStatement(sql))
        {
            ps.setString(1, nombre);
            try(ResultSet rs = ps.executeQuery())
            {
                if(!rs.next()) return null;
                return new Ejercicio(rs.getString("nombre"), GrupoMuscular.valueOf(rs.getString("grupo_muscular")));
            }
        }
        catch(SQLException e)
        {
            throw new PersistenciaException("Error al buscar ejercicio " + nombre + ": " + e.getMessage(), e);
        }
    }

    @Override
    public ArrayList<Ejercicio> listarTodos() throws PersistenciaException
    {
        String sql = "SELECT nombre, grupo_muscular FROM ejercicio ORDER BY nombre";
        ArrayList<Ejercicio> lista = new ArrayList<>();
        Connection conn = ConexionBD.getInstancia().getConexion();
        try(PreparedStatement ps = conn.prepareStatement(sql);
            ResultSet rs = ps.executeQuery())
        {
            while(rs.next())
            {
                lista.add(new Ejercicio(rs.getString("nombre"), GrupoMuscular.valueOf(rs.getString("grupo_muscular"))));
            }
            return lista;
        }
        catch(SQLException e)
        {
            throw new PersistenciaException("Error al listar ejercicios: " + e.getMessage(), e);
        }
    }
}