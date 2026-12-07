# GymPro — Diapositivas y guion de la presentación final

Presentación del lunes 07/12/2026 · Duración objetivo: **15 minutos** (8 de exposición y 7 de demo) + preguntas
Expositores: David Rodrigo Jove Choquecota (I2, SM) y Eydan Fabricio Mayna Mollapaza (I3, PO)

Este archivo tiene el contenido de las **12 diapositivas** (título, texto e imagen sugerida), las notas del expositor, el guion de la demo y el plan B. Las capturas están en `capturas/`.

---

## Diapositivas

### 1. Portada · David · 30 s
- **GymPro — Sistema de Administración de un Gimnasio**
- Desarrollo de Software Orientado a Objetos (2501211) · UNSA 2026-B
- Equipo *Los terrores del ArrayList*: David Jove (SM) · Eydan Mayna (PO)
- Imagen: `capturas/sprint4/S4_dashboard.png`

### 2. El problema · Eydan · 45 s
- Un gimnasio lleva miembros, planes, pagos y rutinas en cuadernos y hojas de cálculo.
- Problemas: no se sabe quién está por vencer, los pagos no cuadran y no hay reportes de ingresos.
- **Objetivo**: una aplicación de escritorio en Java que gestione todo eso y no pierda los datos.

### 3. Qué hace GymPro · David · 45 s
- 3 roles: administrador, recepcionista y entrenador; cada uno ve solo lo suyo.
- Miembros (regular, estudiante, corporativo) · planes mensual, trimestral y anual con descuentos · pagos con recargo por método.
- Entrenadores con especialidades y cupo de 15 · rutinas de hasta 20 ejercicios.
- Dashboard y reportes con gráficos · datos en archivos y en base de datos.

### 4. Diseño orientado a objetos · Eydan · 1 min
- Imagen: diagrama UML final (`Diagramas_UML/Diagrama_UML_Gimnasio_Simplificado.svg`).
- **Herencia y polimorfismo**: `Persona` → `Miembro` (abstracta) → `MiembroRegular`, `MiembroEstudiante`, `MiembroCorporativo`; `Plan` → `PlanMensual`, `PlanTrimestral`, `PlanAnual`.
- **Interfaces**: `Descontable`, `Reportable`, `Persistencia` (la implementan `PersistenciaObjetos` y `PersistenciaBD`).
- **Fachada**: `Gimnasio` concentra las reglas de negocio; la GUI solo la llama.

### 5. Temas del sílabo aplicados · David · 1 min
| Tema | Dónde |
|---|---|
| Arreglos 1D y 2D | `Rutina` (20 ejercicios), disponibilidad 7×3 del entrenador, matriz de ingresos 12×3 |
| Colecciones | `HashMap` de miembros por DNI y conteo de planes; `ArrayList` de pagos |
| Excepciones propias | `MembresiaActivaException`, `EntrenadorSinCupoException`, `RutinaLlenaException`, `PersistenciaException` |
| Ordenamiento y búsqueda | `Ordenamiento`, `Busqueda` binaria por DNI, `Comparable` |
| GUI Swing | `JTabbedPane`, `JTable`, `JSpinner`, `JFileChooser`, eventos y `WindowListener` |
| Archivos | CSV (texto), `pagos.bin` (`DataOutputStream`), respaldo `.dat` (`ObjectOutputStream`) |
| Base de datos | JDBC + SQLite, `PreparedStatement`, Singleton y transacciones |

### 6. Interfaz gráfica · David · 45 s
- Imagen: `capturas/sprint3/HG-01_miembros_colores.png`
- Pestañas por rol, búsqueda en vivo, colores por estado, desglose del pago al instante, barra de estado con reloj y estado de la BD.

### 7. Reportes y gráficos · David · 45 s
- Imagen: `capturas/sprint4/S4_reportes_matriz.png`
- Ingresos entre dos fechas, matriz de 12 meses × 3 tipos de plan con totales y ranking de planes con `HashMap`.
- Gráfico de barras dibujado con `paintComponent` (sin librerías) y exportación a `.txt`.

### 8. Persistencia: archivos · Eydan · 45 s
- CSV de miembros: importar y exportar; las líneas con error se informan y **no detienen** la importación.
- `pagos.bin` con cada pago y respaldo completo `respaldo_gympro.dat`.
- Al cerrar se pregunta si se desea guardar.

### 9. Persistencia: base de datos · Eydan · 1 min
- SQLite: no necesita servidor; el archivo `datos/gympro.db` y sus tablas se crean solos con `sql/gympro.sql`.
- `ConexionBD` (Singleton) y un DAO por entidad, todos con `PreparedStatement`.
- **Transacción**: contratar membresía + pago → `commit` o `rollback`.
- Si la BD no está disponible: **modo sin conexión** con el `.dat` y aviso al usuario.

