package gympro.gui;

import gympro.excepciones.PersistenciaException;
import gympro.modelo.membresia.Pago;
import gympro.persistencia.ArchivoTexto;
import gympro.servicio.ServicioReportes;
import gympro.servicio.Gimnasio;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JSplitPane;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.SpinnerDateModel;
import javax.swing.SpinnerNumberModel;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.filechooser.FileNameExtensionFilter;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Window;
import java.io.File;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

/**
 * Pestaña «Reportes» del administrador (HU-10 y HU-11). Tiene tres secciones:
 * <ol>
 *   <li><b>Ingresos del periodo</b>: dos {@link JSpinner} de fecha, la tabla de pagos
 *       entre esas fechas y el total.</li>
 *   <li><b>Por mes y tipo de plan</b>: la matriz de 12 meses × 3 tipos de plan con
 *       totales y el gráfico de barras de los ingresos de cada mes.</li>
 *   <li><b>Planes más solicitados</b>: el ranking con porcentaje y su gráfico.</li>
 * </ol>
 * El botón «Exportar .txt» guarda el reporte con un {@link JFileChooser}.
 *
 * @author I2
 */
public final class PanelReportes extends JPanel implements Actualizable
{
    private static final long serialVersionUID = 1L;
    private static final DateTimeFormatter FORMATO = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter FORMATO_ARCHIVO = DateTimeFormatter.ofPattern("yyyyMMdd");

    private final transient Gimnasio gimnasio;
    private final transient ServicioReportes reportes;

    private final JSpinner spDesde = crearSpinnerFecha(LocalDate.now().withDayOfMonth(1));
    private final JSpinner spHasta = crearSpinnerFecha(LocalDate.now());
    private final JSpinner spAnio = new JSpinner(new SpinnerNumberModel(LocalDate.now().getYear(), 2000, 2100, 1));
    private final JLabel lblTotal = new JLabel();

    private final DefaultTableModel modeloPagos = modeloSoloLectura("Código", "Fecha", "Miembro", "Plan", "Método", "Total (S/)");
    private final DefaultTableModel modeloMatriz = modeloSoloLectura("Mes", "Mensual", "Trimestral", "Anual", "Total");
    private final DefaultTableModel modeloRanking = modeloSoloLectura("Puesto", "Plan", "Membresías", "Porcentaje");
    private final GraficoBarras graficoMeses = new GraficoBarras("Ingresos por mes", "S/ ");
    private final GraficoBarras graficoPlanes = new GraficoBarras("Planes más solicitados", "");

