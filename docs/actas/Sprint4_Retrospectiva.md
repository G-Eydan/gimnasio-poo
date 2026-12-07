# Sprint 4 — Retrospectiva final

**Fecha:** lunes 07/12/2026 · **Modera:** David Jove (I2, Scrum Master)
**Participantes:** David Jove (I2) y Eydan Mayna (I3). Los hechos salen del historial de GitHub; las conclusiones quedan abiertas a que I3 las complete.

## ¿Se cumplió la mejora del Sprint 3?

Mejora acordada: avance visible a mitad del sprint, con al menos un PR por integrante el martes 01/12 y 0 historias que se completen recién el último día.

| Medida | Resultado |
|---|---|
| PR abiertos al martes 01/12 | 0 de I2 y 0 de I3. Los primeros PR son del sábado 05/12. |
| Historias completadas el último día o después | 9 de 9: siete el domingo 06/12 y HT-06 el lunes 07/12. |

**Resultado: No se cumplió.** Todo el trabajo visible se concentró en los dos últimos días.

## Hechos del sprint
- 35 de 38 puntos aceptados; HT-07 (3) sale del sprint por el cambio en la forma de presentar.
- Por primera vez desde el Sprint 2 participan los dos integrantes: I3 abre 5 PR (fusiona #64, #65, #98 y #100) y revisa 8; I2 abre 11 (2 se cerraron sin fusionar) y revisa 5.
- Una rama y un PR por historia (#66, que lo juntaba todo, se reemplazó por #67–#74).
- La revisión cruzada encontró errores reales antes de llegar a `develop2`:
  - en #65, la carga desde la BD no recuperaba membresías, pagos ni rutinas y cambiaba los códigos (lo corrigió #67);
  - en #101, la especificación se había sobrescrito con el README;
  - el código de peso y altura dejaba sin servicio una BD ya creada (lo corrigió #102 con una migración).
- Fallas de proceso:
  - #68, #69 y #70 se fusionaron con revisiones «comentado» y no aprobadas;
  - #69 se fusionó en su rama base (HU-10) y no llegó a `develop2`, así que hubo que reintegrarlo con #99;
  - #102 se fusionó sin revisión;
  - #101 lo fusionó el revisor y no el autor.
- Hubo cambios de código después del code freeze (05/12): #100, #101 y #102.
- `Closes #n` no funciona en PR hacia `develop2`: los issues se cierran a mano.

## Velero

**Viento (lo que impulsó)**
- El plan del sprint con tareas, responsables y criterios de «Probado» en cada tarjeta.
- Probar que todas las ramas se fusionaban juntas antes de abrir los PR: no hubo conflictos.
- Las pruebas de integración entre dos ejecuciones (guardar → cerrar → abrir) para la BD y el `.dat`.

**Ancla (lo que frenó)**
- Avance concentrado en el último fin de semana; la revisión del martes no tuvo nada que revisar.
- Dependencias entre historias (PR apilados) sin cambiar la base antes de fusionar.
- Revisiones largas pero sin una decisión clara (comentado en lugar de aprobado o con cambios pedidos).

**Rocas (riesgos)**
- La presentación final depende de las nuevas indicaciones del docente.
- `develop` quedó atrás de `develop2` desde el Sprint 3.

**Isla**
- `v1.0` en `main` con todo funcionando: archivos, base de datos, reportes y documentación al día.

## Lecciones para próximos proyectos
1. **Un PR pequeño el primer martes.** Aunque sea en borrador, para que la revisión de mitad de sprint tenga algo que mirar.
2. **Revisiones con decisión.** Aprobar o pedir cambios, y no fusionar con solo «comentado».
3. **PR apilados.** Cambiar la base del PR hijo a la rama de integración antes de fusionar el padre.
4. **Esquema de BD con migración.** Si se agrega una columna, el programa debe actualizar las bases que ya existen.
5. **Pruebas automáticas.** Llevar a `PruebasLogicaNegocio` los casos de persistencia que se probaron a mano en los PR.
