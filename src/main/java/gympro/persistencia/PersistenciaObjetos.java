package gympro.persistencia;

import gympro.excepciones.PersistenciaException;
import gympro.modelo.persona.Entrenador;
import gympro.modelo.persona.Miembro;
import gympro.servicio.Gimnasio;
import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;

/**
 * Respaldo completo del gimnasio en un archivo de objetos ({@code respaldo_gympro.dat}),
 * con {@link ObjectOutputStream} y {@link ObjectInputStream}.
 *
 * <p>Se guarda primero en un archivo temporal y luego se reemplaza el respaldo, así
 * un fallo a mitad de la escritura no destruye el respaldo anterior. Al cargar, se
 * sincronizan los contadores de códigos de {@link Miembro} y {@link Entrenador} (son estáticos y no se guardan
 * sincroniza el contador de códigos de {@link Miembro} (es estático y no se guarda
 * en el archivo).</p>
 *
 * @author I3
 */
public class PersistenciaObjetos implements Persistencia
{
    public static final String RUTA_POR_DEFECTO = "datos/respaldo_gympro.dat";

    private final String ruta;

    /**
     * Usa la ruta por defecto: {@value #RUTA_POR_DEFECTO}.
     */
    public PersistenciaObjetos()
    {
        this(RUTA_POR_DEFECTO);
    }

    public PersistenciaObjetos(String ruta)
    {
        if(ruta == null || ruta.trim().isEmpty())
            throw new IllegalArgumentException("La ruta del respaldo no puede estar vacía");
        this.ruta = ruta;
    }

    public String getRuta()
    {
        return ruta;
    }

    /**
     * @return true si ya existe el archivo de respaldo
     */
    public boolean existeRespaldo()
    {
        return new File(ruta).isFile();
    }

    @Override
    public void guardar(Gimnasio gimnasio) throws PersistenciaException
    {
        if(gimnasio == null) throw new PersistenciaException("No hay datos que guardar");

        Path destino = Paths.get(ruta);
        Path temporal = Paths.get(ruta + ".tmp");
        try
        {
            Path carpeta = destino.toAbsolutePath().getParent();
            if(carpeta != null) Files.createDirectories(carpeta);

            try(ObjectOutputStream salida = new ObjectOutputStream(new BufferedOutputStream(Files.newOutputStream(temporal))))
            {
                salida.writeObject(gimnasio);
            }
            Files.move(temporal, destino, StandardCopyOption.REPLACE_EXISTING);
        }
        catch(IOException e)
        {
            try
            {
                Files.deleteIfExists(temporal);
            }
            catch(IOException ignorada)
            {
                // no se pudo limpiar el temporal: no es grave
            }
            throw new PersistenciaException("No se pudo guardar el respaldo en " + ruta + ": " + e.getMessage(), e);
        }
    }

    @Override
    public Gimnasio cargar() throws PersistenciaException
    {
        if(!existeRespaldo()) throw new PersistenciaException("No existe el respaldo " + ruta);

        try(ObjectInputStream entrada = new ObjectInputStream(new BufferedInputStream(Files.newInputStream(Paths.get(ruta)))))
        {
            Object leido = entrada.readObject();
            if(!(leido instanceof Gimnasio))
                throw new PersistenciaException("El archivo " + ruta + " no contiene un respaldo de GymPro");

            Gimnasio gimnasio = (Gimnasio)leido;
            Miembro.sincronizarContador(gimnasio.listarMiembros());
            Entrenador.sincronizarContador(gimnasio.listarEntrenadores());
            return gimnasio;
        }
        catch(IOException | ClassNotFoundException e)
        {
            throw new PersistenciaException("No se pudo leer el respaldo " + ruta + ": " + e.getMessage(), e);
        }
    }
}