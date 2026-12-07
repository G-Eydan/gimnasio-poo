package gympro.gui;

import gympro.excepciones.DatosInvalidosException;
import gympro.excepciones.PersistenciaException;
import gympro.modelo.persona.Miembro;
import gympro.modelo.persona.Usuario;
import gympro.persistencia.ArchivoTexto;
import gympro.persistencia.GestorDatos;
import gympro.servicio.Gimnasio;

import javax.swing.BorderFactory;
import javax.swing.JComponent;
import javax.swing.JFileChooser;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JMenu;
import javax.swing.JMenuBar;
import javax.swing.JMenuItem;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTabbedPane;
import javax.swing.JTextArea;
import javax.swing.KeyStroke;
import javax.swing.SwingConstants;
import javax.swing.Timer;
import javax.swing.filechooser.FileNameExtensionFilter;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.File;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;

/**
 * Ventana principal de GymPro (HG-01), con la estructura de la especificación
 * (sección 10.2) y solo los módulos que permite el rol del usuario.
 *
 * <ul>
 *   <li><b>NORTH</b>: {@link JMenuBar} con Archivo (importar y exportar CSV, guardar,
 *       respaldar y restaurar el .dat, ver {@code pagos.bin}), Base de datos (conectar,
 *       sincronizar, cargar, desconectar) y Ayuda, con mnemónicos (Alt + letra),
 *       Ctrl+S para guardar y Ctrl+Q para salir (HU-13, HU-14).</li>
 *   <li><b>CENTER</b>: {@link JTabbedPane} con una pestaña por módulo permitido: Miembros,
 *       Planes y Pagos, Entrenadores, Rutinas, Dashboard y Reportes (Sprint 4). Al cambiar de pestaña, el panel {@link Actualizable} recarga sus
 *       datos (un miembro registrado en «Miembros» aparece en «Rutinas» sin reiniciar).</li>
 *   <li><b>SOUTH</b>: barra de estado con el usuario y el rol, un área de mensajes
 *       ({@link #mostrarMensaje(String)}) y un reloj que actualiza un {@link Timer}
 *       cada segundo.</li>
 * </ul>
 *
 * <p>Las pestañas y menús que el rol no puede usar no se agregan
 * ({@link Usuario#puedeAcceder(String)}); por ejemplo, el entrenador no ve Reportes (CP-18).
 * Al cerrar la ventana (botón X o Archivo → Salir) un {@link WindowAdapter} pregunta si se
 * desean guardar los cambios (Sí / No / Cancelar) y se detienen los {@link Timer}.</p>
 *
 * @author I2
 */
public final class VentanaPrincipal extends JFrame
{
    private static final long serialVersionUID = 1L;
    private static final DateTimeFormatter FORMATO_RELOJ = DateTimeFormatter.ofPattern("dd/MM/yyyy  HH:mm:ss");
    private static final String MENSAJE_INICIAL = "Listo";
    /** Tiempo que un mensaje queda en la barra de estado antes de volver a «Listo». */
    private static final int DURACION_MENSAJE_MS = 5000;

    /** Pestañas en el orden de la especificación: título y módulo que exige. */
    private static final String[][] PESTANAS = {
            {"Dashboard", Usuario.MODULO_DASHBOARD},
            {"Miembros", Usuario.MODULO_MIEMBROS},
            {"Planes y Pagos", Usuario.MODULO_PLANES_PAGOS},
            {"Entrenadores", Usuario.MODULO_ENTRENADORES},
            {"Rutinas", Usuario.MODULO_RUTINAS},
            {"Reportes", Usuario.MODULO_REPORTES},
    };

