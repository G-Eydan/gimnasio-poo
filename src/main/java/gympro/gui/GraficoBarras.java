package gympro.gui;

import javax.swing.JPanel;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.util.Locale;

/**
 * Gráfico de barras verticales dibujado a mano con {@link #paintComponent(Graphics)}
 * (HU-10 y HU-11), sin librerías externas. Muestra un título, líneas guía horizontales,
 * una barra por dato con su valor encima y la etiqueta debajo.
 *
 * <p>Uso: {@code grafico.setDatos(etiquetas, valores)}; el panel se repinta solo.</p>
 *
 * @author I2
 */
public final class GraficoBarras extends JPanel
{
    private static final long serialVersionUID = 1L;

    private static final Color COLOR_BARRA = new Color(42, 120, 200);
    private static final Color COLOR_GUIA = new Color(228, 228, 228);
    private static final Color COLOR_EJE = new Color(150, 150, 150);
    private static final Color COLOR_TEXTO = new Color(60, 60, 60);
    private static final Color COLOR_SUAVE = new Color(110, 110, 110);
    private static final int MARGEN_IZQ = 64;
    private static final int MARGEN_DER = 16;
    private static final int MARGEN_SUP = 40;
    private static final int MARGEN_INF = 34;
    private static final int LINEAS_GUIA = 4;

    private String titulo;
    private String prefijoValor;
    private String[] etiquetas = new String[0];
    private double[] valores = new double[0];

    /**
     * @param titulo       texto que se dibuja arriba del gráfico
     * @param prefijoValor texto antes de cada valor (por ejemplo "S/ "); vacío para cantidades
     */
    public GraficoBarras(String titulo, String prefijoValor)
    {
        this.titulo = titulo == null ? "" : titulo;
        this.prefijoValor = prefijoValor == null ? "" : prefijoValor;
        setBackground(Color.WHITE);
        setPreferredSize(new Dimension(420, 260));
    }

    /**
     * Cambia los datos y repinta.
     *
     * @throws IllegalArgumentException si los arreglos son nulos o de distinto tamaño
     */
    public void setDatos(String[] etiquetas, double[] valores)
    {
        if(etiquetas == null || valores == null || etiquetas.length != valores.length)
            throw new IllegalArgumentException("Las etiquetas y los valores deben tener el mismo tamaño");
        this.etiquetas = etiquetas.clone();
        this.valores = valores.clone();
        repaint();
    }

    public void setTitulo(String titulo)
    {
        this.titulo = titulo == null ? "" : titulo;
        repaint();
    }

    public String getTitulo()
    {
        return titulo;
    }

