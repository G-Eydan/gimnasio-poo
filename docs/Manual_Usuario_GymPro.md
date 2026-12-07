# GymPro — Manual de usuario

Proyecto final del curso *Desarrollo de Software Orientado a Objetos* (2501211) — UNSA 2026-B
Versión `v1.0` (Sprint 4)

Este manual explica cómo usar GymPro desde la interfaz gráfica. Para compilar y ejecutar el programa, ver el [README](../README.md).

---

## Índice

1. [Iniciar sesión](#1-iniciar-sesión)
2. [La ventana principal](#2-la-ventana-principal)
3. [Dashboard](#3-dashboard)
4. [Miembros](#4-miembros)
5. [Planes y Pagos](#5-planes-y-pagos)
6. [Entrenadores](#6-entrenadores)
7. [Rutinas](#7-rutinas)
8. [Reportes](#8-reportes)
9. [Menú Archivo: guardar, CSV y respaldos](#9-menú-archivo-guardar-csv-y-respaldos)
10. [Menú Base de datos](#10-menú-base-de-datos)
11. [Dónde se guardan los datos](#11-dónde-se-guardan-los-datos)
12. [Mensajes de error frecuentes](#12-mensajes-de-error-frecuentes)

---

## 1. Iniciar sesión

Al abrir el programa aparece la ventana **Iniciar sesión**. Usuarios de prueba:

| Usuario | Contraseña | Rol | Qué puede usar |
|---|---|---|---|
| `admin` | `admin123` | Administrador | Todo: las 6 pestañas y los menús Archivo y Base de datos |
| `recepcion` | `recepcion123` | Recepcionista | Dashboard, Miembros y Planes y Pagos |
| `entrenador` | `entrenador123` | Entrenador | Miembros y Rutinas (no ve los reportes de ingresos) |

Si el usuario o la contraseña son incorrectos aparece un mensaje y se puede volver a intentar.

## 2. La ventana principal

![Ventana principal con el menú Archivo abierto](../capturas/sprint4/S4_menu_archivo.png)

- **Arriba**: los menús **Archivo**, **Base de datos** (solo administrador) y **Ayuda**. Cada menú se abre también con `Alt` + la letra subrayada.
- **Centro**: una pestaña por módulo. Al cambiar de pestaña, los datos se recargan solos (un miembro registrado en *Miembros* aparece enseguida en *Rutinas*).
- **Abajo** (barra de estado): usuario y rol, el último mensaje del sistema (por ejemplo, «Pago P0012 registrado»), el estado de la base de datos (**BD: conectada** en verde o **BD: sin conexión (.dat)** en naranja) y la fecha y hora.

Atajos: `Ctrl+S` guarda todo y `Ctrl+Q` sale.

## 3. Dashboard

![Dashboard](../capturas/sprint4/S4_dashboard.png)

Resumen del día, que se recalcula cada vez que se abre la pestaña:

- **Tarjetas**: miembros activos (verde), membresías por vencer en los próximos 7 días (amarillo), membresías vencidas (rojo), ingresos del mes actual y total de miembros registrados.
- **Ingresos por mes**: gráfico de barras del año actual.
- **Planes más solicitados**: cuántas membresías se contrataron de cada plan.
- **Membresías que vencen en los próximos 7 días**: a quién llamar para renovar.

## 4. Miembros

- **Nuevo**: registra un miembro *Regular*, *Estudiante* (universidad y código) o *Corporativo* (empresa y RUC). El DNI debe tener 8 dígitos, el teléfono 9 y el email una `@`. El peso (20–300 kg) y la altura (0.5–2.5 m) son opcionales; con ambos, la **ficha** muestra el IMC.
- **Editar**: cambia los datos (no el DNI ni el tipo).
- **Dar de baja**: baja lógica; el miembro queda en gris y no se borra.
- **Ver ficha** (o doble clic): estado, vencimiento, días restantes e historial de membresías.
- **Buscar**: filtra en vivo por DNI o nombre. El combo filtra por estado.

Colores de las filas: verde = activo, amarillo = por vencer, rojo = vencido, blanco = sin membresía, gris = dado de baja.

## 5. Planes y Pagos

1. **Crear plan**: tipo (mensual, trimestral o anual), código, nombre y precio mensual.
2. **Contratar o renovar**: escribir el DNI y pulsar **Buscar**, elegir el plan y el método de pago. El desglose (importe, descuento, matrícula, recargo y total) se actualiza al instante.
3. **Registrar pago**: muestra el comprobante. Además, de forma automática:
   - se guarda el comprobante en `reportes/comprobante_Pxxxx.txt`;
   - el pago se agrega al archivo binario `datos/pagos.bin`;
   - si la base de datos está conectada, la membresía y el pago se guardan juntos en una transacción (o se guardan los dos o ninguno).

Si el miembro ya tiene una membresía vigente, el sistema ofrece **renovarla**: la nueva empieza el día siguiente al vencimiento actual.

## 6. Entrenadores

- Registrar un entrenador con especialidades, turno y disponibilidad semanal (grilla de 7 días × 3 turnos).
- Filtrar por especialidad.
- **Asignar miembro**: solo miembros con membresía activa; cada entrenador atiende como máximo 15.

## 7. Rutinas

![Rutinas](../capturas/sprint4/S4_rutinas_exportar.png)

1. Elegir un miembro con membresía activa.
2. **Nueva rutina**: nombre y objetivo. La rutina anterior pasa al historial.
3. Elegir un ejercicio del catálogo (se puede filtrar por grupo muscular), indicar día, series (1–10), repeticiones (1–50), peso y descanso, y pulsar **Agregar**. Una rutina tiene como máximo 20 ejercicios (barra inferior).
4. **Quitar** borra el ejercicio seleccionado; **Ordenar por día** ordena la tabla de lunes a domingo.
5. **Exportar rutina** guarda la rutina en `reportes/rutina_Mxxxx.txt`, agrupada por día, lista para imprimir o enviar al miembro.

## 8. Reportes

Solo para el administrador. Tiene tres secciones:

**Ingresos del periodo**: elegir las fechas **Desde** y **Hasta** y pulsar **Consultar** (o **Este mes**). La tabla lista los pagos del periodo y abajo aparece el total.

![Reportes: ingresos del periodo](../capturas/sprint4/S4_reportes_periodo.png)

**Por mes y tipo de plan**: tabla de 12 meses × 3 tipos de plan con totales por fila y columna, y gráfico de barras de los ingresos de cada mes. El año se cambia con el selector **Año**.

![Reportes: matriz por mes y tipo de plan](../capturas/sprint4/S4_reportes_matriz.png)

**Planes más solicitados**: ranking de planes con la cantidad de membresías y el porcentaje, con su gráfico.

![Reportes: planes más solicitados](../capturas/sprint4/S4_reportes_planes.png)

**Exportar .txt** (en *Ingresos del periodo*) guarda en un archivo de texto el reporte del periodo elegido, la matriz del año y el ranking de planes. Por defecto se propone `reportes/reporte_ingresos_AAAAMMDD_AAAAMMDD.txt`.

## 9. Menú Archivo: guardar, CSV y respaldos

| Opción | Qué hace |
|---|---|
| **Guardar** (`Ctrl+S`) | Guarda todo en el respaldo `datos/respaldo_gympro.dat` y, si hay conexión, en la base de datos. |
| **Importar miembros (CSV)…** | Lee un archivo `.csv` y registra los miembros. Las líneas con errores (tipo desconocido, DNI inválido o repetido, fecha mal escrita) **no detienen la importación**: al final se muestra cuántos se importaron y qué líneas fallaron y por qué. |
| **Exportar miembros (CSV)…** | Guarda todos los miembros en un `.csv` (por defecto `datos/miembros.csv`). |
| **Respaldar (.dat)** | Guarda una copia completa de los datos en `datos/respaldo_gympro.dat`. |
| **Restaurar respaldo** | Reemplaza los datos actuales por los del respaldo (pide confirmación). |
| **Ver pagos registrados (pagos.bin)** | Muestra los pagos guardados en el archivo binario. |
| **Cerrar sesión** | Vuelve a la ventana de inicio de sesión. |
| **Salir** (`Ctrl+Q`) | Pregunta **¿Desea guardar los cambios antes de salir?**: *Sí* guarda y cierra, *No* cierra sin guardar y *Cancelar* vuelve al programa. Lo mismo ocurre con la **X** de la ventana. |

Formato del CSV (separado por `;`, con encabezado; la fecha va como `AAAA-MM-DD`):

```
tipo;dni;nombres;apellidos;fechaNac;telefono;email;peso;altura;extra1;extra2
REGULAR;81111111;Ana;Ruiz;1999-02-03;987654321;ana@correo.com;62.5;1.65;;
ESTUDIANTE;82222222;Luis;Paz;2003-05-10;;;70;1.78;UNSA;20231234
CORPORATIVO;83333333;Eva;Lima;;;;;;ACME SAC;20123456789
```

- `peso` (kg) y `altura` (m) son opcionales: si se dejan vacíos quedan sin registrar. Se acepta punto o coma decimal.
- En `extra1` y `extra2` van la universidad y el código (estudiante) o la empresa y el RUC (corporativo).
- También se puede importar el formato anterior, sin peso ni altura (`tipo;dni;nombres;apellidos;fechaNac;telefono;email;extra1;extra2`).

## 10. Menú Base de datos

![Menú Base de datos](../capturas/sprint4/S4_menu_base_datos.png)

GymPro usa una base de datos **SQLite** guardada en el archivo `datos/gympro.db`. No hace falta instalar un servidor: el archivo y sus tablas se crean solos la primera vez, con el script `sql/gympro.sql`.

| Opción | Qué hace |
|---|---|
| **Conectar** | Abre la conexión. Si falla, se explica el motivo y se sigue trabajando con el respaldo `.dat`. |
| **Sincronizar (guardar todo)** | Escribe en la base de datos todos los datos que hay en memoria. |
| **Cargar desde la base de datos** | Reemplaza los datos en memoria por los de la base de datos (pide confirmación). |
| **Desconectar (modo sin conexión)** | Cierra la conexión; desde ese momento solo se guarda en el `.dat`. |

## 11. Dónde se guardan los datos

| Archivo | Contenido | Cuándo se escribe |
|---|---|---|
| `datos/gympro.db` | Base de datos SQLite (miembros, entrenadores, planes, membresías, pagos, ejercicios y rutinas) | Al registrar un pago (transacción), al guardar, al sincronizar y al salir guardando |
| `datos/respaldo_gympro.dat` | Copia completa de los datos (objetos serializados) | Al guardar, al respaldar y al salir guardando |
| `datos/pagos.bin` | Registro binario de cada pago (código, DNI, fecha, total y método) | Al registrar cada pago |
| `datos/miembros.csv` | Miembros en texto | Al exportar el CSV |
| `reportes/comprobante_Pxxxx.txt` | Comprobante de cada pago | Al registrar cada pago |
| `reportes/rutina_Mxxxx.txt` | Rutina del miembro | Al pulsar **Exportar rutina** |
| `reportes/reporte_ingresos_….txt` | Reporte de ingresos | Al pulsar **Exportar .txt** en Reportes |

**Al abrir el programa** los datos se cargan solos: primero de la base de datos (si responde y tiene datos); si no, del respaldo `.dat`. La barra de estado indica de dónde se cargaron. Si la base de datos no está disponible, el programa funciona igual en **modo sin conexión** con el respaldo `.dat`.

## 12. Mensajes de error frecuentes

| Mensaje | Qué hacer |
|---|---|
| «El DNI debe tener exactamente 8 dígitos numéricos.» | Corregir el DNI. |
| «Ya existe un miembro con DNI …» | Ese miembro ya está registrado; buscarlo en *Miembros*. |
| «… ya tiene una membresía vigente … Use la opción renovar.» | Aceptar la renovación que ofrece el sistema. |
| «Solo se crean rutinas a miembros con membresía activa (RN-11).» | Contratar o renovar primero la membresía del miembro. |
| «El entrenador … ya tiene 15 miembros» | Asignar el miembro a otro entrenador. |
| «Base de datos no disponible: se trabaja con el respaldo .dat.» | El programa sigue funcionando; los datos se guardan en el `.dat`. Probar **Base de datos → Conectar** más tarde. |
| «Línea N: …» al importar un CSV | Esa línea no se importó; corregirla en el archivo e importar de nuevo (los DNI ya registrados se informan como repetidos). |