### 10. Scrum · David · 45 s
- 4 sprints · puntos comprometidos: 18, 19, 19 y 38 (el Sprint 4 une dos sprints).
- Ramas por historia, Pull Requests con revisión cruzada, actas de review y retrospectiva.
- Riesgo que ocurrió: un integrante dejó el proyecto el 27/11; se repartieron sus tareas y se aplicó la línea de corte.

### 11. Demo · ambos · 7 min
- (Diapositiva solo con el título «Demostración»; ver el guion abajo.)

### 12. Lecciones y cierre · ambos · 45 s
- Lo que funcionó: diseñar el modelo antes de la GUI; revisar el código del otro en cada PR.
- Lo que haríamos distinto: integrar la persistencia antes; pruebas automáticas desde el Sprint 1.
- Extensiones posibles: control de asistencia con QR, notificaciones de vencimiento y versión web.
- **¿Preguntas?**

---

## Guion de la demostración (7 min)

**Preparación (antes de empezar):** proyecto abierto en IntelliJ, Maven recargado, datos de prueba cargados (HT-05), `docs/demo/miembros_demo.csv` a mano, ventana a pantalla completa. Borrar los `.txt` de `reportes/` de ensayos anteriores.

| # | Quién | Acción | Qué decir |
|---|---|---|---|
| 1 | David | Ejecutar `Main`, ingresar `admin` / `admin123`. Señalar la barra de estado: «Datos cargados desde la base de datos» y **BD: conectada**. | «Los datos de la sesión anterior se cargaron solos desde SQLite.» |
| 2 | David | **Dashboard**: leer las tarjetas (activos, por vencer, vencidos, ingresos del mes) y la tabla de vencimientos. | «Aquí la recepcionista ve a quién llamar para renovar.» |
| 3 | Eydan | **Miembros → Nuevo**: registrar un estudiante. Mostrar un error (DNI de 7 dígitos) y corregirlo. | «Las validaciones lanzan excepciones propias y el programa no se cae.» |
| 4 | Eydan | **Planes y Pagos**: buscar su DNI, plan trimestral, cambiar Efectivo ↔ Tarjeta para ver el recargo y **Registrar pago**. | «El pago se guardó en una transacción en la BD, se agregó a `pagos.bin` y se generó el comprobante.» |
| 5 | Eydan | Abrir `reportes/comprobante_Pxxxx.txt` y **Archivo → Ver pagos registrados (pagos.bin)**. | «Archivo de texto y archivo binario.» |
| 6 | David | **Rutinas**: elegir al miembro, crear una rutina, agregar 3 ejercicios, **Ordenar por día** y **Exportar rutina**; abrir el `.txt`. | «Arreglo de 20 posiciones; al llegar al tope lanza `RutinaLlenaException`.» |
| 7 | David | **Reportes**: periodo 01/11 al 30/11, **Consultar** y **Exportar .txt**; mostrar la matriz y el ranking de planes. | «Matriz 12×3 y gráfico dibujado con `paintComponent`.» |
| 8 | Eydan | **Archivo → Importar miembros (CSV)** con `docs/demo/miembros_demo.csv`. | «Se importan 4 miembros; 3 líneas tienen errores (tipo VIP, DNI corto, fecha mal escrita): se informan y la importación sigue.» |
| 9 | Eydan | **Salir** → «¿Desea guardar los cambios?» → **Sí**. Volver a ejecutar e ingresar. | «Cerramos y abrimos: no se perdió nada.» Mostrar el miembro nuevo y el pago. |
| 10 | David | **Archivo → Cerrar sesión**, entrar como `entrenador`. | «El entrenador solo ve Miembros y Rutinas: no ve los ingresos.» |

---

## Plan B

| Si falla… | Hacer |
|---|---|
| La base de datos (no conecta o falta el driver) | Seguir: el programa arranca en **modo sin conexión** con el `.dat`. Explicarlo como parte del diseño (HU-14). |
| La computadora de la presentación (sin JDK o sin Maven) | Usar la laptop de David o reproducir el **video de respaldo** (HT-07). |
| Un dato de la demo | **Archivo → Restaurar respaldo** con el `.dat` del ensayo. |

## Pendientes para el ensayo del domingo 06/12

- [x] Pasar estas 12 diapositivas a PowerPoint con las capturas indicadas: `docs/Presentacion_GymPro.pptx` (notas del expositor en cada diapositiva).
- [ ] Ensayo completo cronometrado (meta: 15 min).
- [ ] Grabar el video de respaldo de la demo (ambos).
- [ ] Probar el programa en la computadora de la presentación.
