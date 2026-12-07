package gympro.servicio;

import java.io.Serializable;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.function.Consumer;

import gympro.excepciones.DatosInvalidosException;
import gympro.excepciones.EntrenadorSinCupoException;
import gympro.excepciones.MembresiaActivaException;
import gympro.excepciones.MiembroNoEncontradoException;
import gympro.modelo.enums.EstadoMembresia;
import gympro.modelo.enums.MetodoPago;
import gympro.modelo.enums.Objetivo;
import gympro.modelo.membresia.Membresia;
import gympro.modelo.membresia.Pago;
import gympro.modelo.membresia.Plan;
import gympro.modelo.entrenamiento.Ejercicio;
import gympro.modelo.entrenamiento.Rutina;
import gympro.modelo.enums.Especialidad;
import gympro.modelo.enums.GrupoMuscular;
import gympro.modelo.persona.Entrenador;
import gympro.modelo.persona.Miembro;
import gympro.modelo.persona.Usuario;
import gympro.util.Ordenamiento;
import gympro.util.Validador;

/**
 * Clase central (fachada) del sistema: guarda miembros, planes, membresías y pagos,
 * y aplica las reglas de negocio de contratación, renovación y vencimiento.
 *
 * <p>Los métodos que dependen de la fecha tienen una versión con {@code hoy} como
 * parámetro (para poder probarlos con fechas fijas) y otra que usa
 * {@link LocalDate#now()}.</p>
 *
 *
 * @author I1
 */
public class Gimnasio implements Serializable {

    private static final long serialVersionUID = 1L;
    private static final DateTimeFormatter FORMATO = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private String nombre;
    private String ruc;
    private String direccion;

    /** Clave: DNI. */
    private final HashMap<String, Miembro> miembros = new HashMap<>();
    private final ArrayList<Plan> planes = new ArrayList<>();
    private final ArrayList<Membresia> membresias = new ArrayList<>();
    private final ArrayList<Pago> pagos = new ArrayList<>();
    private final ArrayList<Usuario> usuarios = new ArrayList<>();
    /** Clave: código del entrenador (E001, E002…). */
    private final HashMap<String, Entrenador> entrenadores = new HashMap<>();
    /** Ejercicios disponibles para armar rutinas (sin nombres repetidos). */
    private final ArrayList<Ejercicio> catalogoEjercicios = new ArrayList<>();

    // Contadores de códigos (de instancia, para que se guarden con el respaldo .dat)
    private int contadorMembresias = 0;
    private int contadorPagos = 0;
    private int contadorRutinas = 0;

    /** A quién avisar de cada pago nuevo (archivo binario, BD); no se serializa. */
    private transient Consumer<Pago> oyentePagos;

    public Gimnasio(String nombre, String ruc, String direccion) {
        this.nombre = nombre;
        this.ruc = ruc;
        this.direccion = direccion;
        cargarCatalogoInicial();
    }

    public Gimnasio(String nombre) {
        this(nombre, "", "");
    }

    // ==================================================================
    // Miembros (HU-01)
    // ==================================================================

    /**
     * Registra un miembro nuevo.
     *
     * @throws DatosInvalidosException si el miembro es nulo, el DNI no tiene 8 dígitos o ya existe
     */
    public void registrarMiembro(Miembro miembro) throws DatosInvalidosException {
        if (miembro == null) {
            throw new DatosInvalidosException("El miembro no puede ser nulo.");
        }
        Validador.validarDni(miembro.getDni());
        if (miembros.containsKey(miembro.getDni())) {
            throw new DatosInvalidosException("DNI duplicado: " + miembro.getDni());
        }
        miembros.put(miembro.getDni(), miembro);
    }

    /** Busca un miembro por DNI. */
    public Miembro buscarMiembro(String dni) throws MiembroNoEncontradoException {
        Miembro m = miembros.get(dni);
        if (m == null) {
            throw new MiembroNoEncontradoException("No existe un miembro con DNI " + dni);
        }
        return m;
    }

