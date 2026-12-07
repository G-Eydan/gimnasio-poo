package gympro.app;

import gympro.excepciones.DatosInvalidosException;
import gympro.excepciones.EntrenadorSinCupoException;
import gympro.excepciones.MembresiaActivaException;
import gympro.excepciones.MiembroNoEncontradoException;
import gympro.excepciones.RutinaLlenaException;
import gympro.modelo.entrenamiento.Ejercicio;
import gympro.modelo.entrenamiento.Rutina;
import gympro.modelo.enums.DiaSemana;
import gympro.modelo.enums.Especialidad;
import gympro.modelo.enums.MetodoPago;
import gympro.modelo.enums.Objetivo;
import gympro.modelo.enums.Turno;
import gympro.modelo.membresia.PlanAnual;
import gympro.modelo.membresia.PlanMensual;
import gympro.modelo.membresia.PlanTrimestral;
import gympro.modelo.persona.Entrenador;
import gympro.modelo.persona.Miembro;
import gympro.modelo.persona.MiembroCorporativo;
import gympro.modelo.persona.MiembroEstudiante;
import gympro.modelo.persona.MiembroRegular;
import gympro.servicio.Gimnasio;

import java.time.LocalDate;
import java.util.ArrayList;

/**
 * Carga inicial de datos de prueba para demostración y reportes (HT-05).
 *
 * @author I3
 */
public class DatosPrueba
{
    private DatosPrueba()
    {
    }

    /**
     * Pobla el gimnasio con planes, entrenadores, 20 miembros, 35 pagos en varios meses,
     * y 5 rutinas con ejercicios, dejando casos activos, por vencer y vencidos.
     */
    public static void cargar(Gimnasio gimnasio)
    {
        if(gimnasio == null) return;
        if(!gimnasio.listarMiembros().isEmpty()) return;

        try
        {
            cargarPlanes(gimnasio);
            ArrayList<Entrenador> entrenadores = cargarEntrenadores(gimnasio);
            ArrayList<Miembro> miembros = cargarMiembros(gimnasio);
            cargarMembresiasYPagos(gimnasio, miembros);
            asignarEntrenadoresYRutinas(gimnasio, entrenadores, miembros);
            gimnasio.actualizarEstadosMembresias();
        }
        catch(DatosInvalidosException | MiembroNoEncontradoException | MembresiaActivaException
              | EntrenadorSinCupoException | RutinaLlenaException e)
        {
            throw new IllegalStateException("Error al cargar datos de prueba: " + e.getMessage(), e);
        }
    }

    private static void cargarPlanes(Gimnasio gimnasio) throws DatosInvalidosException
    {
        gimnasio.crearPlan(new PlanMensual("PL-M", "Plan Mensual", 120.0, "Acceso general por 1 mes"));
        gimnasio.crearPlan(new PlanTrimestral("PL-T", "Plan Trimestral", 120.0, "Acceso por 3 meses (10% dcto)"));
        gimnasio.crearPlan(new PlanAnual("PL-A", "Plan Anual", 120.0, "Acceso por 12 meses (20% dcto)"));
    }

