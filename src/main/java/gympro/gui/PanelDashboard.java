package gympro.gui;

import gympro.modelo.enums.EstadoInscripcion;
import gympro.modelo.membresia.Membresia;
import gympro.servicio.Gimnasio;
import gympro.servicio.ServicioReportes;

import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridLayout;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.TextStyle;
import java.util.LinkedHashMap;
import java.util.Locale;

/**
 * Pestaña «Dashboard» (HU-11): tarjetas con los números del día (miembros activos,
 * por vencer, vencidos, ingresos del mes y total de miembros), el gráfico de ingresos
 * del año, el de planes más solicitados y la lista de membresías que vencen pronto.
 * Se recalcula cada vez que se selecciona la pestaña ({@link Actualizable}).
 *
 * @author I2
 */
public final class PanelDashboard extends JPanel implements Actualizable
{
    private static final long serialVersionUID = 1L;
    private static final DateTimeFormatter FORMATO = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final Locale ES = Locale.forLanguageTag("es-PE");

    private final transient Gimnasio gimnasio;
    private final transient ServicioReportes reportes;

    private final Tarjeta tarjetaActivos = new Tarjeta("Miembros activos", EstadoCellRenderer.VERDE);
    private final Tarjeta tarjetaPorVencer = new Tarjeta("Por vencer (" + ServicioReportes.DIAS_POR_VENCER + " días)",
            EstadoCellRenderer.AMARILLO);
    private final Tarjeta tarjetaVencidos = new Tarjeta("Membresías vencidas", EstadoCellRenderer.ROJO);
    private final Tarjeta tarjetaIngresos = new Tarjeta("Ingresos del mes", new Color(205, 225, 245));
    private final Tarjeta tarjetaTotal = new Tarjeta("Miembros registrados", EstadoCellRenderer.GRIS);

    private final GraficoBarras graficoMeses = new GraficoBarras("Ingresos por mes", "S/ ");
    private final GraficoBarras graficoPlanes = new GraficoBarras("Planes más solicitados", "");
    private final DefaultTableModel modeloPorVencer = PanelReportes.modeloSoloLectura("Miembro", "Plan", "Vence", "Días");

    public PanelDashboard(Gimnasio gimnasio)
    {
        super(new BorderLayout(0, 10));
        this.gimnasio = gimnasio;
        this.reportes = new ServicioReportes(gimnasio);
        setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        JPanel tarjetas = new JPanel(new GridLayout(1, 5, 10, 0));
        tarjetas.add(tarjetaActivos);
        tarjetas.add(tarjetaPorVencer);
        tarjetas.add(tarjetaVencidos);
        tarjetas.add(tarjetaIngresos);
        tarjetas.add(tarjetaTotal);
        add(tarjetas, BorderLayout.NORTH);

        JPanel graficos = new JPanel(new GridLayout(1, 2, 10, 0));
        graficoMeses.setBorder(BorderFactory.createLineBorder(new Color(225, 225, 225)));
        graficoPlanes.setBorder(BorderFactory.createLineBorder(new Color(225, 225, 225)));
        graficos.add(graficoMeses);
        graficos.add(graficoPlanes);
        add(graficos, BorderLayout.CENTER);

        JTable tabla = new JTable(modeloPorVencer);
        tabla.setFillsViewportHeight(true);
        PanelReportes.alinearDerecha(tabla, 3);
        JScrollPane scroll = new JScrollPane(tabla);
        scroll.setPreferredSize(new Dimension(100, 150));
        scroll.setBorder(BorderFactory.createTitledBorder("Membresías que vencen en los próximos "
                + ServicioReportes.DIAS_POR_VENCER + " días"));
        add(scroll, BorderLayout.SOUTH);

        actualizar();
    }

    /** Recalcula tarjetas, gráficos y la lista de membresías por vencer con la fecha de hoy. */
    @Override
    public void actualizar()
    {
        LocalDate hoy = LocalDate.now();
        gimnasio.actualizarEstadosMembresias(hoy);

        tarjetaActivos.setValor(String.valueOf(reportes.contarMiembrosActivos(hoy)));
        tarjetaPorVencer.setValor(String.valueOf(reportes.contarPorVencer(hoy)));
        tarjetaVencidos.setValor(String.valueOf(reportes.contarPorEstado(EstadoInscripcion.VENCIDO, hoy)));
        tarjetaIngresos.setValor(String.format(Locale.US, "S/ %.2f", reportes.ingresosDelMes(hoy.getYear(), hoy.getMonthValue())));
        tarjetaIngresos.setTitulo("Ingresos de " + hoy.getMonth().getDisplayName(TextStyle.FULL, ES));
        tarjetaTotal.setValor(String.valueOf(gimnasio.listarMiembros().size()));

        graficoMeses.setTitulo("Ingresos por mes - " + hoy.getYear());
        graficoMeses.setDatos(ServicioReportes.MESES, reportes.ingresosPorMes(hoy.getYear()));

        LinkedHashMap<String, Integer> ranking = reportes.planesMasSolicitados();
        String[] nombres = ranking.keySet().toArray(new String[0]);
        double[] cantidades = new double[nombres.length];
        for(int i = 0; i < nombres.length; i++) cantidades[i] = ranking.get(nombres[i]);
        graficoPlanes.setDatos(nombres, cantidades);

        modeloPorVencer.setRowCount(0);
        for(Membresia m : gimnasio.getMembresiasProximasAVencer(ServicioReportes.DIAS_POR_VENCER, hoy))
        {
            modeloPorVencer.addRow(new Object[]{m.getMiembro().getNombreCompleto(), m.getPlan().getNombre(),
                    FORMATO.format(m.getFechaFin()), m.diasRestantes(hoy)});
        }
    }

    /** Tarjeta con un título pequeño y un número grande sobre un fondo de color. */
    private static final class Tarjeta extends JPanel
    {
        private static final long serialVersionUID = 1L;
        private final JLabel lblTitulo = new JLabel();
        private final JLabel lblValor = new JLabel("0");

        Tarjeta(String titulo, Color fondo)
        {
            super(new BorderLayout(0, 4));
            setBackground(fondo);
            setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(fondo.darker()),
                    BorderFactory.createEmptyBorder(10, 12, 10, 12)));
            lblTitulo.setText(titulo);
            lblTitulo.setForeground(new Color(70, 70, 70));
            lblValor.setFont(lblValor.getFont().deriveFont(Font.BOLD, 26f));
            lblValor.setForeground(new Color(35, 35, 35));
            add(lblTitulo, BorderLayout.NORTH);
            add(lblValor, BorderLayout.CENTER);
        }

        void setValor(String valor)
        {
            lblValor.setText(valor);
        }

        void setTitulo(String titulo)
        {
            lblTitulo.setText(titulo);
        }
    }
}
