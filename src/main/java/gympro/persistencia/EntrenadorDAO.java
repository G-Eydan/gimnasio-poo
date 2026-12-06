package gympro.persistencia;

import gympro.excepciones.DatosInvalidosException;
import gympro.excepciones.PersistenciaException;
import gympro.modelo.enums.DiaSemana;
import gympro.modelo.enums.Especialidad;
import gympro.modelo.enums.Turno;
import gympro.modelo.persona.Entrenador;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;

/**
 * DAO para {@code persona} + {@code entrenador} + especialidades + disponibilidad (HU-14).
 *
 * @author I3
 */
public class EntrenadorDAO implements DAO<Entrenador>
{
    @Override
    public void insertar(Entrenador ent) throws PersistenciaException
    {
        Connection conn = ConexionBD.getInstancia().getConexion();
        String sqlPersona = "INSERT OR REPLACE INTO persona (dni, nombres, apellidos, fecha_nac, telefono, email) VALUES (?, ?, ?, ?, ?, ?)";
        String sqlEnt = "INSERT INTO entrenador (codigo, dni, sueldo_base, turno) VALUES (?, ?, ?, ?)";

        try(PreparedStatement psP = conn.prepareStatement(sqlPersona);
            PreparedStatement psE = conn.prepareStatement(sqlEnt))
        {
            psP.setString(1, ent.getDni());
            psP.setString(2, ent.getNombres());
            psP.setString(3, ent.getApellidos());
            psP.setDate(4, ent.getFechaNacimiento() == null ? null : Date.valueOf(ent.getFechaNacimiento()));
            psP.setString(5, ent.getTelefono());
            psP.setString(6, ent.getEmail());
            psP.executeUpdate();

            psE.setString(1, ent.getCodigo());
            psE.setString(2, ent.getDni());
            psE.setDouble(3, ent.getSueldoBase());
            psE.setString(4, ent.getTurno().name());
            psE.executeUpdate();

            guardarEspecialidadesYDisponibilidad(conn, ent);
        }
        catch(SQLException e)
        {
            throw new PersistenciaException("Error al insertar entrenador " + ent.getCodigo() + ": " + e.getMessage(), e);
        }
    }

    @Override
    public void actualizar(Entrenador ent) throws PersistenciaException
    {
        Connection conn = ConexionBD.getInstancia().getConexion();
        String sqlPersona = "UPDATE persona SET nombres = ?, apellidos = ?, fecha_nac = ?, telefono = ?, email = ? WHERE dni = ?";
        String sqlEnt = "UPDATE entrenador SET sueldo_base = ?, turno = ? WHERE codigo = ?";

        try(PreparedStatement psP = conn.prepareStatement(sqlPersona);
            PreparedStatement psE = conn.prepareStatement(sqlEnt))
        {
            psP.setString(1, ent.getNombres());
            psP.setString(2, ent.getApellidos());
            psP.setDate(3, ent.getFechaNacimiento() == null ? null : Date.valueOf(ent.getFechaNacimiento()));
            psP.setString(4, ent.getTelefono());
            psP.setString(5, ent.getEmail());
            psP.setString(6, ent.getDni());
            psP.executeUpdate();

            psE.setDouble(1, ent.getSueldoBase());
            psE.setString(2, ent.getTurno().name());
            psE.setString(3, ent.getCodigo());
            psE.executeUpdate();

            try(PreparedStatement delEsp = conn.prepareStatement("DELETE FROM entrenador_especialidad WHERE cod_entrenador = ?");
                PreparedStatement delDisp = conn.prepareStatement("DELETE FROM entrenador_disponibilidad WHERE cod_entrenador = ?"))
            {
                delEsp.setString(1, ent.getCodigo());
                delEsp.executeUpdate();
                delDisp.setString(1, ent.getCodigo());
                delDisp.executeUpdate();
            }
            guardarEspecialidadesYDisponibilidad(conn, ent);
        }
        catch(SQLException e)
        {
            throw new PersistenciaException("Error al actualizar entrenador " + ent.getCodigo() + ": " + e.getMessage(), e);
        }
    }

    @Override
    public void eliminar(String codigo) throws PersistenciaException
    {
        Connection conn = ConexionBD.getInstancia().getConexion();
        try(PreparedStatement ps1 = conn.prepareStatement("DELETE FROM entrenador_especialidad WHERE cod_entrenador = ?");
            PreparedStatement ps2 = conn.prepareStatement("DELETE FROM entrenador_disponibilidad WHERE cod_entrenador = ?");
            PreparedStatement ps3 = conn.prepareStatement("DELETE FROM entrenador WHERE codigo = ?"))
        {
            ps1.setString(1, codigo);
            ps1.executeUpdate();
            ps2.setString(1, codigo);
            ps2.executeUpdate();
            ps3.setString(1, codigo);
            ps3.executeUpdate();
        }
        catch(SQLException e)
        {
            throw new PersistenciaException("Error al eliminar entrenador " + codigo + ": " + e.getMessage(), e);
        }
    }

