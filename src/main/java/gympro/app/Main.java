package gympro.app;

import gympro.excepciones.DatosInvalidosException;
import gympro.gui.VentanaLogin;
import gympro.gui.VentanaPrincipal;
import gympro.modelo.enums.Rol;
import gympro.modelo.persona.Usuario;
import gympro.persistencia.GestorDatos;
import gympro.servicio.Gimnasio;

import javax.swing.SwingUtilities;

/**
 * Punto de entrada de GymPro. Abre la ventana de login (HU-12) y, al ingresar, la
 * ventana principal con los módulos que permite el rol. Desde el Sprint 3 todo se usa
 * desde la GUI (decisión D3): el menú de consola ({@link MenuConsola}) ya no se abre en
 * paralelo, aunque la clase se conserva.
 *
 * <p>Desde el Sprint 4 los datos se cargan al iniciar con {@link GestorDatos}: de la base de
 * datos SQLite si responde y tiene datos, si no del respaldo {@code respaldo_gympro.dat}
 * (modo sin conexión). Cada pago nuevo se avisa al gestor, que lo agrega a
 * {@code pagos.bin}, genera su comprobante y lo guarda en la BD.</p>
 *
 * @author I2
 */
public class Main
{
    public static void main(String[] args) throws DatosInvalidosException
    {
        GestorDatos gestor = new GestorDatos();
        Gimnasio gimnasio = gestor.cargarAlIniciar();
        DatosPrueba.cargar(gimnasio);
        registrarUsuariosDePrueba(gimnasio);
        gimnasio.setOyentePagos(gestor::registrarPago);

        SwingUtilities.invokeLater(() -> abrirLogin(gimnasio, gestor));
    }

    /** Muestra el login; al ingresar abre la ventana principal, y al cerrar sesión vuelve aquí. */
    private static void abrirLogin(Gimnasio gimnasio, GestorDatos gestor)
    {
        new VentanaLogin(gimnasio, usuario ->
        {
            String origen = gestor.getUltimoAviso();
            VentanaPrincipal ventana = new VentanaPrincipal(gimnasio, usuario, () -> abrirLogin(gimnasio, gestor), gestor);
            ventana.setVisible(true);
            ventana.mostrarMensaje(origen);
        }).setVisible(true);
    }

    /** Los 3 usuarios de prueba de HU-12, uno por rol (si el respaldo cargado ya los trae, no se repiten). */
    private static void registrarUsuariosDePrueba(Gimnasio gimnasio) throws DatosInvalidosException
    {
        String[][] usuarios = {{"admin", "admin123"}, {"recepcion", "recepcion123"}, {"entrenador", "entrenador123"}};
        Rol[] roles = {Rol.ADMINISTRADOR, Rol.RECEPCIONISTA, Rol.ENTRENADOR};
        for(int i = 0; i < usuarios.length; i++)
        {
            boolean existe = false;
            for(Usuario u : gimnasio.getUsuarios())
            {
                if(u.getUsername().equalsIgnoreCase(usuarios[i][0])) existe = true;
            }
            if(!existe) gimnasio.registrarUsuario(new Usuario(usuarios[i][0], usuarios[i][1], roles[i]));
        }
    }
}
