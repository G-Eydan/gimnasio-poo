package gympro.persistencia;

import gympro.excepciones.DatosInvalidosException;
import gympro.excepciones.PersistenciaException;
import gympro.modelo.persona.Miembro;
import gympro.modelo.persona.MiembroCorporativo;
import gympro.modelo.persona.MiembroEstudiante;
import gympro.modelo.persona.MiembroRegular;

import java.io.IOException;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Scanner;

/**
 * Lectura y escritura de archivos de texto y CSV para miembros y reportes (HU-13).
 *
 * <p>Formato de {@code miembros.csv} (separador {@code ;}):</p>
 * <pre>
 * tipo;dni;nombres;apellidos;fechaNac;telefono;email;peso;altura;extra1;extra2
 * </pre>
 *
 * @author I3
 */
public class ArchivoTexto
{
    public static final String RUTA_MIEMBROS_POR_DEFECTO = "datos/miembros.csv";
    private static final String ENCABEZADO_CSV = "tipo;dni;nombres;apellidos;fechaNac;telefono;email;peso;altura;extra1;extra2";

    private ArchivoTexto()
    {
    }

    /**
     * Exporta la lista de miembros a un archivo CSV separado por punto y coma.
     */
    public static void exportarMiembrosCSV(ArrayList<Miembro> miembros, String ruta) throws PersistenciaException
    {
        if(miembros == null) throw new PersistenciaException("La lista de miembros no puede ser nula.");
        if(ruta == null || ruta.trim().isEmpty()) throw new PersistenciaException("La ruta del archivo CSV no puede estar vacía.");

        Path destino = Paths.get(ruta);
        try
        {
            Path carpeta = destino.toAbsolutePath().getParent();
            if(carpeta != null) Files.createDirectories(carpeta);

            try(PrintWriter pw = new PrintWriter(Files.newBufferedWriter(destino, StandardCharsets.UTF_8)))
            {
                pw.println(ENCABEZADO_CSV);
                for(Miembro m : miembros)
                {
                    pw.println(formatearLineaCSV(m));
                }
            }
        }
        catch(IOException e)
        {
            throw new PersistenciaException("No se pudo exportar miembros a " + ruta + ": " + e.getMessage(), e);
        }
    }

    /**
     * Importa miembros desde un archivo CSV. Las líneas con errores se omiten sin detener el proceso.
     */
    public static ArrayList<Miembro> importarMiembrosCSV(String ruta) throws PersistenciaException
    {
        return importarMiembrosCSV(ruta, new ArrayList<>());
    }

    /**
     * Importa miembros desde un archivo CSV y registra en {@code errores} el detalle de cada línea inválida.
     */
    public static ArrayList<Miembro> importarMiembrosCSV(String ruta, List<String> errores) throws PersistenciaException
    {
        if(ruta == null || ruta.trim().isEmpty()) throw new PersistenciaException("La ruta del archivo CSV no puede estar vacía.");
        Path origen = Paths.get(ruta);
        if(!Files.isRegularFile(origen)) throw new PersistenciaException("No existe el archivo CSV: " + ruta);

        ArrayList<Miembro> importados = new ArrayList<>();
        int numeroLinea = 0;

        try(Scanner sc = new Scanner(origen, StandardCharsets.UTF_8))
        {
            while(sc.hasNextLine())
            {
                numeroLinea++;
                String linea = sc.nextLine().trim();
                if(linea.isEmpty()) continue;
                if(numeroLinea == 1 && linea.toLowerCase().startsWith("tipo;dni;")) continue;

                try
                {
                    Miembro miembro = parsearLineaCSV(linea);
                    importados.add(miembro);
                }
                catch(DatosInvalidosException | DateTimeParseException | IllegalArgumentException e)
                {
                    if(errores != null)
                    {
                        errores.add("Línea " + numeroLinea + ": " + e.getMessage());
                    }
                }
            }
            Miembro.sincronizarContador(importados);
            return importados;
        }
        catch(IOException e)
        {
            throw new PersistenciaException("No se pudo leer el archivo CSV " + ruta + ": " + e.getMessage(), e);
        }
    }