    /** Sobrecarga: busca un miembro por nombres y apellidos exactos (sin distinguir mayúsculas). */
    public Miembro buscarMiembro(String nombres, String apellidos) throws MiembroNoEncontradoException {
        for (Miembro m : miembros.values()) {
            if (m.getNombres().equalsIgnoreCase(nombres) && m.getApellidos().equalsIgnoreCase(apellidos)) {
                return m;
            }
        }
        throw new MiembroNoEncontradoException("No existe un miembro llamado " + nombres + " " + apellidos);
    }

    /** Todos los miembros, ordenados por apellidos. */
    public ArrayList<Miembro> listarMiembros() {
        ArrayList<Miembro> lista = new ArrayList<>(miembros.values());
        Collections.sort(lista);
        return lista;
    }

    /** Miembros con una membresía vigente hoy. */
    public ArrayList<Miembro> listarMiembrosActivos() {
        return listarMiembrosActivos(LocalDate.now());
    }

    /** Miembros no dados de baja con una membresía vigente en {@code hoy}. */
    public ArrayList<Miembro> listarMiembrosActivos(LocalDate hoy) {
        ArrayList<Miembro> lista = new ArrayList<>();
        for (Miembro m : listarMiembros()) {
            if (m.isActivo() && tieneMembresiaVigente(m, hoy)) {
                lista.add(m);
            }
        }
        return lista;
    }

    /**
     * Confirma los cambios hechos a un miembro registrado (HG-01 · T1). El DNI no se
     * edita (decisión D5): el miembro debe ser el mismo objeto que está registrado con
     * ese DNI. Vuelve a validar los datos por si se modificaron sin pasar por los setters.
     *
     * @throws MiembroNoEncontradoException si no hay un miembro con ese DNI
     * @throws DatosInvalidosException      si el miembro es nulo, no es el registrado o tiene datos inválidos
     */
    public void actualizarMiembro(Miembro m) throws MiembroNoEncontradoException, DatosInvalidosException {
        if (m == null) {
            throw new DatosInvalidosException("El miembro no puede ser nulo.");
        }
        Miembro registrado = buscarMiembro(m.getDni());
        if (registrado != m) {
            throw new DatosInvalidosException("El DNI " + m.getDni() + " pertenece a otro miembro; el DNI no se puede cambiar.");
        }
        if (m.getNombres() == null || m.getNombres().isBlank()
            || m.getApellidos() == null || m.getApellidos().isBlank()) {
            throw new DatosInvalidosException("Los nombres y apellidos no pueden estar vacíos.");
        }
        if (m.getTelefono() != null) {
            Validador.validarTelefono(m.getTelefono());
        }
        if (m.getEmail() != null) {
            Validador.validarEmail(m.getEmail());
        }
    }

    /**
     * Baja lógica (decisión D6): el miembro queda inactivo pero no se borra, para
     * conservar su historial de membresías y pagos. Un miembro dado de baja no puede
     * contratar ni renovar.
     *
     * @throws MiembroNoEncontradoException si no hay un miembro con ese DNI
     */
    public void darDeBajaMiembro(String dni) throws MiembroNoEncontradoException {
        buscarMiembro(dni).setActivo(false);
    }

    // ==================================================================
    // Entrenadores (HU-06)
    // ==================================================================

    /**
     * Registra un entrenador nuevo.
     *
     * @throws DatosInvalidosException si es nulo o ya hay un entrenador con el mismo DNI
     */
    public void registrarEntrenador(Entrenador e) throws DatosInvalidosException {
        if (e == null) {
            throw new DatosInvalidosException("El entrenador no puede ser nulo.");
        }
        for (Entrenador otro : entrenadores.values()) {
            if (otro.getDni().equals(e.getDni())) {
                throw new DatosInvalidosException("Ya existe un entrenador con DNI " + e.getDni() + ".");
            }
        }
        entrenadores.put(e.getCodigo(), e);
    }

