# Sprint 4 — Acta de Sprint Review

**Fecha:** lunes 07/12/2026 · **Versión:** `v1.0`
**Asistentes:** David Jove (I2, Scrum Master) y Eydan Mayna (I3, Product Owner), de forma asíncrona en las revisiones de los PR.
**Aceptación:** la registró I2 por encargo del PO, contra los criterios de aceptación de cada historia y las pruebas de cada PR. Queda **sujeta a la confirmación de I3**.

**Objetivo del sprint:** "Que los datos no se pierdan (archivos y base de datos), que el administrador tenga reportes y gráficos de ingresos, y presentar el producto pulido el lunes 07/12."
**Resultado:** objetivo de producto cumplido. La parte de la presentación (HT-07) se saca del sprint porque el docente cambió la forma de presentar el proyecto; se hará con las nuevas indicaciones.

## Historias

| Historia | Pts | Resultado | PR | Observación |
|---|---|---|---|---|
| HU-13 Respaldo, importación y exportación | 5 | Aceptada | #64 (I3), #70 (I2) | CSV con separador `;` (las líneas con error se informan y la importación sigue), `pagos.bin` con `DataOutputStream`, respaldo `.dat` con `ObjectOutputStream`, menú Archivo y «¿Desea guardar?» al salir. |
| HU-10 Ingresos por periodo con gráficos | 8 | Aceptada | #68 (I2) | `ServicioReportes`: ingresos entre fechas, por mes y matriz 12 × 3; `GraficoBarras` con `paintComponent`; pestaña Reportes con `JSpinner`, `JTable` y exportar `.txt`. |
| HU-11 Planes más solicitados | 3 | Aceptada | #69 → #99 (I2) | Conteo con `HashMap` y ranking con porcentaje; Dashboard con tarjetas, gráficos y vencimientos a 7 días. #69 se fusionó en la rama de HU-10 y no llegó a `develop2`; se reintegró con #99. |
| HU-14 Base de datos | 8 | Aceptada | #65 (I3), #67, #71 (I2) | SQLite con `ConexionBD` (Singleton), un DAO por entidad con `PreparedStatement` y transacción `commit`/`rollback` al contratar. #67 corrige la carga completa (códigos, membresías, pagos, rutinas y asignaciones). #71 agrega el menú Base de datos y el modo sin conexión. |
| HU-09 Historial de rutinas | 3 | Aceptada | #98 (I3) | Pestaña interna Historial con fecha y estado; al elegir una rutina se ven sus ejercicios. |
| HT-05 Datos de prueba | 2 | Aceptada | #100 (I3) | 20 miembros, 3 entrenadores, 3 planes, 35 pagos en 5 meses, 15 ejercicios y 5 rutinas, con casos activos, por vencer y vencidos. No duplica al reiniciar. |
| HT-06 Documentación final | 3 | Aceptada | #73 (I2), #101 (I3 + I2) | Manual de usuario con capturas; README con la BD y el driver; especificación (secciones 11 y 12) y UML v1.0. |
| HU-15 Comprobante y rutina en `.txt` | 3 | Aceptada | #72 (I2) | `reportes/comprobante_Pxxxx.txt` al registrar un pago y botón «Exportar rutina». |
| HT-07 Presentación | 3 | **Fuera del sprint** | — | El docente cambió la forma de presentar; #74 (diapositivas y guion) se cerró sin fusionar. |

Además, fuera del backlog del sprint: **#102** completa RF-01 y RF-07 (peso, altura e IMC del miembro), con migración de la BD y CSV compatible con el formato anterior.

**Puntos aceptados:** 35 de 38 comprometidos (HT-07 fuera del sprint). La línea de corte (32 puntos) no hizo falta.

## Criterios de aceptación

| Historia | Criterio | Cumple |
|---|---|---|
| HU-13 | Exportar e importar CSV; una línea con error se informa y no detiene la importación | ✔ |
| HU-13 | Cada pago se agrega a `pagos.bin` y se puede leer | ✔ |
| HU-13 | Respaldo y restauración completos en `.dat` | ✔ |
| HU-13 | Al cerrar pregunta si se guardan los cambios (Sí / No / Cancelar) | ✔ |
| HU-10 | Ingresos entre dos fechas, por mes y matriz 12 × 3 con totales | ✔ |
| HU-10 | Gráfico de barras con `paintComponent`, sin librerías | ✔ |
| HU-10 | Exportar el reporte a `.txt` | ✔ |
| HU-11 | Conteo por plan con `HashMap`, ranking ordenado y porcentaje | ✔ |
| HU-11 | Dashboard con activos, por vencer, vencidos e ingresos del mes | ✔ |
| HU-14 | Tablas creadas por `sql/gympro.sql`; todas las consultas con `PreparedStatement` | ✔ |
| HU-14 | Membresía y pago en una transacción (`commit` / `rollback`) | ✔ |
| HU-14 | Guardar → cerrar → abrir conserva códigos, pagos, rutinas y asignaciones | ✔ |
| HU-14 | Sin BD el programa arranca con el `.dat` y lo avisa | ✔ |
| HU-09 | Se listan las rutinas del miembro con fecha y estado; al elegir una se ven sus ejercicios | ✔ |
| HT-05 | Cantidades mínimas y casos vencidos, por vencer y activos | ✔ |
| HT-06 | README, especificación, UML y manual coinciden con el código | ✔ |
| HU-15 | Registrar un pago crea su comprobante; exportar rutina genera un `.txt` legible | ✔ |

## Verificación realizada

Sobre `develop2` final (después de #101):

1. Compila con `javac --release 17 -Xlint:all` (solo queda el aviso `this-escape` de `PersistenciaException`).
2. `PruebasLogicaNegocio`: **135 correctas, 0 con fallo**.
3. Carpeta sin datos → se cargan los datos de prueba → guardar → nueva ejecución en otra JVM: «Datos cargados desde la base de datos» con 20 miembros y 35 pagos, sin duplicar.
4. Sin el driver SQLite: arranca en modo sin conexión con el `.dat` y los mismos datos.
5. Una `gympro.db` creada con la versión anterior se abre sin errores; la migración agrega `peso` y `altura`.
6. CSV en el formato anterior y en el nuevo: se importan; las líneas con fecha o peso inválidos se informan con su motivo.
7. Historial de rutinas: un miembro con 2 rutinas muestra la archivada y la activa con sus ejercicios.

Capturas en `capturas/sprint4/`.

## Cambios al backlog
- **HT-07** (3 pts) sale del sprint y se hará después con las nuevas indicaciones del docente.
- **RF-01 / RF-07** (peso, altura e IMC), que estaban pendientes desde el diseño, se completaron con #102.
- Queda solo en el diseño (blancas en el UML): `Formato`, `GeneradorCodigo`, `Miembro.fechaRegistro` y el código, equipo y descripción de `Ejercicio`.
- `develop` sigue sin recibir lo integrado en `develop2` desde el Sprint 3; la versión final va de `develop2` a `main` con el tag `v1.0`.
