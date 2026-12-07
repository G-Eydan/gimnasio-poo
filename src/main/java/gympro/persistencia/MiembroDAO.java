package gympro.persistencia;

import gympro.excepciones.DatosInvalidosException;
import gympro.excepciones.PersistenciaException;
import gympro.modelo.persona.Miembro;
import gympro.modelo.persona.MiembroCorporativo;
import gympro.modelo.persona.MiembroEstudiante;
import gympro.modelo.persona.MiembroRegular;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;

/**
 * DAO para {@code persona} + {@code miembro} (HU-14).
 *
 * @author I3
 */
public class MiembroDAO implements DAO<Miembro>
{
    @Override
    public void insertar(Miembro m) throws PersistenciaException
    {
        Connection conn = ConexionBD.getInstancia().getConexion();
        String sqlPersona = "INSERT OR REPLACE INTO persona (dni, nombres, apellidos, fecha_nac, telefono, email) VALUES (?, ?, ?, ?, ?, ?)";
        String sqlMiembro = "INSERT INTO miembro (codigo, dni, tipo, activo, peso, altura, universidad, cod_universitario, empresa, ruc, cod_entrenador) "
                            + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";

        try(PreparedStatement psP = conn.prepareStatement(sqlPersona);
            PreparedStatement psM = conn.prepareStatement(sqlMiembro))
        {
            psP.setString(1, m.getDni());
            psP.setString(2, m.getNombres());
            psP.setString(3, m.getApellidos());
            psP.setDate(4, m.getFechaNacimiento() == null ? null : Date.valueOf(m.getFechaNacimiento()));
            psP.setString(5, m.getTelefono());
            psP.setString(6, m.getEmail());
            psP.executeUpdate();

            psM.setString(1, m.getCodigo());
            psM.setString(2, m.getDni());
            psM.setString(3, m.getTipo());
            psM.setBoolean(4, m.isActivo());
            psM.setDouble(5, m.getPeso());
            psM.setDouble(6, m.getAltura());
            llenarEspecificos(psM, m, 7);
            psM.setString(11, m.getEntrenador() == null ? null : m.getEntrenador().getCodigo());
            psM.executeUpdate();
        }
        catch(SQLException e)
        {
            throw new PersistenciaException("Error al insertar miembro " + m.getDni() + ": " + e.getMessage(), e);
        }
    }

    @Override
    public void actualizar(Miembro m) throws PersistenciaException
    {
        Connection conn = ConexionBD.getInstancia().getConexion();
        String sqlPersona = "UPDATE persona SET nombres = ?, apellidos = ?, fecha_nac = ?, telefono = ?, email = ? WHERE dni = ?";
        String sqlMiembro = "UPDATE miembro SET tipo = ?, activo = ?, peso = ?, altura = ?, universidad = ?, cod_universitario = ?, "
                            + "empresa = ?, ruc = ?, cod_entrenador = ? WHERE dni = ?";

        try(PreparedStatement psP = conn.prepareStatement(sqlPersona);
            PreparedStatement psM = conn.prepareStatement(sqlMiembro))
        {
            psP.setString(1, m.getNombres());
            psP.setString(2, m.getApellidos());
            psP.setDate(3, m.getFechaNacimiento() == null ? null : Date.valueOf(m.getFechaNacimiento()));
            psP.setString(4, m.getTelefono());
            psP.setString(5, m.getEmail());
            psP.setString(6, m.getDni());
            psP.executeUpdate();

            psM.setString(1, m.getTipo());
            psM.setBoolean(2, m.isActivo());
            psM.setDouble(3, m.getPeso());
            psM.setDouble(4, m.getAltura());
            llenarEspecificos(psM, m, 5);
            psM.setString(9, m.getEntrenador() == null ? null : m.getEntrenador().getCodigo());
            psM.setString(10, m.getDni());
            psM.executeUpdate();
        }
        catch(SQLException e)
        {
            throw new PersistenciaException("Error al actualizar miembro " + m.getDni() + ": " + e.getMessage(), e);
        }
    }

    @Override
    public void eliminar(String dni) throws PersistenciaException
    {
        Connection conn = ConexionBD.getInstancia().getConexion();
        try(PreparedStatement ps = conn.prepareStatement("UPDATE miembro SET activo = 0 WHERE dni = ?"))
        {
            ps.setString(1, dni);
            ps.executeUpdate();
        }
        catch(SQLException e)
        {
            throw new PersistenciaException("Error al dar de baja miembro " + dni + ": " + e.getMessage(), e);
        }
    }

