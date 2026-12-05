package gympro.persistencia;

import gympro.excepciones.PersistenciaException;
import gympro.modelo.membresia.Pago;
import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.EOFException;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Locale;

/**
 * Registro secuencial de pagos en archivo binario ({@code datos/pagos.bin})
 * usando {@link DataOutputStream} y {@link DataInputStream} (HU-13).
 *
 * @author I3
 */
public class ArchivoBinario
{
    public static final String RUTA_POR_DEFECTO = "datos/pagos.bin";
    private static final DateTimeFormatter FORMATO_FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private final String ruta;

    public ArchivoBinario()
    {
        this(RUTA_POR_DEFECTO);
    }

    public ArchivoBinario(String ruta)
    {
        if(ruta == null || ruta.trim().isEmpty())
            throw new IllegalArgumentException("La ruta del archivo binario no puede estar vacía.");
        this.ruta = ruta;
    }

    public String getRuta()
    {
        return ruta;
    }

    /**
     * Agrega un pago al final del archivo binario (modo append).
     */
    public void registrarPago(Pago pago) throws PersistenciaException
    {
        if(pago == null) throw new PersistenciaException("El pago a registrar no puede ser nulo.");

        Path destino = Paths.get(ruta);
        try
        {
            Path carpeta = destino.toAbsolutePath().getParent();
            if(carpeta != null) Files.createDirectories(carpeta);

            try(DataOutputStream salida = new DataOutputStream(new BufferedOutputStream(new FileOutputStream(destino.toFile(), true))))
            {
                salida.writeUTF(pago.getCodigo());
                salida.writeUTF(pago.getMembresia().getMiembro().getDni());
                salida.writeLong(pago.getFecha().toEpochDay());
                salida.writeDouble(pago.getTotal());
                salida.writeUTF(pago.getMetodo().name());
            }
        }
        catch(IOException e)
        {
            throw new PersistenciaException("No se pudo registrar el pago en " + ruta + ": " + e.getMessage(), e);
        }
    }

    /**
     * Lee todos los pagos almacenados en el archivo binario.
     *
     * @return lista formateada de pagos; lista vacía si el archivo aún no existe
     */
    public ArrayList<String> leerPagos() throws PersistenciaException
    {
        ArrayList<String> registros = new ArrayList<>();
        Path origen = Paths.get(ruta);
        if(!Files.isRegularFile(origen)) return registros;

        try(DataInputStream entrada = new DataInputStream(new BufferedInputStream(new FileInputStream(origen.toFile()))))
        {
            while(true)
            {
                String codigo = entrada.readUTF();
                String dni = entrada.readUTF();
                LocalDate fecha = LocalDate.ofEpochDay(entrada.readLong());
                double total = entrada.readDouble();
                String metodo = entrada.readUTF();

                registros.add(String.format(Locale.US, "%s | DNI %s | %s | S/ %.2f | %s", codigo, dni, FORMATO_FECHA.format(fecha), total, metodo));
            }
        }
        catch(EOFException e)
        {
            // Fin normal de lectura del archivo binario
            return registros;
        }
        catch(IOException e)
        {
            throw new PersistenciaException("No se pudo leer el archivo binario " + ruta + ": " + e.getMessage(), e);
        }
    }
}