    /** @return el entrenador con ese código, o {@code null} si no existe */
    public Entrenador buscarEntrenador(String codigo) {
        return (codigo == null) ? null : entrenadores.get(codigo);
    }

    /** Todos los entrenadores, ordenados por apellidos y luego nombres. */
    public ArrayList<Entrenador> listarEntrenadores() {
        ArrayList<Entrenador> lista = new ArrayList<>(entrenadores.values());
        lista.sort((a, b) -> {
            int r = a.getApellidos().compareToIgnoreCase(b.getApellidos());
            return (r != 0) ? r : a.getNombres().compareToIgnoreCase(b.getNombres());
        });
        return lista;
    }

    /** Entrenadores que tienen la especialidad indicada (ordenados como {@link #listarEntrenadores()}). */
    public ArrayList<Entrenador> buscarEntrenadoresPorEspecialidad(Especialidad especialidad) {
        ArrayList<Entrenador> lista = new ArrayList<>();
        for (Entrenador e : listarEntrenadores()) {
            if (e.tieneEspecialidad(especialidad)) {
                lista.add(e);
            }
        }
        return lista;
    }

    /**
     * Asigna (o reasigna) un entrenador a un miembro con membresía activa (HU-07).
     *
     * <p>Primero se agrega al entrenador nuevo: si no tiene cupo, la excepción sale
     * <b>antes</b> de quitar al miembro del entrenador anterior, y todo queda como estaba.</p>
     *
     * @throws MiembroNoEncontradoException si no hay un miembro con ese DNI
     * @throws DatosInvalidosException      si el entrenador no existe o el miembro no tiene membresía activa
     * @throws EntrenadorSinCupoException   si el entrenador ya tiene 15 miembros (CP-10)
     */
    public void asignarEntrenador(String dni, String codEntrenador)
            throws MiembroNoEncontradoException, DatosInvalidosException, EntrenadorSinCupoException {
        Miembro m = buscarMiembro(dni);
        Entrenador nuevo = buscarEntrenador(codEntrenador);
        if (nuevo == null) {
            throw new DatosInvalidosException("No existe el entrenador " + codEntrenador + ".");
        }
        Membresia vigente = m.getMembresiaVigente();
        if (!m.isActivo() || vigente == null || vigente.getEstado() != EstadoMembresia.ACTIVA) {
            throw new DatosInvalidosException("El miembro " + m.getNombreCompleto() + " no tiene una membresía activa.");
        }
        Entrenador anterior = m.getEntrenador();
        if (anterior == nuevo) {
            return;
        }
        nuevo.asignarMiembro(m);
        if (anterior != null) {
            anterior.quitarMiembro(m);
        }
        m.setEntrenador(nuevo);
    }

    /** Entrenadores de más a menos miembros asignados (RF-27), con el orden natural de {@link Entrenador}. */
    public ArrayList<Entrenador> rankingEntrenadores() {
        ArrayList<Entrenador> lista = new ArrayList<>(entrenadores.values());
        lista.sort(Collections.reverseOrder());
        return lista;
    }

    // ==================================================================
    // Catálogo de ejercicios (HU-08)
    // ==================================================================

    /**
     * Agrega un ejercicio al catálogo.
     *
     * @throws DatosInvalidosException si es nulo, no tiene nombre o grupo muscular, o el nombre ya existe
     */
    public void agregarEjercicioCatalogo(Ejercicio e) throws DatosInvalidosException {
        if (e == null || e.getNombre() == null || e.getNombre().isBlank()) {
            throw new DatosInvalidosException("El ejercicio necesita un nombre.");
        }
        if (e.getGrupoMuscular() == null) {
            throw new DatosInvalidosException("El ejercicio necesita un grupo muscular.");
        }
        if (catalogoEjercicios.contains(e)) {
            throw new DatosInvalidosException("El ejercicio " + e.getNombre() + " ya está en el catálogo.");
        }
        catalogoEjercicios.add(e);
    }