    private static ArrayList<Entrenador> cargarEntrenadores(Gimnasio gimnasio) throws DatosInvalidosException
    {
        Entrenador e1 = new Entrenador("41001001", "Carlos", "Mendoza Ríos",
                LocalDate.of(1990, 4, 12), "987111001", "cmendoza@gympro.pe", 1800.0, Turno.MANANA)
                .agregarEspecialidad(Especialidad.MUSCULACION)
                .agregarEspecialidad(Especialidad.FUNCIONAL);
        e1.setDisponible(DiaSemana.LUNES, Turno.MANANA, true);
        e1.setDisponible(DiaSemana.MIERCOLES, Turno.MANANA, true);
        e1.setDisponible(DiaSemana.VIERNES, Turno.MANANA, true);

        Entrenador e2 = new Entrenador("41001002", "Lucía", "Vargas Paredes",
                LocalDate.of(1993, 8, 25), "987111002", "lvargas@gympro.pe", 1900.0, Turno.TARDE)
                .agregarEspecialidad(Especialidad.CROSSFIT)
                .agregarEspecialidad(Especialidad.CARDIO);
        e2.setDisponible(DiaSemana.MARTES, Turno.TARDE, true);
        e2.setDisponible(DiaSemana.JUEVES, Turno.TARDE, true);
        e2.setDisponible(DiaSemana.SABADO, Turno.TARDE, true);

        Entrenador e3 = new Entrenador("41001003", "Jorge", "Salazar Quispe",
                LocalDate.of(1988, 11, 3), "987111003", "jsalazar@gympro.pe", 1750.0, Turno.NOCHE)
                .agregarEspecialidad(Especialidad.YOGA)
                .agregarEspecialidad(Especialidad.PILATES);
        e3.setDisponible(DiaSemana.LUNES, Turno.NOCHE, true);
        e3.setDisponible(DiaSemana.MIERCOLES, Turno.NOCHE, true);
        e3.setDisponible(DiaSemana.VIERNES, Turno.NOCHE, true);

        gimnasio.registrarEntrenador(e1);
        gimnasio.registrarEntrenador(e2);
        gimnasio.registrarEntrenador(e3);

        ArrayList<Entrenador> lista = new ArrayList<>();
        lista.add(e1);
        lista.add(e2);
        lista.add(e3);
        return lista;
    }

    private static ArrayList<Miembro> cargarMiembros(Gimnasio gimnasio) throws DatosInvalidosException
    {
        ArrayList<Miembro> lista = new ArrayList<>();

        // 7 Regulares
        lista.add(new MiembroRegular("70100001", "Diego", "Torres Huamán", LocalDate.of(1996, 2, 10), "981000001", "diego.torres@mail.com"));
        lista.add(new MiembroRegular("70100002", "Valeria", "Flores Condori", LocalDate.of(1998, 5, 19), "981000002", "valeria.flores@mail.com"));
        lista.add(new MiembroRegular("70100003", "Mateo", "Guzmán Pérez", LocalDate.of(1994, 7, 22), "981000003", "mateo.guzman@mail.com"));
        lista.add(new MiembroRegular("70100004", "Camila", "Rojas Chávez", LocalDate.of(1999, 9, 15), "981000004", "camila.rojas@mail.com"));
        lista.add(new MiembroRegular("70100005", "Sebastián", "Castro Luna", LocalDate.of(1992, 12, 1), "981000005", "sebastian.castro@mail.com"));
        lista.add(new MiembroRegular("70100006", "Paula", "Díaz Morales", LocalDate.of(1997, 3, 28), "981000006", "paula.diaz@mail.com"));
        lista.add(new MiembroRegular("70100007", "Andrés", "Núñez Silva", LocalDate.of(1995, 6, 8), "981000007", "andres.nunez@mail.com"));

        // 7 Estudiantes
        lista.add(new MiembroEstudiante("70200008", "Ana", "Quispe Mamani", LocalDate.of(2005, 3, 14), "982000008", "ana.quispe@unsa.edu.pe", "UNSA", "20231234"));
        lista.add(new MiembroEstudiante("70200009", "Luis", "Apaza Cárdenas", LocalDate.of(2004, 10, 4), "982000009", "luis.apaza@unsa.edu.pe", "UNSA", "20221045"));
        lista.add(new MiembroEstudiante("70200010", "Sofía", "Pacheco Vera", LocalDate.of(2003, 1, 17), "982000010", "sofia.pacheco@ucsp.edu.pe", "UCSP", "20210988"));
        lista.add(new MiembroEstudiante("70200011", "Bruno", "Zeballos Cruz", LocalDate.of(2004, 8, 29), "982000011", "bruno.zeballos@unsa.edu.pe", "UNSA", "20221560"));
        lista.add(new MiembroEstudiante("70200012", "Daniela", "Meza Ortiz", LocalDate.of(2005, 11, 11), "982000012", "daniela.meza@ucsm.edu.pe", "UCSM", "20230412"));
        lista.add(new MiembroEstudiante("70200013", "Gabriel", "Huanca Ramos", LocalDate.of(2003, 4, 21), "982000013", "gabriel.huanca@unsa.edu.pe", "UNSA", "20212233"));
        lista.add(new MiembroEstudiante("70200014", "Mariana", "Soto Delgado", LocalDate.of(2004, 7, 6), "982000014", "mariana.soto@ucsp.edu.pe", "UCSP", "20220789"));

        // 6 Corporativos
        lista.add(new MiembroCorporativo("70300015", "Rodrigo", "Benavides León", LocalDate.of(1989, 5, 30), "983000015", "rbenavides@cerroverde.pe", "Cerro Verde", "20170072465"));
        lista.add(new MiembroCorporativo("70300016", "Carla", "Alarcón Montes", LocalDate.of(1991, 9, 12), "983000016", "calarcon@bcp.com.pe", "BCP", "20100047218"));
        lista.add(new MiembroCorporativo("70300017", "Fernando", "Tapia Valdivia", LocalDate.of(1987, 2, 18), "983000017", "ftapia@interbank.pe", "Interbank", "20100053455"));
        lista.add(new MiembroCorporativo("70300018", "Patricia", "Cabrera Prado", LocalDate.of(1992, 6, 24), "983000018", "pcabrera@yura.com.pe", "Yura S.A.", "20312372895"));
        lista.add(new MiembroCorporativo("70300019", "Ricardo", "Ochoa Franco", LocalDate.of(1990, 10, 9), "983000019", "rochoa@gloria.com.pe", "Gloria S.A.", "20100190797"));
        lista.add(new MiembroCorporativo("70300020", "Elena", "Medina Campos", LocalDate.of(1993, 12, 14), "983000020", "emedina@cerroverde.pe", "Cerro Verde", "20170072465"));

        for(int i = 0; i < lista.size(); i++)
        {
            Miembro m = lista.get(i);
            m.setPeso(56.0 + (i % 7) * 4.5);
            m.setAltura(1.58 + (i % 6) * 0.04);
            gimnasio.registrarMiembro(m);
        }
        return lista;
    }