    public PanelReportes(Gimnasio gimnasio)
    {
        super(new BorderLayout(0, 8));
        this.gimnasio = gimnasio;
        this.reportes = new ServicioReportes(gimnasio);
        setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));

        JTabbedPane secciones = new JTabbedPane();
        secciones.addTab("Ingresos del periodo", crearSeccionPeriodo());
        secciones.addTab("Por mes y tipo de plan", crearSeccionMatriz());
        secciones.addTab("Planes más solicitados", crearSeccionPlanes());
        add(secciones, BorderLayout.CENTER);

        actualizar();
    }

    /** Vuelve a calcular las tres secciones con los datos actuales. */
    @Override
    public void actualizar()
    {
        consultarPeriodo(false);
        actualizarMatriz();
        actualizarRanking();
    }

    // ------------------------------------------------------------------
    // Secciones
    // ------------------------------------------------------------------

    private JPanel crearSeccionPeriodo()
    {
        JButton btnConsultar = new JButton("Consultar");
        btnConsultar.addActionListener(e -> consultarPeriodo(true));
        JButton btnMes = new JButton("Este mes");
        btnMes.addActionListener(e ->
        {
            spDesde.setValue(aDate(LocalDate.now().withDayOfMonth(1)));
            spHasta.setValue(aDate(LocalDate.now()));
            consultarPeriodo(true);
        });
        JButton btnExportar = new JButton("Exportar .txt");
        btnExportar.addActionListener(e -> exportar());

        JPanel filtros = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        filtros.add(new JLabel("Desde:"));
        filtros.add(spDesde);
        filtros.add(new JLabel("Hasta:"));
        filtros.add(spHasta);
        filtros.add(btnConsultar);
        filtros.add(btnMes);
        filtros.add(btnExportar);

        lblTotal.setFont(lblTotal.getFont().deriveFont(Font.BOLD, lblTotal.getFont().getSize2D() + 2));
        lblTotal.setHorizontalAlignment(SwingConstants.RIGHT);

        JTable tabla = new JTable(modeloPagos);
        tabla.setAutoCreateRowSorter(true);
        tabla.setFillsViewportHeight(true);
        alinearDerecha(tabla, 5);

        JPanel panel = new JPanel(new BorderLayout(0, 6));
        panel.setBorder(BorderFactory.createEmptyBorder(6, 6, 6, 6));
        panel.add(filtros, BorderLayout.NORTH);
        panel.add(new JScrollPane(tabla), BorderLayout.CENTER);
        panel.add(lblTotal, BorderLayout.SOUTH);
        return panel;
    }

    private JPanel crearSeccionMatriz()
    {
        spAnio.setEditor(new JSpinner.NumberEditor(spAnio, "#"));
        spAnio.addChangeListener(e -> actualizarMatriz());

        JPanel filtros = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        filtros.add(new JLabel("Año:"));
        filtros.add(spAnio);

        JTable tabla = new JTable(modeloMatriz);
        tabla.setFillsViewportHeight(true);
        for(int c = 1; c <= 4; c++) alinearDerecha(tabla, c);

        JSplitPane division = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, new JScrollPane(tabla), graficoMeses);
        division.setResizeWeight(0.42);
        division.setBorder(null);

        JPanel panel = new JPanel(new BorderLayout(0, 6));
        panel.setBorder(BorderFactory.createEmptyBorder(6, 6, 6, 6));
        panel.add(filtros, BorderLayout.NORTH);
        panel.add(division, BorderLayout.CENTER);
        return panel;
    }

    private JPanel crearSeccionPlanes()
    {
        JTable tabla = new JTable(modeloRanking);
        tabla.setFillsViewportHeight(true);
        alinearDerecha(tabla, 2);
        alinearDerecha(tabla, 3);

        JSplitPane division = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, new JScrollPane(tabla), graficoPlanes);
        division.setResizeWeight(0.42);
        division.setBorder(null);

        JPanel panel = new JPanel(new BorderLayout());
        panel.setBorder(BorderFactory.createEmptyBorder(6, 6, 6, 6));
        panel.add(division, BorderLayout.CENTER);
        return panel;
    }

    // ------------------------------------------------------------------
    // Datos
    // ------------------------------------------------------------------

    /** @param avisar si es true, un rango inválido se muestra en un diálogo */
    private void consultarPeriodo(boolean avisar)
    {
        LocalDate desde = aLocalDate(spDesde);
        LocalDate hasta = aLocalDate(spHasta);
        modeloPagos.setRowCount(0);
        try
        {
            ArrayList<Pago> pagos = reportes.pagosEntre(desde, hasta);
            double total = 0;
            for(Pago p : pagos)
            {
                modeloPagos.addRow(new Object[]{p.getCodigo(), FORMATO.format(p.getFecha()),
                        p.getMembresia().getMiembro().getNombreCompleto(), p.getMembresia().getPlan().getNombre(),
                        p.getMetodo().name(), String.format(Locale.US, "%.2f", p.getTotal())});
                total += p.getTotal();
            }
            lblTotal.setText(String.format(Locale.US, "%d pagos del %s al %s   ·   Total: S/ %.2f",
                    pagos.size(), FORMATO.format(desde), FORMATO.format(hasta), total));
        }
        catch(IllegalArgumentException e)
        {
            lblTotal.setText(e.getMessage());
            if(avisar) JOptionPane.showMessageDialog(this, e.getMessage(), "Reportes", JOptionPane.WARNING_MESSAGE);
        }
    }

    private void actualizarMatriz()
    {
        int anio = (Integer) spAnio.getValue();
        double[][] matriz = reportes.matrizIngresos(anio);
        modeloMatriz.setRowCount(0);
        double[] porMes = new double[12];
        for(int i = 0; i < 12; i++)
        {
            porMes[i] = ServicioReportes.totalFila(matriz[i]);
            modeloMatriz.addRow(new Object[]{ServicioReportes.MESES[i], dinero(matriz[i][0]), dinero(matriz[i][1]),
                    dinero(matriz[i][2]), dinero(porMes[i])});
        }
        double[] totales = ServicioReportes.totalesPorTipo(matriz);
        modeloMatriz.addRow(new Object[]{"TOTAL", dinero(totales[0]), dinero(totales[1]), dinero(totales[2]),
                dinero(ServicioReportes.totalFila(totales))});
        graficoMeses.setTitulo("Ingresos por mes - " + anio);
        graficoMeses.setDatos(ServicioReportes.MESES, porMes);
    }

    private void actualizarRanking()
    {
        LinkedHashMap<String, Integer> ranking = reportes.planesMasSolicitados();
        modeloRanking.setRowCount(0);
        String[] nombres = new String[ranking.size()];
        double[] cantidades = new double[ranking.size()];
        int i = 0;
        for(Map.Entry<String, Integer> e : ranking.entrySet())
        {
            modeloRanking.addRow(new Object[]{i + 1, e.getKey(), e.getValue(),
                    String.format(Locale.US, "%.1f %%", ServicioReportes.porcentaje(e.getValue(), ranking))});
            nombres[i] = e.getKey();
            cantidades[i] = e.getValue();
            i++;
        }
        graficoPlanes.setDatos(nombres, cantidades);
    }

    /** Guarda el reporte del periodo elegido en un .txt (carpeta {@code reportes/} por defecto). */
    private void exportar()
    {
        LocalDate desde = aLocalDate(spDesde);
        LocalDate hasta = aLocalDate(spHasta);
        String contenido;
        try
        {
            contenido = reportes.generarReporteIngresos(desde, hasta);
        }
        catch(IllegalArgumentException e)
        {
            JOptionPane.showMessageDialog(this, e.getMessage(), "Exportar reporte", JOptionPane.WARNING_MESSAGE);
            return;
        }

        File carpeta = new File("reportes");
        carpeta.mkdirs();
        JFileChooser selector = new JFileChooser(carpeta);
        selector.setFileFilter(new FileNameExtensionFilter("Archivo de texto (*.txt)", "txt"));
        selector.setSelectedFile(new File(carpeta, "reporte_ingresos_" + FORMATO_ARCHIVO.format(desde)
                + "_" + FORMATO_ARCHIVO.format(hasta) + ".txt"));
        if(selector.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) return;

        File archivo = selector.getSelectedFile();
        if(!archivo.getName().toLowerCase().endsWith(".txt")) archivo = new File(archivo.getPath() + ".txt");
        if(archivo.exists() && JOptionPane.showConfirmDialog(this, "El archivo " + archivo.getName()
                + " ya existe. ¿Desea reemplazarlo?", "Exportar reporte", JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION)
        {
            return;
        }
        try
        {
            ArchivoTexto.escribirTexto(contenido, archivo.getPath());
            avisar("Reporte exportado a " + archivo.getPath());
        }
        catch(PersistenciaException e)
        {
            JOptionPane.showMessageDialog(this, e.getMessage(), "Exportar reporte", JOptionPane.ERROR_MESSAGE);
        }
    }

    // ------------------------------------------------------------------
    // Utilidades
    // ------------------------------------------------------------------

    private void avisar(String mensaje)
    {
        Window ventana = SwingUtilities.getWindowAncestor(this);
        if(ventana instanceof VentanaPrincipal vp) vp.mostrarMensaje(mensaje);
        else JOptionPane.showMessageDialog(this, mensaje);
    }

    private static JSpinner crearSpinnerFecha(LocalDate inicial)
    {
        JSpinner sp = new JSpinner(new SpinnerDateModel(aDate(inicial), null, null, java.util.Calendar.DAY_OF_MONTH));
        sp.setEditor(new JSpinner.DateEditor(sp, "dd/MM/yyyy"));
        return sp;
    }

    private static Date aDate(LocalDate fecha)
    {
        return Date.from(fecha.atStartOfDay(ZoneId.systemDefault()).toInstant());
    }

    private static LocalDate aLocalDate(JSpinner sp)
    {
        return ((Date) sp.getValue()).toInstant().atZone(ZoneId.systemDefault()).toLocalDate();
    }

    private static String dinero(double valor)
    {
        return String.format(Locale.US, "%.2f", valor);
    }

    static DefaultTableModel modeloSoloLectura(String... columnas)
    {
        return new DefaultTableModel(columnas, 0)
        {
            private static final long serialVersionUID = 1L;

            @Override
            public boolean isCellEditable(int fila, int columna)
            {
                return false;
            }
        };
    }

    static void alinearDerecha(JTable tabla, int columna)
    {
        DefaultTableCellRenderer derecha = new DefaultTableCellRenderer();
        derecha.setHorizontalAlignment(SwingConstants.RIGHT);
        tabla.getColumnModel().getColumn(columna).setCellRenderer(derecha);
    }
}