    /** @return copia del catálogo, en el orden en que se agregaron los ejercicios */
    public ArrayList<Ejercicio> getCatalogoEjercicios() {
        return new ArrayList<>(catalogoEjercicios);
    }

    /** @return los ejercicios del catálogo de ese grupo muscular ({@code null} = todos) */
    public ArrayList<Ejercicio> getCatalogoEjercicios(GrupoMuscular grupo) {
        ArrayList<Ejercicio> lista = new ArrayList<>();
        for (Ejercicio e : catalogoEjercicios) {
            if (grupo == null || e.getGrupoMuscular() == grupo) {
                lista.add(e);
            }
        }
        return lista;
    }

    /**
     * Crea una rutina para un miembro con membresía activa (RN-11). La rutina anterior
     * del miembro, si tenía, se archiva y queda en su historial (RN-10). El entrenador de
     * la rutina es el que tiene asignado el miembro (puede ser {@code null}).
     *
     * <p>Por la decisión D4, en el Sprint 3 la GUI permite crear rutinas a los roles
     * ADMINISTRADOR y ENTRENADOR; vincular usuario y entrenador queda para el Sprint 4.</p>
     *
     * @throws MiembroNoEncontradoException si no hay un miembro con ese DNI
     * @throws DatosInvalidosException      si el miembro no tiene membresía activa, falta el nombre o el objetivo
     */
    public Rutina crearRutina(String dni, String nombre, Objetivo objetivo)
            throws MiembroNoEncontradoException, DatosInvalidosException {
        Miembro m = buscarMiembro(dni);
        Membresia vigente = m.getMembresiaVigente();
        if (!m.isActivo() || vigente == null || vigente.getEstado() != EstadoMembresia.ACTIVA) {
            throw new DatosInvalidosException("Solo se crean rutinas a miembros con membresía activa (RN-11).");
        }
        Rutina r = new Rutina(String.format("R%04d", contadorRutinas + 1), nombre, objetivo, m, m.getEntrenador());
        contadorRutinas++;
        m.asignarRutina(r);
        return r;
    }

    /** Los 15 ejercicios con los que empieza el catálogo (guía, 7.5.2). */
    private void cargarCatalogoInicial() {
        Object[][] iniciales = {
                {"Press de banca", GrupoMuscular.PECHO},
                {"Sentadilla", GrupoMuscular.PIERNAS},
                {"Peso muerto", GrupoMuscular.ESPALDA},
                {"Dominadas", GrupoMuscular.ESPALDA},
                {"Remo con barra", GrupoMuscular.ESPALDA},
                {"Press militar", GrupoMuscular.HOMBROS},
                {"Curl de bíceps", GrupoMuscular.BRAZOS},
                {"Extensión de tríceps", GrupoMuscular.BRAZOS},
                {"Plancha", GrupoMuscular.ABDOMEN},
                {"Abdominales", GrupoMuscular.ABDOMEN},
                {"Zancadas", GrupoMuscular.PIERNAS},
                {"Prensa de piernas", GrupoMuscular.PIERNAS},
                {"Elevaciones laterales", GrupoMuscular.HOMBROS},
                {"Cinta de correr", GrupoMuscular.CARDIO},
                {"Bicicleta estática", GrupoMuscular.CARDIO},
        };
        for (Object[] fila : iniciales) {
            catalogoEjercicios.add(new Ejercicio((String) fila[0], (GrupoMuscular) fila[1]));
        }
    }

    // ==================================================================
    // Planes (HU-04)
    // ==================================================================

    /** Agrega un plan al catálogo. El código no puede repetirse. */
    public void crearPlan(Plan plan) throws DatosInvalidosException {
        if (plan == null) {
            throw new DatosInvalidosException("El plan no puede ser nulo.");
        }
        if (buscarPlan(plan.getCodigo()) != null) {
            throw new DatosInvalidosException("Ya existe un plan con el código " + plan.getCodigo());
        }
        planes.add(plan);
    }

