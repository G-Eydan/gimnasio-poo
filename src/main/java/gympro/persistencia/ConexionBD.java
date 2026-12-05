package gympro.persistencia;

import gympro.excepciones.PersistenciaException;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

/**
 * Conexión Singleton a la base de datos mediante JDBC (HU-14).
 *
 * @author I3
 */
public class ConexionBD
{
    public static final String URL = "jdbc:sqlite:datos/gympro.db";
    public static final String USUARIO = "";
    public static final String CLAVE = "";

    private static ConexionBD instancia;
    private Connection conexion;

    private ConexionBD()
    {
    }

    public static synchronized ConexionBD getInstancia()
    {
        if(instancia == null)
        {
            instancia = new ConexionBD();
        }
        return instancia;
    }

    /**
     * Devuelve la conexión activa o la abre si está cerrada.
     */
    public synchronized Connection getConexion() throws PersistenciaException
    {
        try
        {
            if(conexion == null || conexion.isClosed())
            {
                if(URL.startsWith("jdbc:sqlite:"))
                {
                    Path carpeta = Paths.get("datos");
                    Files.createDirectories(carpeta);
                }
                conexion = USUARIO.isEmpty()
                        ? DriverManager.getConnection(URL)
                        : DriverManager.getConnection(URL, USUARIO, CLAVE);
                inicializarEsquema(conexion);
            }
            return conexion;
        }
        catch(Exception e)
        {
            throw new PersistenciaException("No se pudo conectar a la base de datos: " + e.getMessage(), e);
        }
    }

    private void inicializarEsquema(Connection conn) throws Exception
    {
        Path script = Paths.get("sql/gympro.sql");
        if(!Files.isRegularFile(script)) return;

        StringBuilder limpio = new StringBuilder();
        for(String linea : Files.readAllLines(script, java.nio.charset.StandardCharsets.UTF_8))
        {
            String rec = linea.trim();
            if(!rec.startsWith("--") && !rec.isEmpty())
            {
                limpio.append(linea).append('\n');
            }
        }

        try(java.sql.Statement st = conn.createStatement())
        {
            for(String sentencia : limpio.toString().split(";"))
            {
                String sql = sentencia.trim();
                if(!sql.isEmpty())
                {
                    st.execute(sql);
                }
            }
        }
    }

    public synchronized void cerrar() throws PersistenciaException
    {
        try
        {
            if(conexion != null && !conexion.isClosed())
            {
                conexion.close();
            }
        }
        catch(SQLException e)
        {
            throw new PersistenciaException("Error al cerrar la conexión de base de datos: " + e.getMessage(), e);
        }
    }
}