    private final transient Gimnasio gimnasio;
    private final transient Usuario usuario;
    /** Dónde se guardan los datos: respaldo .dat y base de datos (HU-13, HU-14). */
    private final transient GestorDatos gestor;
    /** Qué hacer al cerrar sesión (por ejemplo, volver al login); {@code null} oculta la opción. */
    private final transient Runnable alCerrarSesion;
    private final JTabbedPane pestanas = new JTabbedPane();
    private final JLabel lblMensaje = new JLabel(MENSAJE_INICIAL);
    private final JLabel lblReloj = new JLabel();
    private final JLabel lblBaseDatos = new JLabel();
    private final Timer reloj = new Timer(1000, e -> actualizarReloj());
    private final Timer limpiarMensaje = new Timer(DURACION_MENSAJE_MS, e -> lblMensaje.setText(MENSAJE_INICIAL));

    /** Ventana sin la opción «Cerrar sesión». */
    public VentanaPrincipal(Gimnasio gimnasio, Usuario usuario)
    {
        this(gimnasio, usuario, null);
    }

    /**
     * @param alCerrarSesion se ejecuta después de cerrar la ventana con Archivo → Cerrar sesión
     *                       (por ejemplo, abrir de nuevo el login); {@code null} oculta la opción
     */
    public VentanaPrincipal(Gimnasio gimnasio, Usuario usuario, Runnable alCerrarSesion)
    {
        this(gimnasio, usuario, alCerrarSesion, new GestorDatos());
    }

    /**
     * @param gestor dónde se guardan y cargan los datos (respaldo .dat y base de datos)
     */
    public VentanaPrincipal(Gimnasio gimnasio, Usuario usuario, Runnable alCerrarSesion, GestorDatos gestor)
    {
        super(gimnasio.getNombre() + " - " + usuario.getUsername() + " (" + usuario.getRol() + ")");
        this.gimnasio = gimnasio;
        this.usuario = usuario;
        this.alCerrarSesion = alCerrarSesion;
        this.gestor = gestor;
        gestor.setAvisos(mensaje ->
        {
            mostrarMensaje(mensaje);
            actualizarEstadoBD();
        });

        setJMenuBar(crearMenu());
        crearPestanas();
        add(pestanas, BorderLayout.CENTER);
        add(crearBarraEstado(), BorderLayout.SOUTH);

        setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
        addWindowListener(new WindowAdapter()
        {
            @Override
            public void windowClosing(WindowEvent e)
            {
                confirmarSalida();
            }
        });
        setMinimumSize(new Dimension(900, 600));
        setSize(1180, 800);
        setLocationRelativeTo(null);
    }

    /** Títulos de las pestañas visibles (útil para pruebas). */
    public String[] getTitulosPestanas()
    {
        String[] titulos = new String[pestanas.getTabCount()];
        for (int i = 0; i < titulos.length; i++)
        {
            titulos[i] = pestanas.getTitleAt(i);
        }
        return titulos;
    }

    /**
     * Muestra un mensaje en la barra de estado (por ejemplo, «Miembro registrado»).
     * A los 5 segundos vuelve a «Listo». Los paneles lo usan para confirmar acciones
     * sin abrir un {@link JOptionPane}.
     */
    public void mostrarMensaje(String mensaje)
    {
        lblMensaje.setText(mensaje == null || mensaje.isBlank() ? MENSAJE_INICIAL : mensaje);
        limpiarMensaje.restart();
    }

    /** Detiene los {@link Timer} para que no sigan corriendo con la ventana cerrada. */
    @Override
    public void dispose()
    {
        reloj.stop();
        limpiarMensaje.stop();
        super.dispose();
    }

    // ------------------------------------------------------------------
    // Construcción
    // ------------------------------------------------------------------