    /** Busca un plan por código; devuelve {@code null} si no existe. */
    public Plan buscarPlan(String codigo) {
        for (Plan p : planes) {
            if (p.getCodigo().equalsIgnoreCase(codigo)) {
                return p;
            }
        }
        return null;
    }

    /** Copia de la lista de planes (cada plan muestra su importe en {@code toString()}). */
    public ArrayList<Plan> listarPlanes() {
        return new ArrayList<>(planes);
    }

    // ==================================================================
    // Contratar y renovar (HU-02)
    // ==================================================================

    /**
     * Vista previa del total que pagaría el miembro, sin registrar nada.
     * Considera si es su primera membresía (matrícula).
     */
    public double calcularImporte(Miembro miembro, Plan plan, MetodoPago metodo) {
        return Pago.previsualizarTotal(miembro, plan, metodo, miembro.esPrimeraMembresia());
    }

    /** Contrata una membresía que empieza hoy y registra su pago. */
    public Pago contratarMembresia(String dni, String codPlan, MetodoPago metodo)
            throws MiembroNoEncontradoException, MembresiaActivaException, DatosInvalidosException {
        return contratarMembresia(dni, codPlan, metodo, LocalDate.now());
    }

    /**
     * Contrata una membresía que empieza en {@code hoy}.
     *
     * @throws MembresiaActivaException si el miembro ya tiene una membresía vigente (debe usar renovar)
     * @throws DatosInvalidosException  si el plan no existe, está inactivo o faltan datos
     */
    public Pago contratarMembresia(String dni, String codPlan, MetodoPago metodo, LocalDate hoy)
            throws MiembroNoEncontradoException, MembresiaActivaException, DatosInvalidosException {
        Miembro miembro = buscarMiembro(dni);
        validarNoDadoDeBaja(miembro);
        Plan plan = obtenerPlanActivo(codPlan);
        validarMetodoYFecha(metodo, hoy);

        for (Membresia m : membresiasDe(miembro)) {
            if (m.estaVigente(hoy)) {
                throw new MembresiaActivaException("El miembro " + miembro.getNombreCompleto()
                                                   + " ya tiene una membresía vigente (vence el " + FORMATO.format(m.getFechaFin())
                                                   + "). Use la opción renovar.");
            }
        }
        return registrar(miembro, plan, metodo, hoy, hoy);
    }

    /** Renueva la membresía del miembro (la nueva empieza al terminar la vigente). */
    public Pago renovarMembresia(String dni, String codPlan, MetodoPago metodo)
            throws MiembroNoEncontradoException, MembresiaActivaException, DatosInvalidosException {
        return renovarMembresia(dni, codPlan, metodo, LocalDate.now());
    }

    /**
     * Renueva en la fecha {@code hoy}. Si el miembro tiene una membresía vigente, la nueva
     * empieza el día siguiente a su fin (queda PENDIENTE) para no perder días (RN-06);
     * si no tiene ninguna vigente, empieza hoy.
     *
     * @throws MembresiaActivaException si ya tiene una renovación pendiente
     */
    public Pago renovarMembresia(String dni, String codPlan, MetodoPago metodo, LocalDate hoy)
            throws MiembroNoEncontradoException, MembresiaActivaException, DatosInvalidosException {
        Miembro miembro = buscarMiembro(dni);
        validarNoDadoDeBaja(miembro);
        Plan plan = obtenerPlanActivo(codPlan);
        validarMetodoYFecha(metodo, hoy);

        LocalDate inicio = hoy;
        for (Membresia m : membresiasDe(miembro)) {
            if (!m.estaVigente(hoy)) {
                continue;
            }
            if (hoy.isBefore(m.getFechaInicio())) {
                throw new MembresiaActivaException("El miembro " + miembro.getNombreCompleto()
                                                   + " ya tiene una renovación pendiente que inicia el "
                                                   + FORMATO.format(m.getFechaInicio()) + ".");
            }
            LocalDate diaSiguiente = m.getFechaFin().plusDays(1);
            if (diaSiguiente.isAfter(inicio)) {
                inicio = diaSiguiente;
            }
        }
        return registrar(miembro, plan, metodo, inicio, hoy);
    }