    @Override
    public Entrenador buscarPorId(String codigo) throws PersistenciaException
    {
        String sql = "SELECT e.codigo, e.sueldo_base, e.turno, p.dni, p.nombres, p.apellidos, p.fecha_nac, p.telefono, p.email "
                     + "FROM entrenador e JOIN persona p ON e.dni = p.dni WHERE e.codigo = ?";
        Connection conn = ConexionBD.getInstancia().getConexion();
        try(PreparedStatement ps = conn.prepareStatement(sql))
        {
            ps.setString(1, codigo);
            try(ResultSet rs = ps.executeQuery())
            {
                if(!rs.next()) return null;
                Entrenador ent = mapear(rs);
                cargarEspecialidadesYDisponibilidad(conn, ent);
                return ent;
            }
        }
        catch(SQLException | DatosInvalidosException e)
        {
            throw new PersistenciaException("Error al buscar entrenador " + codigo + ": " + e.getMessage(), e);
        }
    }

    @Override
    public ArrayList<Entrenador> listarTodos() throws PersistenciaException
    {
        String sql = "SELECT e.codigo, e.sueldo_base, e.turno, p.dni, p.nombres, p.apellidos, p.fecha_nac, p.telefono, p.email "
                     + "FROM entrenador e JOIN persona p ON e.dni = p.dni ORDER BY e.codigo";
        ArrayList<Entrenador> lista = new ArrayList<>();
        Connection conn = ConexionBD.getInstancia().getConexion();
        try(PreparedStatement ps = conn.prepareStatement(sql);
            ResultSet rs = ps.executeQuery())
        {
            while(rs.next())
            {
                Entrenador ent = mapear(rs);
                cargarEspecialidadesYDisponibilidad(conn, ent);
                lista.add(ent);
            }
            return lista;
        }
        catch(SQLException | DatosInvalidosException e)
        {
            throw new PersistenciaException("Error al listar entrenadores: " + e.getMessage(), e);
        }
    }

    private void guardarEspecialidadesYDisponibilidad(Connection conn, Entrenador ent) throws SQLException
    {
        String sqlEsp = "INSERT INTO entrenador_especialidad (cod_entrenador, especialidad) VALUES (?, ?)";
        try(PreparedStatement ps = conn.prepareStatement(sqlEsp))
        {
            for(Especialidad esp : ent.getEspecialidades())
            {
                ps.setString(1, ent.getCodigo());
                ps.setString(2, esp.name());
                ps.addBatch();
            }
            ps.executeBatch();
        }

        String sqlDisp = "INSERT INTO entrenador_disponibilidad (cod_entrenador, dia_ordinal, turno_ordinal, disponible) VALUES (?, ?, ?, ?)";
        boolean[][] disp = ent.getDisponibilidad();
        try(PreparedStatement ps = conn.prepareStatement(sqlDisp))
        {
            for(int d = 0; d < disp.length; d++)
            {
                for(int t = 0; t < disp[d].length; t++)
                {
                    if(disp[d][t])
                    {
                        ps.setString(1, ent.getCodigo());
                        ps.setInt(2, d);
                        ps.setInt(3, t);
                        ps.setBoolean(4, true);
                        ps.addBatch();
                    }
                }
            }
            ps.executeBatch();
        }
    }

    private void cargarEspecialidadesYDisponibilidad(Connection conn, Entrenador ent) throws SQLException
    {
        try(PreparedStatement ps = conn.prepareStatement("SELECT especialidad FROM entrenador_especialidad WHERE cod_entrenador = ?"))
        {
            ps.setString(1, ent.getCodigo());
            try(ResultSet rs = ps.executeQuery())
            {
                while(rs.next())
                {
                    ent.agregarEspecialidad(Especialidad.valueOf(rs.getString("especialidad")));
                }
            }
        }

        DiaSemana[] dias = DiaSemana.values();
        Turno[] turnos = Turno.values();
        try(PreparedStatement ps = conn.prepareStatement("SELECT dia_ordinal, turno_ordinal, disponible FROM entrenador_disponibilidad WHERE cod_entrenador = ?"))
        {
            ps.setString(1, ent.getCodigo());
            try(ResultSet rs = ps.executeQuery())
            {
                while(rs.next())
                {
                    int d = rs.getInt("dia_ordinal");
                    int t = rs.getInt("turno_ordinal");
                    if(d >= 0 && d < dias.length && t >= 0 && t < turnos.length)
                    {
                        ent.setDisponible(dias[d], turnos[t], rs.getBoolean("disponible"));
                    }
                }
            }
        }
    }

    private Entrenador mapear(ResultSet rs) throws SQLException, DatosInvalidosException
    {
        Date sqlFecha = rs.getDate("fecha_nac");
        LocalDate fechaNac = (sqlFecha != null) ? sqlFecha.toLocalDate() : null;
        Entrenador ent = new Entrenador(
                rs.getString("dni"),
                rs.getString("nombres"),
                rs.getString("apellidos"),
                fechaNac,
                rs.getString("telefono"),
                rs.getString("email"),
                rs.getDouble("sueldo_base"),
                Turno.valueOf(rs.getString("turno"))
        );
        ent.restaurarCodigo(rs.getString("codigo"));
        return ent;
    }
}