    @Override
    protected void paintComponent(Graphics g)
    {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        int ancho = getWidth();
        int alto = getHeight();
        Font base = getFont();

        g2.setFont(base.deriveFont(Font.BOLD, base.getSize2D() + 1));
        g2.setColor(COLOR_TEXTO);
        g2.drawString(titulo, 12, 22);

        int x0 = MARGEN_IZQ;
        int y0 = alto - MARGEN_INF;
        int anchoArea = ancho - MARGEN_IZQ - MARGEN_DER;
        int altoArea = y0 - MARGEN_SUP;
        if(anchoArea <= 20 || altoArea <= 20)
        {
            g2.dispose();
            return;
        }

        double maximo = 0;
        for(double v : valores) maximo = Math.max(maximo, v);

        g2.setFont(base.deriveFont(base.getSize2D() - 1));
        FontMetrics fm = g2.getFontMetrics();

        if(valores.length == 0 || maximo <= 0)
        {
            g2.setColor(COLOR_SUAVE);
            String vacio = "Sin datos para mostrar";
            g2.drawString(vacio, x0 + (anchoArea - fm.stringWidth(vacio)) / 2, MARGEN_SUP + altoArea / 2);
            g2.dispose();
            return;
        }

        double pasoGuia = pasoRedondo(maximo / LINEAS_GUIA);
        if(prefijoValor.isEmpty()) pasoGuia = Math.max(1, Math.ceil(pasoGuia));
        double tope = pasoGuia * LINEAS_GUIA;

        // Líneas guía y valores del eje Y
        for(int i = 0; i <= LINEAS_GUIA; i++)
        {
            int y = y0 - (int) Math.round(altoArea * i / (double) LINEAS_GUIA);
            g2.setColor(i == 0 ? COLOR_EJE : COLOR_GUIA);
            g2.drawLine(x0, y, x0 + anchoArea, y);
            String texto = formatear(tope * i / LINEAS_GUIA);
            g2.setColor(COLOR_SUAVE);
            g2.drawString(texto, x0 - 6 - fm.stringWidth(texto), y + fm.getAscent() / 2 - 1);
        }

        // Barras
        int n = valores.length;
        double paso = anchoArea / (double) n;
        int anchoBarra = (int) Math.max(4, Math.min(48, paso * 0.6));
        boolean etiquetasCaben = true;
        for(String e : etiquetas)
        {
            if(fm.stringWidth(e) > paso - 2) etiquetasCaben = false;
        }

        for(int i = 0; i < n; i++)
        {
            int centro = x0 + (int) Math.round(paso * i + paso / 2);
            int altoBarra = (int) Math.round(altoArea * valores[i] / tope);
            int xBarra = centro - anchoBarra / 2;

            if(altoBarra > 0)
            {
                g2.setColor(COLOR_BARRA);
                g2.fillRoundRect(xBarra, y0 - altoBarra, anchoBarra, altoBarra + 3, 4, 4);
                g2.setColor(getBackground());
                g2.fillRect(xBarra, y0 + 1, anchoBarra, 3);

                String valor = formatear(valores[i]);
                if(fm.stringWidth(valor) <= paso)
                {
                    g2.setColor(COLOR_TEXTO);
                    g2.drawString(valor, centro - fm.stringWidth(valor) / 2, y0 - altoBarra - 4);
                }
            }

            String etiqueta = etiquetas[i];
            if(!etiquetasCaben) etiqueta = recortar(etiqueta, fm, (int) paso - 2);
            g2.setColor(COLOR_SUAVE);
            g2.drawString(etiqueta, centro - fm.stringWidth(etiqueta) / 2, y0 + fm.getAscent() + 6);
        }

        g2.setColor(COLOR_EJE);
        g2.setStroke(new BasicStroke(1f));
        g2.drawLine(x0, y0, x0 + anchoArea, y0);
        g2.dispose();
    }

    private String formatear(double valor)
    {
        if(prefijoValor.isEmpty() && valor == Math.rint(valor)) return String.valueOf((long) valor);
        if(valor >= 10000) return prefijoValor + String.format(Locale.US, "%.1fk", valor / 1000);
        // En el gráfico se redondea a enteros para que la etiqueta quepa sobre la barra (la tabla da el detalle)
        return prefijoValor + String.format(Locale.US, valor >= 10 || valor == Math.rint(valor) ? "%.0f" : "%.2f", valor);
    }

    /** Siguiente valor "redondo" (1, 2, 2.5 o 5 × 10^n) para que las líneas guía tengan números limpios. */
    private static double pasoRedondo(double valor)
    {
        double potencia = Math.pow(10, Math.floor(Math.log10(valor)));
        for(double factor : new double[]{1, 2, 2.5, 5})
        {
            if(factor * potencia >= valor) return factor * potencia;
        }
        return 10 * potencia;
    }

    private static String recortar(String texto, FontMetrics fm, int maximo)
    {
        if(fm.stringWidth(texto) <= maximo) return texto;
        String t = texto;
        while(t.length() > 1 && fm.stringWidth(t + "…") > maximo) t = t.substring(0, t.length() - 1);
        return t + "…";
    }
}