    /**
     * Escribe contenido de texto plano en la ruta indicada creando carpetas si no existen.
     */
    public static void escribirTexto(String contenido, String ruta) throws PersistenciaException
    {
        if(contenido == null) throw new PersistenciaException("El contenido no puede ser nulo.");
        if(ruta == null || ruta.trim().isEmpty()) throw new PersistenciaException("La ruta de destino no puede estar vacía.");

        Path destino = Paths.get(ruta);
        try
        {
            Path carpeta = destino.toAbsolutePath().getParent();
            if(carpeta != null) Files.createDirectories(carpeta);

            try(PrintWriter pw = new PrintWriter(Files.newBufferedWriter(destino, StandardCharsets.UTF_8)))
            {
                pw.print(contenido);
            }
        }
        catch(IOException e)
        {
            throw new PersistenciaException("No se pudo escribir el archivo " + ruta + ": " + e.getMessage(), e);
        }
    }

    private static String formatearLineaCSV(Miembro m)
    {
        String extra1 = "";
        String extra2 = "";
        if(m instanceof MiembroEstudiante est)
        {
            extra1 = limpiar(est.getUniversidad());
            extra2 = limpiar(est.getCodigoUniversitario());
        }
        else if(m instanceof MiembroCorporativo corp)
        {
            extra1 = limpiar(corp.getEmpresa());
            extra2 = limpiar(corp.getRuc());
        }

        String fechaNac = (m.getFechaNacimiento() != null) ? m.getFechaNacimiento().toString() : "";
        return String.join(";",
                m.getTipo(),
                limpiar(m.getDni()),
                limpiar(m.getNombres()),
                limpiar(m.getApellidos()),
                fechaNac,
                limpiar(m.getTelefono()),
                limpiar(m.getEmail()),
                String.format(Locale.US, "%.2f", m.getPeso()),
                String.format(Locale.US, "%.2f", m.getAltura()),
                extra1,
                extra2
        );
    }

    private static Miembro parsearLineaCSV(String linea) throws DatosInvalidosException
    {
        String[] campos = linea.split(";", -1);
        if(campos.length < 9)
        {
            throw new IllegalArgumentException("Cantidad insuficiente de columnas (se esperan al menos 9).");
        }

        String tipo = campos[0].trim().toUpperCase();
        String dni = campos[1].trim();
        String nombres = campos[2].trim();
        String apellidos = campos[3].trim();
        LocalDate fechaNac = campos[4].trim().isEmpty() ? null : LocalDate.parse(campos[4].trim());
        String telefono = campos[5].trim().isEmpty() ? null : campos[5].trim();
        String email = campos[6].trim().isEmpty() ? null : campos[6].trim();
        double peso = campos[7].trim().isEmpty() ? 0.0 : Double.parseDouble(campos[7].trim().replace(',', '.'));
        double altura = campos[8].trim().isEmpty() ? 0.0 : Double.parseDouble(campos[8].trim().replace(',', '.'));
        String extra1 = (campos.length > 9) ? campos[9].trim() : "";
        String extra2 = (campos.length > 10) ? campos[10].trim() : "";

        Miembro miembro = switch(tipo)
        {
            case "REGULAR" -> new MiembroRegular(dni, nombres, apellidos, fechaNac, telefono, email);
            case "ESTUDIANTE" -> new MiembroEstudiante(dni, nombres, apellidos, fechaNac, telefono, email,
                    extra1.isEmpty() ? null : extra1, extra2.isEmpty() ? null : extra2);
            case "CORPORATIVO" -> new MiembroCorporativo(dni, nombres, apellidos, fechaNac, telefono, email,
                    extra1.isEmpty() ? null : extra1, extra2.isEmpty() ? null : extra2);
            default -> throw new IllegalArgumentException("Tipo de miembro desconocido: " + tipo);
        };
        miembro.setPeso(peso);
        miembro.setAltura(altura);
        return miembro;
    }

    private static String limpiar(String valor)
    {
        return (valor == null) ? "" : valor.replace(";", ",").trim();
    }
}