    private JMenuBar crearMenu()
    {
        JMenuBar barra = new JMenuBar();

        JMenu archivo = new JMenu("Archivo");
        archivo.setMnemonic(KeyEvent.VK_A);
        if (usuario.puedeAcceder(Usuario.MODULO_ARCHIVO))
        {
            JMenuItem guardar = opcion("Guardar", KeyEvent.VK_G, e -> guardarTodo());
            guardar.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_S, InputEvent.CTRL_DOWN_MASK));
            archivo.add(guardar);
            archivo.addSeparator();
            archivo.add(opcion("Importar miembros (CSV)...", KeyEvent.VK_I, e -> importarCSV()));
            archivo.add(opcion("Exportar miembros (CSV)...", KeyEvent.VK_E, e -> exportarCSV()));
            archivo.addSeparator();
            archivo.add(opcion("Respaldar (.dat)", KeyEvent.VK_R, e -> respaldar()));
            archivo.add(opcion("Restaurar respaldo", KeyEvent.VK_T, e -> restaurar()));
            archivo.add(opcion("Ver pagos registrados (pagos.bin)", KeyEvent.VK_P, e -> verPagosBinarios()));
            archivo.addSeparator();
        }
        if (alCerrarSesion != null)
        {
            JMenuItem cerrarSesion = new JMenuItem("Cerrar sesión");
            cerrarSesion.setMnemonic(KeyEvent.VK_C);
            cerrarSesion.addActionListener(e ->
            {
                dispose();
                alCerrarSesion.run();
            });
            archivo.add(cerrarSesion);
        }
        JMenuItem salir = new JMenuItem("Salir");
        salir.setMnemonic(KeyEvent.VK_S);
        salir.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_Q, InputEvent.CTRL_DOWN_MASK));
        salir.addActionListener(e -> confirmarSalida());
        archivo.add(salir);
        barra.add(archivo);

        if (usuario.puedeAcceder(Usuario.MODULO_BASE_DATOS))
        {
            JMenu bd = new JMenu("Base de datos");
            bd.setMnemonic(KeyEvent.VK_B);
            bd.add(opcion("Conectar", KeyEvent.VK_C, e -> conectarBD()));
            bd.add(opcion("Sincronizar (guardar todo)", KeyEvent.VK_S, e -> sincronizarBD()));
            bd.add(opcion("Cargar desde la base de datos", KeyEvent.VK_A, e -> cargarDesdeBD()));
            bd.addSeparator();
            bd.add(opcion("Desconectar (modo sin conexión)", KeyEvent.VK_D, e ->
            {
                gestor.desconectar();
                actualizarEstadoBD();
                mostrarMensaje("Modo sin conexión: los datos se guardan en el respaldo .dat.");
            }));
            barra.add(bd);
        }

        JMenu ayuda = new JMenu("Ayuda");
        ayuda.setMnemonic(KeyEvent.VK_Y);
        JMenuItem acercaDe = new JMenuItem("Acerca de");
        acercaDe.addActionListener(e -> JOptionPane.showMessageDialog(this,
                gimnasio.getNombre() + " - Sistema de Administración de un Gimnasio\n"
                        + "Equipo: Los terrores del ArrayList\nUNSA 2026-B",
                "Acerca de", JOptionPane.INFORMATION_MESSAGE));
        ayuda.add(acercaDe);
        barra.add(ayuda);
        return barra;
    }

    private static JMenuItem opcion(String texto, int mnemonico, java.awt.event.ActionListener accion)
    {
        JMenuItem item = new JMenuItem(texto);
        item.setMnemonic(mnemonico);
        item.addActionListener(accion);
        return item;
    }

    /** Agrega solo las pestañas que el rol puede usar y recarga el panel al seleccionarlo. */
    private void crearPestanas()
    {
        for (String[] pestana : PESTANAS)
        {
            if (usuario.puedeAcceder(pestana[1]))
            {
                pestanas.addTab(pestana[0], crearPanel(pestana[0], pestana[1]));
            }
        }
        pestanas.addChangeListener(e ->
        {
            Component actual = pestanas.getSelectedComponent();
            if (actual instanceof Actualizable)
            {
                ((Actualizable) actual).actualizar();
            }
        });
    }

    /** Panel real de cada módulo; los que aún no existen muestran un aviso. */
    private JComponent crearPanel(String titulo, String modulo)
    {
        switch (modulo)
        {
            case Usuario.MODULO_MIEMBROS:
                return new PanelMiembros(gimnasio);
            case Usuario.MODULO_PLANES_PAGOS:
                return new PanelPlanesPagos(gimnasio);
            case Usuario.MODULO_ENTRENADORES:
                return new PanelEntrenadores(gimnasio);
            case Usuario.MODULO_RUTINAS:
                return new PanelRutinas(gimnasio);
            case Usuario.MODULO_REPORTES:
                return new PanelReportes(gimnasio);
            case Usuario.MODULO_DASHBOARD:
                return new PanelDashboard(gimnasio);
            default:
                return panelPendiente(titulo, "Sprint 4");
        }
    }

    private static JPanel panelPendiente(String titulo, String sprint)
    {
        JLabel aviso = new JLabel(titulo + ": disponible en el " + sprint, SwingConstants.CENTER);
        aviso.setForeground(Color.GRAY);
        JPanel panel = new JPanel(new BorderLayout());
        panel.add(aviso, BorderLayout.CENTER);
        return panel;
    }

    private JPanel crearBarraEstado()
    {
        JPanel barra = new JPanel(new BorderLayout(16, 0));
        barra.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, Color.LIGHT_GRAY),
                BorderFactory.createEmptyBorder(4, 8, 4, 8)));
        barra.add(new JLabel("Usuario: " + usuario.getUsername() + "   |   Rol: " + usuario.getRol()), BorderLayout.WEST);
        barra.add(lblMensaje, BorderLayout.CENTER);
        JPanel derecha = new JPanel(new BorderLayout(16, 0));
        derecha.setOpaque(false);
        derecha.add(lblBaseDatos, BorderLayout.WEST);
        derecha.add(lblReloj, BorderLayout.EAST);
        barra.add(derecha, BorderLayout.EAST);
        actualizarEstadoBD();

        limpiarMensaje.setRepeats(false);
        actualizarReloj();
        reloj.start();
        return barra;
    }

    private void actualizarReloj()
    {
        lblReloj.setText(LocalDateTime.now().format(FORMATO_RELOJ));
    }

    /**
     * Pregunta si se guardan los cambios antes de salir (HU-13): Sí guarda y sale, No sale
     * sin guardar y Cancelar vuelve a la ventana. Si no se pudo guardar, no se sale.
     */
    private void confirmarSalida()
    {
        int opcion = JOptionPane.showConfirmDialog(this,
                "¿Desea guardar los cambios antes de salir de " + gimnasio.getNombre() + "?",
                "Salir", JOptionPane.YES_NO_CANCEL_OPTION, JOptionPane.QUESTION_MESSAGE);
        if (opcion == JOptionPane.CANCEL_OPTION || opcion == JOptionPane.CLOSED_OPTION)
        {
            return;
        }
        if (opcion == JOptionPane.YES_OPTION && !guardarTodo())
        {
            return;
        }
        gestor.desconectar();
        dispose();
        System.exit(0);
    }

    // ------------------------------------------------------------------
    // Archivo (HU-13)
    // ------------------------------------------------------------------

    /** Guarda en el respaldo .dat y, si hay conexión, en la base de datos. */
    private boolean guardarTodo()
    {
        try
        {
            mostrarMensaje(gestor.guardarTodo(gimnasio));
            actualizarEstadoBD();
            return true;
        }
        catch (PersistenciaException e)
        {
            JOptionPane.showMessageDialog(this, e.getMessage(), "Guardar", JOptionPane.ERROR_MESSAGE);
            return false;
        }
    }

    /**
     * Importa miembros de un CSV. Las líneas con error (formato, DNI repetido…) se
     * listan al final y no detienen la importación.
     */
    private void importarCSV()
    {
        File archivo = elegirArchivo("Importar miembros", new File(ArchivoTexto.RUTA_MIEMBROS_POR_DEFECTO), false);
        if (archivo == null)
        {
            return;
        }
        ArrayList<String> errores = new ArrayList<>();
        int importados = 0;
        try
        {
            for (Miembro m : ArchivoTexto.importarMiembrosCSV(archivo.getPath(), errores))
            {
                try
                {
                    gimnasio.registrarMiembro(m);
                    importados++;
                }
                catch (DatosInvalidosException e)
                {
                    errores.add(m.getDni() + ": " + e.getMessage());
                }
            }
        }
        catch (PersistenciaException e)
        {
            JOptionPane.showMessageDialog(this, e.getMessage(), "Importar miembros", JOptionPane.ERROR_MESSAGE);
            return;
        }
        refrescarPestanas();
        String resumen = importados + " miembro(s) importado(s) de " + archivo.getName() + ".";
        if (errores.isEmpty())
        {
            mostrarMensaje(resumen);
            JOptionPane.showMessageDialog(this, resumen, "Importar miembros", JOptionPane.INFORMATION_MESSAGE);
        }
        else
        {
            mostrarTexto("Importar miembros", resumen + "\n" + errores.size()
                    + " línea(s) no se importaron:\n\n" + String.join("\n", errores));
        }
    }

    private void exportarCSV()
    {
        File archivo = elegirArchivo("Exportar miembros", new File(ArchivoTexto.RUTA_MIEMBROS_POR_DEFECTO), true);
        if (archivo == null)
        {
            return;
        }
        try
        {
            ArchivoTexto.exportarMiembrosCSV(gimnasio.listarMiembros(), archivo.getPath());
            mostrarMensaje(gimnasio.listarMiembros().size() + " miembros exportados a " + archivo.getPath());
        }
        catch (PersistenciaException e)
        {
            JOptionPane.showMessageDialog(this, e.getMessage(), "Exportar miembros", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void respaldar()
    {
        try
        {
            gestor.getRespaldo().guardar(gimnasio);
            mostrarMensaje("Respaldo guardado en " + gestor.getRespaldo().getRuta());
        }
        catch (PersistenciaException e)
        {
            JOptionPane.showMessageDialog(this, e.getMessage(), "Respaldar", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void restaurar()
    {
        if (!gestor.getRespaldo().existeRespaldo())
        {
            JOptionPane.showMessageDialog(this, "Todavía no existe el respaldo " + gestor.getRespaldo().getRuta() + ".",
                    "Restaurar respaldo", JOptionPane.WARNING_MESSAGE);
            return;
        }
        if (!confirmar("Restaurar respaldo", "Se reemplazarán los datos actuales por los del respaldo "
                + gestor.getRespaldo().getRuta() + ".\n¿Desea continuar?"))
        {
            return;
        }
        try
        {
            gimnasio.reemplazarDatos(gestor.getRespaldo().cargar());
            refrescarPestanas();
            mostrarMensaje("Respaldo restaurado: " + gimnasio.listarMiembros().size() + " miembros, "
                    + gimnasio.getPagos().size() + " pagos.");
        }
        catch (PersistenciaException e)
        {
            JOptionPane.showMessageDialog(this, e.getMessage(), "Restaurar respaldo", JOptionPane.ERROR_MESSAGE);
        }
    }

    /** Muestra los registros del archivo binario de pagos (DataInputStream). */
    private void verPagosBinarios()
    {
        try
        {
            ArrayList<String> registros = gestor.getArchivoPagos().leerPagos();
            File archivo = new File(gestor.getArchivoPagos().getRuta());
            String encabezado = registros.size() + " pago(s) en " + archivo.getPath()
                    + (archivo.isFile() ? " (" + archivo.length() + " bytes)" : "") + "\n\n";
            mostrarTexto("Pagos registrados", encabezado
                    + (registros.isEmpty() ? "Todavía no hay pagos registrados." : String.join("\n", registros)));
        }
        catch (PersistenciaException e)
        {
            JOptionPane.showMessageDialog(this, e.getMessage(), "Pagos registrados", JOptionPane.ERROR_MESSAGE);
        }
    }

    // ------------------------------------------------------------------
    // Base de datos (HU-14)
    // ------------------------------------------------------------------

    private void conectarBD()
    {
        if (gestor.conectar())
        {
            mostrarMensaje("Conectado a la base de datos.");
        }
        else
        {
            JOptionPane.showMessageDialog(this, "No se pudo conectar a la base de datos.\n" + gestor.getUltimoError()
                    + "\n\nSe sigue trabajando con el respaldo .dat.", "Base de datos", JOptionPane.WARNING_MESSAGE);
        }
        actualizarEstadoBD();
    }

    private void sincronizarBD()
    {
        try
        {
            gestor.sincronizarBD(gimnasio);
            mostrarMensaje("Base de datos sincronizada: " + gimnasio.listarMiembros().size() + " miembros, "
                    + gimnasio.getPagos().size() + " pagos.");
        }
        catch (PersistenciaException e)
        {
            JOptionPane.showMessageDialog(this, e.getMessage(), "Sincronizar", JOptionPane.ERROR_MESSAGE);
        }
        actualizarEstadoBD();
    }

    private void cargarDesdeBD()
    {
        if (!confirmar("Cargar desde la base de datos",
                "Se reemplazarán los datos actuales por los de la base de datos.\n¿Desea continuar?"))
        {
            return;
        }
        try
        {
            gimnasio.reemplazarDatos(gestor.cargarDesdeBD());
            refrescarPestanas();
            mostrarMensaje("Datos cargados desde la base de datos: " + gimnasio.listarMiembros().size()
                    + " miembros, " + gimnasio.getPagos().size() + " pagos.");
        }
        catch (PersistenciaException e)
        {
            JOptionPane.showMessageDialog(this, e.getMessage(), "Cargar desde la base de datos", JOptionPane.ERROR_MESSAGE);
        }
        actualizarEstadoBD();
    }

    private void actualizarEstadoBD()
    {
        if (gestor == null)
        {
            return;
        }
        boolean conectado = gestor.isConectado();
        lblBaseDatos.setText(conectado ? "BD: conectada" : "BD: sin conexión (.dat)");
        lblBaseDatos.setForeground(conectado ? new Color(0, 120, 50) : new Color(170, 90, 0));
    }

    // ------------------------------------------------------------------
    // Utilidades
    // ------------------------------------------------------------------

    /** Recarga todas las pestañas (después de importar, restaurar o cargar de la BD). */
    private void refrescarPestanas()
    {
        for (int i = 0; i < pestanas.getTabCount(); i++)
        {
            if (pestanas.getComponentAt(i) instanceof Actualizable panel)
            {
                panel.actualizar();
            }
        }
    }

    private boolean confirmar(String titulo, String mensaje)
    {
        return JOptionPane.showConfirmDialog(this, mensaje, titulo, JOptionPane.YES_NO_OPTION,
                JOptionPane.WARNING_MESSAGE) == JOptionPane.YES_OPTION;
    }

    /** @return el archivo elegido, o {@code null} si se canceló */
    private File elegirArchivo(String titulo, File sugerido, boolean guardar)
    {
        File carpeta = sugerido.getAbsoluteFile().getParentFile();
        if (carpeta != null)
        {
            carpeta.mkdirs();
        }
        JFileChooser selector = new JFileChooser(carpeta);
        selector.setDialogTitle(titulo);
        selector.setFileFilter(new FileNameExtensionFilter("Archivo CSV (*.csv)", "csv"));
        selector.setSelectedFile(sugerido.getAbsoluteFile());
        int resultado = guardar ? selector.showSaveDialog(this) : selector.showOpenDialog(this);
        if (resultado != JFileChooser.APPROVE_OPTION)
        {
            return null;
        }
        File archivo = selector.getSelectedFile();
        if (guardar && !archivo.getName().toLowerCase().endsWith(".csv"))
        {
            archivo = new File(archivo.getPath() + ".csv");
        }
        return archivo;
    }

    private void mostrarTexto(String titulo, String texto)
    {
        JTextArea area = new JTextArea(texto, 16, 64);
        area.setEditable(false);
        area.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));
        area.setCaretPosition(0);
        JOptionPane.showMessageDialog(this, new JScrollPane(area), titulo, JOptionPane.INFORMATION_MESSAGE);
    }
}