    // ==================================================================
    // Vencimientos (HU-05)
    // ==================================================================

    /** Actualiza el estado de todas las membresías con la fecha de hoy. Devuelve cuántas vencieron ahora. */
    public int actualizarEstadosMembresias() {
        return actualizarEstadosMembresias(LocalDate.now());
    }

    public int actualizarEstadosMembresias(LocalDate hoy) {
        int nuevasVencidas = 0;
        for (Membresia m : membresias) {
            EstadoMembresia antes = m.getEstado();
            m.actualizarEstado(hoy);
            if (antes != EstadoMembresia.VENCIDA && m.getEstado() == EstadoMembresia.VENCIDA) {
                nuevasVencidas++;
            }
        }
        return nuevasVencidas;
    }

    /**
     * Membresías vencidas, ordenadas por fecha de fin. Solo cuenta la última membresía de
     * cada miembro: si ya renovó, su membresía antigua no aparece como vencida.
     * El orden se hace con {@code Ordenamiento.ordenarPorVencimiento} (inserción).
     */
    public ArrayList<Membresia> getMembresiasVencidas() {
        return getMembresiasVencidas(LocalDate.now());
    }

    public ArrayList<Membresia> getMembresiasVencidas(LocalDate hoy) {
        ArrayList<Membresia> lista = new ArrayList<>();
        for (Membresia m : membresias) {
            if (m.estaVencida(hoy) && esUltimaDelMiembro(m)) {
                lista.add(m);
            }
        }
        return ordenarVencimientos(lista);
    }

    /** Membresías que vencen en los próximos {@code dias} días (por defecto se usan 7). */
    public ArrayList<Membresia> getMembresiasProximasAVencer(int dias) {
        return getMembresiasProximasAVencer(dias, LocalDate.now());
    }

    public ArrayList<Membresia> getMembresiasProximasAVencer(int dias, LocalDate hoy) {
        ArrayList<Membresia> lista = new ArrayList<>();
        for (Membresia m : membresias) {
            if (m.venceEnLosProximos(dias, hoy)) {
                lista.add(m);
            }
        }
        return ordenarVencimientos(lista);
    }

    // ==================================================================
    // Usuarios (HU-12)
    // ==================================================================

    /**
     * Agrega un usuario del sistema.
     *
     * @throws DatosInvalidosException si es {@code null} o ya existe uno con ese nombre de usuario
     */
    public void registrarUsuario(Usuario usuario) throws DatosInvalidosException {
        if (usuario == null) {
            throw new DatosInvalidosException("El usuario no puede ser nulo.");
        }
        for (Usuario u : usuarios) {
            if (u.getUsername().equalsIgnoreCase(usuario.getUsername())) {
                throw new DatosInvalidosException("Ya existe el usuario " + usuario.getUsername() + ".");
            }
        }
        usuarios.add(usuario);
    }

    /**
     * Busca el usuario con esas credenciales.
     *
     * @return el usuario autenticado
     * @throws DatosInvalidosException si el usuario o la contraseña son incorrectos
     */
    public Usuario iniciarSesion(String user, String pass) throws DatosInvalidosException {
        for (Usuario u : usuarios) {
            if (u.autenticar(user, pass)) {
                return u;
            }
        }
        throw new DatosInvalidosException("Usuario o contraseña incorrectos.");
    }

    public ArrayList<Usuario> getUsuarios() { return new ArrayList<>(usuarios); }

    // ==================================================================
    // Aviso de pagos y reemplazo de datos (HU-13)
    // ==================================================================

    /**
     * Indica a quién avisar cada vez que se registra un pago nuevo (contratar o renovar),
     * por ejemplo para escribirlo en {@code pagos.bin} y en la base de datos. Es
     * {@code transient}: no se guarda en el respaldo.
     *
     * @param oyente {@code null} para no avisar a nadie
     */
    public void setOyentePagos(Consumer<Pago> oyente) {
        this.oyentePagos = oyente;
    }

