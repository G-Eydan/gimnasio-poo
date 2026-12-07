# Sprint 4 — Burndown y registro de integración

**Periodo:** sábado 28/11/2026 al domingo 06/12/2026, con el cierre el lunes 07/12 · **Compromiso:** 38 puntos (HU-13 5, HU-10 8, HU-11 3, HU-14 8, HU-09 3, HT-05 2, HT-06 3, HT-07 3, HU-15 3) · **Versión:** `v1.0`

Solo se descuentan las historias **completas** (todas sus tareas fusionadas en `develop2` y verificadas). Las horas son de Perú (UTC−5).

| Día | sáb 28 | dom 29 | lun 30 | mar 01 | mié 02 | jue 03 | vie 04 | sáb 05 | dom 06 | lun 07 |
|---|---|---|---|---|---|---|---|---|---|---|
| Ideal | 38 | 33 | 29 | 24 | 19 | 14 | 10 | 5 | 0 | 0 |
| Real | 38 | 38 | 38 | 38 | 38 | 38 | 38 | 38 | 6 | 3 |

```mermaid
xychart-beta
    title "Burndown Sprint 4"
    x-axis [sab28, dom29, lun30, mar01, mie02, jue03, vie04, sab05, dom06, lun07]
    y-axis "Puntos restantes" 0 --> 38
    line [38, 33, 29, 24, 19, 14, 10, 5, 0, 0]
    line [38, 38, 38, 38, 38, 38, 38, 38, 6, 3]
```

**Lectura:** la línea real se quedó plana hasta el sábado 05/12. Ese día se abrieron los primeros PR: #64 y #65 de I3, y #67 a #74 de I2, una rama por historia. El domingo 06/12 se fusionaron y completaron HU-13, HU-10, HU-11, HU-14, HU-09, HU-15 y HT-05 (32 puntos). El lunes 07/12 se cerró HT-06. Los 3 puntos que quedan son de HT-07, que salió del sprint (ver el acta de review). La revisión de mitad de sprint del martes 01/12 no tenía PR que mirar, así que no se aplicó la línea de corte, y al final no hizo falta.

## Integración en `develop2`

| PR | Historia · tarea | Autor | Revisión | Fusionó | Issue |
|---|---|---|---|---|---|
| #64 | HU-13 · T1 CSV y T2 `.dat` / `pagos.bin` | I3 | Aprobado por I2 | I3 | #75, #76 |
| #65 | HU-14 · T1–T4 script, `ConexionBD`, DAOs y transacción | I3 | Aprobado por I2 | I3 | #83–#86 |
| #67 | HU-14 · fix carga completa desde la BD | I2 | Aprobado por I3 | I2 | #87 |
| #68 | HU-10 · T1–T3 reportes, gráfico y panel | I2 | **Comentado** por I3 (sin aprobación) | I2 | #78–#80 |
| #69 | HU-11 · T1–T2 (fusionado en la rama de HU-10 por error) | I2 | **Comentado** por I3 | I2 | #81, #82 |
| #70 | HU-13 · T3 menú Archivo y guardar al salir | I2 | **Comentado** por I3 (sin aprobación) | I2 | #77 |
| #71 | HU-14 · T5 menú Base de datos y modo sin conexión | I2 | Aprobado por I3 | I2 | #88 |
| #72 | HU-15 · T1 comprobante y rutina | I2 | Aprobado por I3 | I2 | #97 |
| #73 | HT-06 · T3 manual de usuario | I2 | Aprobado por I3 | I2 | #93 |
| #99 | HU-11 · reintegración de #69 en `develop2` | I2 | Aprobado por I3 | I2 | #81, #82 |
| #98 | HU-09 · T1 historial | I3 | Aprobado por I2 | I3 | #89 |
| #100 | HT-05 · T1 datos de prueba | I3 | Aprobado por I2 | I3 | #90 |
| #102 | RF-01 / RF-07 peso, altura e IMC (fuera del backlog) | I2 (con código de I3) | **Sin revisión** | I2 | — |
| #101 | HT-06 · T1–T2 README, especificación y UML | I3; correcciones de I2 | Cambios pedidos dos veces; I2 corrigió y aprobó | I2 | #91, #92 |

**Cerrados sin fusionar:** #66 (un solo PR con todo; se reemplazó por un PR por historia) y #74 (HT-07, fuera del sprint).

## Verificación final

- Compila con `javac --release 17 -Xlint:all`.
- `PruebasLogicaNegocio`: **135 correctas, 0 con fallo** (igual que al inicio: el sprint no agregó pruebas automáticas; lo nuevo se probó con pruebas de integración descritas en cada PR).
- Guardar → cerrar → abrir con BD, sin driver (modo `.dat`) y con una BD de la versión anterior: sin pérdida ni duplicados.