    private static void cargarMembresiasYPagos(Gimnasio gimnasio, ArrayList<Miembro> miembros)
            throws MiembroNoEncontradoException, MembresiaActivaException, DatosInvalidosException
    {
        LocalDate hoy = LocalDate.now();
        MetodoPago[] metodos = MetodoPago.values();

        // 1) Miembros 0..9: 2 pagos cada uno (1 vencido hace meses + 1 activo hoy) = 20 pagos
        for(int i = 0; i < 10; i++)
        {
            String dni = miembros.get(i).getDni();
            LocalDate fechaPasada = hoy.minusMonths(4 - (i % 3));
            gimnasio.contratarMembresia(dni, "PL-M", metodos[i % metodos.length], fechaPasada);

            String planActual = (i % 3 == 0) ? "PL-T" : (i % 5 == 0 ? "PL-A" : "PL-M");
            LocalDate fechaReciente = hoy.minusDays(2 + i);
            gimnasio.contratarMembresia(dni, planActual, metodos[(i + 1) % metodos.length], fechaReciente);
        }

        // 2) Miembros 10..14: 1 pago pasado + 1 renovación POR VENCER (vence en 3 a 5 días) = 10 pagos
        for(int i = 10; i < 15; i++)
        {
            String dni = miembros.get(i).getDni();
            gimnasio.contratarMembresia(dni, "PL-M", metodos[i % metodos.length], hoy.minusMonths(3));

            LocalDate inicioPorVencer = hoy.minusMonths(1).plusDays(4 + (i - 10));
            gimnasio.contratarMembresia(dni, "PL-M", metodos[(i + 2) % metodos.length], inicioPorVencer);
        }

        // 3) Miembros 15..19: 1 pago antiguo (membresías VENCIDAS para el reporte) = 5 pagos
        for(int i = 15; i < 20; i++)
        {
            String dni = miembros.get(i).getDni();
            gimnasio.contratarMembresia(dni, "PL-M", metodos[i % metodos.length], hoy.minusMonths(2).minusDays(i - 10));
        }
    }