    /**
     * Reemplaza todos los datos por los de {@code otro} (por ejemplo, al restaurar un respaldo
     * o cargar desde la base de datos). Se usa en lugar de crear otro objeto porque las
     * pestañas de la ventana guardan una referencia a este. Los usuarios del sistema se
     * conservan si {@code otro} no tiene ninguno.
     */
    public void reemplazarDatos(Gimnasio otro) {
        if (otro == null || otro == this) {
            return;
        }
        nombre = otro.nombre;
        ruc = otro.ruc;
        direccion = otro.direccion;
        miembros.clear();
        miembros.putAll(otro.miembros);
        planes.clear();
        planes.addAll(otro.planes);
        membresias.clear();
        membresias.addAll(otro.membresias);
        pagos.clear();
        pagos.addAll(otro.pagos);
        entrenadores.clear();
        entrenadores.putAll(otro.entrenadores);
        catalogoEjercicios.clear();
        catalogoEjercicios.addAll(otro.catalogoEjercicios);
        if (!otro.usuarios.isEmpty()) {
            usuarios.clear();
            usuarios.addAll(otro.usuarios);
        }
        contadorMembresias = otro.contadorMembresias;
        contadorPagos = otro.contadorPagos;
        contadorRutinas = otro.contadorRutinas;
    }

    // ==================================================================
    // Consultas (copias defensivas)
    // ==================================================================

    public ArrayList<Membresia> getMembresias() { return new ArrayList<>(membresias); }
    public ArrayList<Pago> getPagos() { return new ArrayList<>(pagos); }

    public String getNombre() { return nombre; }
    public String getRuc() { return ruc; }
    public String getDireccion() { return direccion; }

    // ==================================================================
    // Restauración desde la base de datos (HU-14)
    // ==================================================================

    /**
     * Vuelve a agregar una membresía ya guardada con su pago (puede ser {@code null}), sin las
     * validaciones de contratar: lo usa la carga desde la base de datos. Ajusta los
     * contadores para que el siguiente código no se repita.
     */
    public void restaurarMembresia(Membresia membresia, Pago pago) {
        if (membresia == null) {
            return;
        }
        if (pago != null) {
            membresia.setPago(pago);
            pagos.add(pago);
            contadorPagos = Math.max(contadorPagos, numeroDeCodigo(pago.getCodigo()));
        }
        membresia.actualizarEstado(LocalDate.now());
        membresias.add(membresia);
        membresia.getMiembro().agregarMembresia(membresia);
        contadorMembresias = Math.max(contadorMembresias, numeroDeCodigo(membresia.getCodigo()));
    }

    /**
     * Vuelve a agregar una rutina guardada al historial de su miembro (en orden de código).
     * Si la rutina estaba archivada, la actual del miembro no cambia.
     */
    public void restaurarRutina(Rutina rutina) {
        if (rutina == null || rutina.getMiembro() == null) {
            return;
        }
        Miembro m = rutina.getMiembro();
        if (rutina.isActiva()) {
            m.asignarRutina(rutina);
        } else {
            m.agregarRutinaArchivada(rutina);
        }
        contadorRutinas = Math.max(contadorRutinas, numeroDeCodigo(rutina.getCodigo()));
    }

    /**
     * Vuelve a asignar un entrenador a un miembro sin exigir membresía activa (la asignación
     * ya fue válida cuando se hizo). Lo usa la carga desde la base de datos.
     *
     * @throws EntrenadorSinCupoException si el entrenador ya tiene 15 miembros
     */
    public void restaurarAsignacion(Miembro miembro, Entrenador entrenador) throws EntrenadorSinCupoException {
        if (miembro == null || entrenador == null || miembro.getEntrenador() == entrenador) {
            return;
        }
        entrenador.asignarMiembro(miembro);
        miembro.setEntrenador(entrenador);
    }