    @Override
    public Miembro buscarPorId(String dni) throws PersistenciaException
    {
        String sql = "SELECT m.codigo, m.tipo, m.activo, m.peso, m.altura, m.universidad, m.cod_universitario, m.empresa, m.ruc, "
                     + "p.dni, p.nombres, p.apellidos, p.fecha_nac, p.telefono, p.email "
                     + "FROM miembro m JOIN persona p ON m.dni = p.dni WHERE p.dni = ? OR m.codigo = ?";
        Connection conn = ConexionBD.getInstancia().getConexion();
        try(PreparedStatement ps = conn.prepareStatement(sql))
        {
            ps.setString(1, dni);
            ps.setString(2, dni);
            try(ResultSet rs = ps.executeQuery())
            {
                return rs.next() ? mapear(rs) : null;
            }
        }
        catch(SQLException | DatosInvalidosException e)
        {
            throw new PersistenciaException("Error al buscar miembro " + dni + ": " + e.getMessage(), e);
        }
    }

    @Override
    public ArrayList<Miembro> listarTodos() throws PersistenciaException
    {
        String sql = "SELECT m.codigo, m.tipo, m.activo, m.peso, m.altura, m.universidad, m.cod_universitario, m.empresa, m.ruc, "
                     + "p.dni, p.nombres, p.apellidos, p.fecha_nac, p.telefono, p.email "
                     + "FROM miembro m JOIN persona p ON m.dni = p.dni ORDER BY m.codigo";
        ArrayList<Miembro> lista = new ArrayList<>();
        Connection conn = ConexionBD.getInstancia().getConexion();
        try(PreparedStatement ps = conn.prepareStatement(sql);
            ResultSet rs = ps.executeQuery())
        {
            while(rs.next())
            {
                lista.add(mapear(rs));
            }
            Miembro.sincronizarContador(lista);
            return lista;
        }
        catch(SQLException | DatosInvalidosException e)
        {
            throw new PersistenciaException("Error al listar miembros: " + e.getMessage(), e);
        }
    }

    private void llenarEspecificos(PreparedStatement psM, Miembro m, int indiceInicio) throws SQLException
    {
        psM.setString(indiceInicio, (m instanceof MiembroEstudiante est) ? est.getUniversidad() : null);
        psM.setString(indiceInicio + 1, (m instanceof MiembroEstudiante est) ? est.getCodigoUniversitario() : null);
        psM.setString(indiceInicio + 2, (m instanceof MiembroCorporativo corp) ? corp.getEmpresa() : null);
        psM.setString(indiceInicio + 3, (m instanceof MiembroCorporativo corp) ? corp.getRuc() : null);
    }

    private Miembro mapear(ResultSet rs) throws SQLException, DatosInvalidosException
    {
        String tipo = rs.getString("tipo");
        String dni = rs.getString("dni");
        String nombres = rs.getString("nombres");
        String apellidos = rs.getString("apellidos");
        Date sqlFecha = rs.getDate("fecha_nac");
        LocalDate fechaNac = (sqlFecha != null) ? sqlFecha.toLocalDate() : null;
        String tel = rs.getString("telefono");
        String email = rs.getString("email");

        Miembro m = switch(tipo)
        {
            case "REGULAR" -> new MiembroRegular(dni, nombres, apellidos, fechaNac, tel, email);
            case "ESTUDIANTE" -> new MiembroEstudiante(dni, nombres, apellidos, fechaNac, tel, email,
                    rs.getString("universidad"), rs.getString("cod_universitario"));
            case "CORPORATIVO" -> new MiembroCorporativo(dni, nombres, apellidos, fechaNac, tel, email,
                    rs.getString("empresa"), rs.getString("ruc"));
            default -> throw new DatosInvalidosException("Tipo de miembro inválido en BD: " + tipo);
        };
        m.restaurarCodigo(rs.getString("codigo"));
        m.setActivo(rs.getBoolean("activo"));
        m.setPeso(rs.getDouble("peso"));
        m.setAltura(rs.getDouble("altura"));
        return m;
    }
}