    private static void asignarEntrenadoresYRutinas(Gimnasio gimnasio, ArrayList<Entrenador> entrenadores,
                                                    ArrayList<Miembro> miembros)
            throws MiembroNoEncontradoException, DatosInvalidosException, EntrenadorSinCupoException, RutinaLlenaException
    {
        ArrayList<Ejercicio> cat = gimnasio.getCatalogoEjercicios();

        // Asignar entrenadores a los 10 primeros miembros activos
        for(int i = 0; i < 10; i++)
        {
            gimnasio.asignarEntrenador(miembros.get(i).getDni(), entrenadores.get(i % entrenadores.size()).getCodigo());
        }

        // Crear 5 rutinas (miembro 0 tendrá 2 para demostrar el historial en HU-09)
        Rutina r1 = gimnasio.crearRutina(miembros.get(0).getDni(), "Adaptación Inicial", Objetivo.RESISTENCIA);
        r1.agregarEjercicio(cat.get(0), DiaSemana.LUNES, 3, 12, 30.0, 60)
                .agregarEjercicio(cat.get(1), DiaSemana.MIERCOLES, 3, 12, 40.0, 90)
                .agregarEjercicio(cat.get(8), DiaSemana.VIERNES, 3, 15, 0.0, 45);

        // Segunda rutina para miembro 0 (archiva r1)
        Rutina r2 = gimnasio.crearRutina(miembros.get(0).getDni(), "Fuerza Superior", Objetivo.HIPERTROFIA);
        r2.agregarEjercicio(cat.get(0), DiaSemana.LUNES, 4, 10, 50.0, 90)
                .agregarEjercicio(cat.get(3), DiaSemana.MARTES, 4, 8, 0.0, 90)
                .agregarEjercicio(cat.get(5), DiaSemana.JUEVES, 4, 10, 35.0, 75)
                .agregarEjercicio(cat.get(6), DiaSemana.VIERNES, 3, 12, 15.0, 60);

        Rutina r3 = gimnasio.crearRutina(miembros.get(1).getDni(), "Tonificación Total", Objetivo.TONIFICACION);
        r3.agregarEjercicio(cat.get(13), DiaSemana.LUNES, 3, 20, 0.0, 45)
                .agregarEjercicio(cat.get(10), DiaSemana.MIERCOLES, 3, 12, 20.0, 60)
                .agregarEjercicio(cat.get(9), DiaSemana.VIERNES, 4, 20, 0.0, 30);

        Rutina r4 = gimnasio.crearRutina(miembros.get(2).getDni(), "Potencia Piernas", Objetivo.FUERZA);
        r4.agregarEjercicio(cat.get(1), DiaSemana.LUNES, 5, 5, 80.0, 120)
                .agregarEjercicio(cat.get(2), DiaSemana.MIERCOLES, 5, 5, 90.0, 120)
                .agregarEjercicio(cat.get(11), DiaSemana.VIERNES, 4, 10, 120.0, 90);

        Rutina r5 = gimnasio.crearRutina(miembros.get(7).getDni(), "Cardio y Core", Objetivo.PERDIDA_DE_PESO);
        r5.agregarEjercicio(cat.get(14), DiaSemana.MARTES, 3, 15, 0.0, 45)
                .agregarEjercicio(cat.get(8), DiaSemana.JUEVES, 4, 30, 0.0, 30)
                .agregarEjercicio(cat.get(12), DiaSemana.SABADO, 3, 12, 10.0, 60);
    }
}