    /** Número de un código como "P0012" o "MB0003" (0 si no tiene dígitos). */
    private static int numeroDeCodigo(String codigo) {
        String digitos = codigo == null ? "" : codigo.replaceAll("\\D", "");
        return digitos.isEmpty() ? 0 : Integer.parseInt(digitos);
    }

    // ==================================================================
    // Métodos privados de apoyo
    // ==================================================================

    /** Crea la membresía y su pago, y los guarda. Se llama solo cuando todas las validaciones pasaron. */
    private Pago registrar(Miembro miembro, Plan plan, MetodoPago metodo, LocalDate inicio, LocalDate hoy) {
        boolean primeraVez = miembro.esPrimeraMembresia();

        Membresia membresia = new Membresia(String.format("MB%04d", contadorMembresias + 1), miembro, plan, inicio);
        membresia.actualizarEstado(hoy);
        Pago pago = new Pago(String.format("P%04d", contadorPagos + 1), membresia, metodo, primeraVez, hoy);
        membresia.setPago(pago);

        contadorMembresias++;
        contadorPagos++;
        membresias.add(membresia);
        pagos.add(pago);
        miembro.agregarMembresia(membresia);
        if (oyentePagos != null) {
            oyentePagos.accept(pago);
        }
        return pago;
    }

    private Plan obtenerPlanActivo(String codPlan) throws DatosInvalidosException {
        Plan plan = buscarPlan(codPlan);
        if (plan == null) {
            throw new DatosInvalidosException("No existe el plan " + codPlan);
        }
        if (!plan.isActivo()) {
            throw new DatosInvalidosException("El plan " + plan.getNombre() + " está desactivado.");
        }
        return plan;
    }

    private void validarNoDadoDeBaja(Miembro miembro) throws DatosInvalidosException {
        if (!miembro.isActivo()) {
            throw new DatosInvalidosException("El miembro " + miembro.getNombreCompleto() + " está dado de baja.");
        }
    }

    private void validarMetodoYFecha(MetodoPago metodo, LocalDate hoy) throws DatosInvalidosException {
        if (metodo == null) {
            throw new DatosInvalidosException("Debe elegir un método de pago.");
        }
        if (hoy == null) {
            throw new DatosInvalidosException("La fecha no puede ser nula.");
        }
    }

    private ArrayList<Membresia> membresiasDe(Miembro miembro) {
        ArrayList<Membresia> lista = new ArrayList<>();
        for (Membresia m : membresias) {
            if (m.getMiembro().equals(miembro)) {
                lista.add(m);
            }
        }
        return lista;
    }

    private boolean tieneMembresiaVigente(Miembro miembro, LocalDate hoy) {
        for (Membresia m : membresiasDe(miembro)) {
            if (m.estaVigente(hoy)) {
                return true;
            }
        }
        return false;
    }

    /** True si no hay otra membresía (no cancelada) del mismo miembro que termine después. */
    private boolean esUltimaDelMiembro(Membresia m) {
        for (Membresia otra : membresias) {
            if (otra != m
                && otra.getMiembro().equals(m.getMiembro())
                && otra.getEstado() != EstadoMembresia.CANCELADA
                && otra.getFechaFin().isAfter(m.getFechaFin())) {
                return false;
            }
        }
        return true;
    }

    /**
     * Ordena por fecha de fin con la inserción de {@code Ordenamiento} (lista a arreglo y de vuelta).
     * Devuelve una lista nueva; la recibida no se modifica.
     */
    private ArrayList<Membresia> ordenarVencimientos(ArrayList<Membresia> lista) {
        Membresia[] arreglo = lista.toArray(new Membresia[0]);
        Ordenamiento.ordenarPorVencimiento(arreglo, arreglo.length);
        ArrayList<Membresia> ordenada = new ArrayList<>();
        for (Membresia m : arreglo) {
            ordenada.add(m);
        }
        return ordenada;
    }
}