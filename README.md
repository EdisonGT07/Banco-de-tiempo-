# Pasaporte de Saberes

Proyecto full-stack: backend en Spring Boot (Java) y frontend en React + Vite.

---

## Requisitos previos

| Herramienta | Versión mínima |
|-------------|---------------|
| Java JDK    | 21            |
| Node.js     | 22.12         |
| npm         | incluido con Node |
| Maven       | no hace falta instalarlo, el proyecto trae `mvnw` |

---

## Variables de entorno

Deben estar configuradas en las **variables de entorno del sistema** (o de usuario) de Windows.  
En PowerShell, para configurarlas de forma permanente:

```powershell
[System.Environment]::SetEnvironmentVariable("NOMBRE", "valor", "User")
```

### Base de datos (Supabase)

| Variable             | Descripción                              |
|----------------------|------------------------------------------|
| `SUPABASE_DB_URL`    | URL JDBC de la base de datos PostgreSQL  |
| `SUPABASE_DB_USER`   | Usuario de la base de datos              |
| `SUPABASE_DB_PASSWORD` | Contraseña de la base de datos         |

### Seguridad

| Variable             | Descripción                                                        |
|----------------------|--------------------------------------------------------------------|
| `JWT_SECRET_BASE64`  | Clave secreta para firmar tokens JWT (Base64, mínimo 64 bytes)     |
| `DOC_PEPPER`         | Secreto HMAC para documentos (Base64, 32 bytes)                    |
| `FIRMA_CLAVE`        | Secreto para firma de credenciales (Base64, 32 bytes)              |

> ⚠️ Estos tres secretos deben ser **iguales en todas las máquinas del equipo**.
> Compartirlos solo por canales privados; nunca subirlos a un repositorio público.
> `FIRMA_CLAVE` debe mantenerse estable después de emitir credenciales: cambiarla hace
> que las firmas anteriores no puedan verificarse y bloquea la emisión de sus certificados.

Si al descargar un certificado aparece **"La firma de la credencial no es válida"**, lo
más probable es que la credencial se haya firmado con otra `FIRMA_CLAVE`. Por ejemplo,
otro integrante completó la sesión con una clave distinta. Iguala la clave con la del
equipo y reinicia el backend.

**Precisión de la fecha firmada.** La firma incluye la fecha `actualizada_en` de la
credencial. PostgreSQL guarda esa fecha con precisión de microsegundos y redondea el
valor al guardarlo, mientras que la hora de Java puede traer nanosegundos. Por eso
`PasaporteService` recorta la hora a microsegundos (`ahoraParaFirma()`) antes de firmar
y de guardar. Antes de esta corrección, cerca de la mitad de las credenciales quedaban
con una firma que no coincidía al verificarla. Las credenciales firmadas antes del
arreglo vuelven a quedar válidas cuando se actualizan: una nueva sesión completada o una
nueva reseña las firma de nuevo.

#### Valores del equipo

Solicita los valores a un miembro del equipo por un canal privado (no los compartas por aquí).

```powershell
[System.Environment]::SetEnvironmentVariable("JWT_SECRET_BASE64", "<valor-secreto>", "User")
[System.Environment]::SetEnvironmentVariable("DOC_PEPPER", "<valor-secreto>", "User")
[System.Environment]::SetEnvironmentVariable("FIRMA_CLAVE", "<valor-secreto>", "User")
```

### Parámetros de negocio

| Variable                                      | Ejemplo   | Descripción                                      |
|-----------------------------------------------|-----------|--------------------------------------------------|
| `PASAPORTE_BONO_INICIAL`                      | `5.00`    | Horas de bono al registrarse                     |
| `PASAPORTE_VIGENCIA_HANDSHAKE`                | `PT30M`   | Tiempo máximo para confirmar inicio de sesión    |
| `PASAPORTE_RATING_MINIMO_VALIDACION`          | `3.0`     | Rating mínimo para validar un pasaporte          |
| `PASAPORTE_APRENDICES_MINIMOS_VALIDACION`     | `3`       | Aprendices mínimos para validar un pasaporte     |

Los valores de la tabla son ejemplos de desarrollo y deben coincidir con las reglas
acordadas por el equipo. Para guardarlos en las variables de usuario de Windows:

```powershell
[System.Environment]::SetEnvironmentVariable("PASAPORTE_BONO_INICIAL", "5.00", "User")
[System.Environment]::SetEnvironmentVariable("PASAPORTE_VIGENCIA_HANDSHAKE", "PT30M", "User")
[System.Environment]::SetEnvironmentVariable("PASAPORTE_RATING_MINIMO_VALIDACION", "3.0", "User")
[System.Environment]::SetEnvironmentVariable("PASAPORTE_APRENDICES_MINIMOS_VALIDACION", "3", "User")
```

### CORS

`CORS_ORIGINS` debe enumerar los orígenes locales exactos del frontend (host y puerto).
La configuración cubre Vite en los puertos `5173` y `5174`, usando `localhost` o
`127.0.0.1`:

```powershell
[System.Environment]::SetEnvironmentVariable(
    "CORS_ORIGINS",
    "http://localhost:5173,http://localhost:5174,http://127.0.0.1:5173,http://127.0.0.1:5174",
    "User"
)
```

Después de cambiar esta variable, reinicia las terminales y Spring Boot para que el
backend herede la configuración. No uses `*` como origen permitido.

### Opcionales (funcionalidades extra)

| Variable                        | Descripción                                 |
|---------------------------------|---------------------------------------------|
| `SUPABASE_URL`                  | URL base del proyecto Supabase (storage)    |
| `SUPABASE_STORAGE_BUCKET`       | Bucket para evidencias y fotos de perfil (default: evidencias)|
| `SUPABASE_SERVICE_ROLE_KEY`     | Service role key para subir imágenes y generar URLs firmadas |
| `SMTP_HOST`                     | Servidor SMTP para notificaciones           |
| `SMTP_PORT`                     | Puerto SMTP (default: 587)                  |
| `SMTP_USERNAME`                 | Usuario SMTP                                |
| `SMTP_PASSWORD`                 | Contraseña SMTP                             |

Las fotos de perfil se guardan en la carpeta `perfiles/` del bucket y se muestran mediante
URLs firmadas de acceso temporal. Para habilitar la carga de fotos, configura estas tres
variables y asegúrate de que el bucket de Supabase exista. Si no se configura el almacenamiento,
las cuentas aún pueden usar avatares genéricos.
Al reemplazar una foto o seleccionar un avatar genérico, el backend elimina de Supabase Storage
la foto anterior después de guardar el cambio en el perfil.

Cada desarrollador debe configurar las variables de almacenamiento en su propio equipo;
no se incluyen al subir o clonar el repositorio. `start.ps1` las carga al proceso del backend
y muestra una advertencia si falta la URL o la clave. Nunca subas `SUPABASE_SERVICE_ROLE_KEY`
al repositorio ni la pongas en variables `VITE_*`.

---

## Correr el proyecto

Desde la raíz del proyecto, abre PowerShell y ejecuta:

```powershell
.\start.ps1
```

El script valida las variables requeridas, abre dos ventanas y elige puertos libres:
`8080` o `8081` para Spring Boot, y `5173` o `5174` para Vite. También configura el
proxy de Vite para apuntar al puerto elegido para el backend y permite los orígenes
locales exactos del frontend.

> Si PowerShell bloquea la ejecución de scripts, corre esto una sola vez:
> ```powershell
> Set-ExecutionPolicy -Scope CurrentUser RemoteSigned
> ```

### O manualmente (una terminal por proceso)

```powershell
# Backend
cd pasaporte-saberes
.\mvnw.cmd spring-boot:run

# Frontend (otra terminal)
cd frontend
npm install      # solo la primera vez
npm run dev
```

El proxy del frontend (`VITE_API_PROXY_TARGET` en `frontend/.env`) debe apuntar al
mismo puerto donde escucha Spring Boot. Si el backend se inicia en `8081`, cambia el
destino del proxy a `http://localhost:8081` y reinicia Vite; si ambos usan `8080`, no
se requiere ajuste.

## Plugin ECC para Claude Code

El proyecto habilita el plugin oficial **Everything Claude Code (ECC)** desde el
marketplace `affaan-m/ECC` mediante `.claude/settings.json`. Claude Code instalará
el plugin al abrir el proyecto; sus skills, agentes, comandos y hooks estarán
disponibles durante el desarrollo. Para comprobar que quedó activo, ejecuta
`/plugin list` en Claude Code y verifica que aparezca `ecc@ecc`.

---

## Swagger UI

Con el backend corriendo, la documentación de la API está en:

```
http://localhost:8080/swagger-ui.html
```

---

## Perfil de persona e historial de clases

Las cuentas de tipo **Persona** pueden abrir su perfil desde el bloque con su nombre y
correo, en la parte inferior de la barra lateral. En pantallas pequeñas también hay un
acceso al perfil en la barra superior.

Desde el perfil se puede actualizar el nombre, la zona y el estrato. El correo, la fecha
de nacimiento y el documento no se pueden editar desde esta pantalla. El historial muestra
las clases completadas y los ajustes parciales con horas reconocidas, tanto como aprendiz
como tutor, ordenados de la más reciente a la más antigua. En los ajustes parciales se
muestran únicamente las horas reconocidas; ese mismo valor se acredita proporcionalmente
en la credencial del tutor y en las estadísticas de rangos e impacto. Una resolución con
cero horas no genera crédito ni aparece como clase en el historial. Si no hay clases
elegibles, la API responde `200 OK` con una lista vacía y la pantalla muestra un mensaje
informativo.

La API obtiene la identidad desde el JWT; no acepta un ID de persona enviado por el
cliente para seleccionar el perfil o el historial:

| Método | Ruta | Propósito |
|--------|------|-----------|
| `PUT` | `/api/v1/cuentas/me` | Actualizar nombre, zona y estrato del perfil autenticado |
| `GET` | `/api/v1/sesiones/me/historial` | Consultar las clases completadas y los ajustes parciales con horas reconocidas |

---

## Cancelaciones, inasistencias y disputas

Las cancelaciones se registran con fecha y participante responsable. Cancelar antes del
inicio libera al aprendiz las horas que estaban reservadas. Se considera tardía una
cancelación del aprendiz con menos de **4 horas** de anticipación, o del tutor con menos
de **1 hora**; no se descuentan horas adicionales a ninguna de las partes.

Cuando el aprendiz cancela tarde, el horario original se publica como disponibilidad
prioritaria hasta su hora de inicio. Conserva el tutor, horario y duración originales;
el aprendiz que canceló no puede volver a reservarlo y la primera reserva válida lo toma.
Las cancelaciones tardías del tutor quedan registradas, pero no generan una publicación
prioritaria.

Si la sesión sigue reservada y no se ha iniciado el handshake, al cumplir **15 minutos**
desde la hora programada el participante presente puede reportar cuál de las dos partes
no asistió. Se devuelven al aprendiz todas las horas reservadas y no se liquida pago al
tutor. La tercera inasistencia de una persona dentro de una ventana móvil de **30 días**
activa un bloqueo de nuevas reservas por **7 días**.

Para confirmar asistencia, el tutor inicia el handshake y comparte con el aprendiz
asignado el token o el código corto generado. El aprendiz selecciona el tipo recibido e
ingresa **solo uno** de esos datos; la interfaz envía únicamente la credencial elegida.
El handshake vence según `PASAPORTE_VIGENCIA_HANDSHAKE`.

Un reporte abierto mantiene pausada la liquidación de la sesión. La administración debe
guardar un motivo obligatorio y elegir una decisión:

- **Completar:** marca la sesión como completada y transfiere todas las horas al destino
  definido en la oferta.
- **Cancelar y liberar:** cancela la sesión y devuelve todas las horas reservadas al
  aprendiz.
- **Ajustar parcialmente:** reconoce entre `0` y el total reservado al destino normal de
  la oferta y devuelve el saldo restante al aprendiz. Si se reconocen horas, ese valor
  se acredita proporcionalmente en la credencial del tutor y se refleja en el historial
  de ambas personas; con `0` horas no se acredita ni se muestra como clase completada.
- **Descartar y reanudar:** cierra el reporte y restaura el estado que tenía la sesión
  antes de disputarse.

La decisión, el administrador y el motivo quedan asociados al reporte y a cada movimiento
financiero. Las sesiones prioritarias, cancelaciones, inasistencias y resultados
administrativos se guardan en la base de datos mediante la migración Flyway V4.

| Método | Ruta | Propósito |
|--------|------|-----------|
| `GET` | `/api/v1/sesiones/disponibilidad-prioritaria` | Listar horarios prioritarios disponibles para la persona autenticada |
| `POST` | `/api/v1/sesiones/{sesionId}/inasistencias` | Registrar una inasistencia; body: `{"inasistente":"TUTOR"}` o `{"inasistente":"APRENDIZ"}` |
| `PATCH` | `/api/v1/admin/reportes/{reporteId}` | Resolver o descartar con `resolucion`, `motivo` y, para ajustes, `horasReconocidas` |

## Agenda y vencimientos de sesiones

La vista de sesiones consulta las sesiones activas de la persona autenticada, por lo
que ya no es necesario escribir sus IDs para realizar acciones; las sesiones
disponibles se exploran desde **Explorar**. El servidor evita cruces de horario para
tutores y aprendices en sesiones programadas, reservadas, en curso, pendientes de
confirmación, expiradas o disputadas. Los horarios consecutivos son válidos cuando una
sesión termina exactamente al iniciar la siguiente.

Un handshake puede renovarse solo si venció o alcanzó el límite de intentos; una
credencial ya consumida no se puede reutilizar. Si una persona deja pendiente la
confirmación de cierre, el plazo vence al cumplirse **24 horas desde la primera
confirmación**. Una tarea automática revisa estos casos cada minuto, conserva las horas
reservadas y envía la sesión a revisión administrativa mediante un reporte automático.
Estos reportes aparecen en la cola de administración y deben resolverse con una decisión
que cierre la sesión; no se permite descartarlos y reanudar una sesión cuyo plazo venció.

El catálogo también rechaza habilidades cuyo nombre ya exista, sin distinguir
mayúsculas/minúsculas ni espacios al inicio o al final.

| Método | Ruta | Propósito |
|--------|------|-----------|
| `GET` | `/api/v1/sesiones/disponibles` | Listar sesiones programadas que puede reservar la persona autenticada |
| `GET` | `/api/v1/sesiones/me/activas` | Listar sesiones activas de la persona autenticada |
| `GET` | `/api/v1/admin/reportes/pendientes` | Consultar la cola de reportes abiertos y los asignados al administrador autenticado |

La migración Flyway V5 habilita reportes automáticos sin autor participante e incorpora
un índice para localizar confirmaciones vencidas.

### Solicitudes de tutoría y acuerdo de horario

Desde **Explorar**, el aprendiz puede solicitar una oferta. La solicitud aparece en
**Mis sesiones** para ambas personas; el tutor propone una fecha y hora y, si el aprendiz
confirma, el sistema reserva las horas y la sesión queda en estado `RESERVADA`. La sesión
no inicia hasta la hora acordada y hasta que ambos se encuentren y completen el handshake
habitual. El servidor bloquea el inicio, el cierre y la calificación antes de esa hora.
Cualquiera de las dos personas puede cancelar una solicitud o rechazar el horario antes
de confirmarlo. Una vez confirmado el horario, el tutor puede abrir Google Meet, crear la
reunión y guardar su enlace real; el aprendiz lo ve en **Mis sesiones**.

| Método | Ruta | Propósito |
|--------|------|-----------|
| `POST` | `/api/v1/catalogo/ofertas/{ofertaId}/solicitudes` | Solicitar una tutoría publicada |
| `POST` | `/api/v1/sesiones/{sesionId}/propuesta-horario` | El tutor propone `iniciaEn` y, opcionalmente, `lugarOEnlace` |
| `POST` | `/api/v1/sesiones/{sesionId}/confirmacion-horario` | El aprendiz confirma la propuesta y reserva las horas |
| `POST` | `/api/v1/sesiones/{sesionId}/enlace-meet` | El tutor comparte el enlace HTTPS de la reunión; body: `{"enlaceMeet":"https://meet.google.com/..."}` |
| `DELETE` | `/api/v1/sesiones/{sesionId}/inscripcion` | Cancelar o rechazar una solicitud/propuesta pendiente |

La migración Flyway V7 agrega los estados `SOLICITADA` y `HORARIO_PROPUESTO`; las horas
solo se reservan al confirmar el horario. La migración V8 agrega el almacenamiento del
enlace real de Google Meet, que solo puede actualizar el tutor de una sesión reservada o
en curso.

## Entidades aliadas y avales institucionales

Una **entidad aliada** es una institución externa (universidad, colegio, empresa,
fundación o entidad pública) que respalda oficialmente las credenciales del pasaporte.
Ese respaldo se llama **aval**: tiene fecha de emisión, fecha de vigencia y estado
(`VIGENTE` o `REVOCADO`). Mientras el aval está vigente, la credencial sube al nivel
`AVALADA` y la persona ve "Avalado hasta…" en **Mi pasaporte**.

Por ahora el **administrador** gestiona todo el flujo desde la sección **Entidades
aliadas y avales** de la vista **Administración**:

1. **Registrar la entidad aliada** con nombre, correo, contraseña inicial (mínimo 8
   caracteres), tipo y código institucional. El correo y el código deben ser únicos.
2. **Buscar la credencial** con el código de verificación que aparece en el certificado
   de la persona.
3. **Emitir el aval** eligiendo la entidad, la fecha de emisión (no puede ser futura) y la
   fecha de vigencia (debe llegar al menos hasta hoy).
4. **Revocar el aval** cuando sea necesario.
5. **Eliminar la entidad** cuando deja de ser aliada. Se borran también todos los avales
   que emitió, y esas credenciales dejan de estar avaladas. La pantalla pide
   confirmación antes de hacerlo.

La base de datos admite un solo aval por entidad y credencial. Si se vuelve a avalar una
credencial cuyo aval estaba revocado o vencido, se reactiva ese mismo registro con las
fechas nuevas. Si el aval sigue vigente, la API responde `409 Conflict`.

| Método | Ruta | Propósito |
|--------|------|-----------|
| `POST` | `/api/v1/admin/entidades` | Registrar una entidad aliada; body: `nombre`, `correo`, `contrasena`, `tipoEntidad`, `codigoInstitucional` |
| `GET` | `/api/v1/admin/entidades` | Listar las entidades aliadas |
| `DELETE` | `/api/v1/admin/entidades/{entidadId}` | Eliminar una entidad aliada y sus avales; responde `avalesEliminados` |
| `GET` | `/api/v1/admin/credenciales/{codigo}` | Consultar una credencial por su código de verificación, con sus avales |
| `POST` | `/api/v1/admin/avales` | Emitir o reactivar un aval; body: `entidadId`, `credencialId`, `fecha`, `vigenciaHasta` |
| `PATCH` | `/api/v1/admin/avales/{avalId}/revocacion` | Revocar un aval vigente |

Todas las rutas requieren una cuenta con rol `ADMIN`. No se necesitó ninguna migración
nueva: se usan las tablas `entidad_aliada` y `aval` de la migración V1.

En la arquitectura hexagonal, el flujo está en:

- Puerto de entrada: `application/port/in/GestionInstitucionalUseCases`
- Servicio: `application/service/GestionInstitucionalService`
- Adaptador REST: `infrastructure/adapter/in/rest/GestionInstitucionalRestController`
- Puertos de salida ampliados: `RepositorioUsuario` (`listarEntidades`,
  `existeCodigoInstitucional`, `eliminarEntidad`) y `RepositorioAval` (`buscarPorId`,
  `eliminarPorEntidad`), implementados en `RepositorioUsuarioJpa` y `RepositorioAvalJpa`
- Frontend: `frontend/src/services/instituciones.ts` y
  `frontend/src/features/learning/GestionInstitucional.tsx`

Las entidades aliadas ya pueden iniciar sesión, pero todavía no tienen un panel propio.
Quedan pendientes ese panel y la solicitud de aval desde la credencial de la persona.

## Actualización automática de ofertas y saldo

El **saldo de horas** que se muestra en **Inicio** ("Tu cuenta de tiempo") se vuelve a
consultar cada vez que la persona regresa a Inicio, cada 30 segundos y al volver a la
pestaña del navegador. Así coincide con la vista **Billetera** después de reservar o
recibir horas, sin recargar la página y sin animación de carga (contador
`revisionBilletera` en `LearningDashboard.tsx`).

La lista de ofertas de **Inicio** y **Explorar** también se actualiza sin recargar la página:

- **Al publicar una oferta**, la lista se vuelve a consultar de inmediato, así que la
  oferta nueva ya aparece al volver a Explorar.
- **Cada 30 segundos**, y al volver a la pestaña del navegador, se consultan de nuevo las
  ofertas para mostrar las que publiquen otras personas. Esta actualización no muestra la
  animación de carga, para que la pantalla no parpadee. Si la persona cargó más páginas
  con **Ver más saberes**, la actualización periódica se pausa para no perder su posición.

Está implementado en `frontend/src/features/learning/LearningDashboard.tsx` (contador
`revisionOfertas`) y en `VistaPublicarOferta` (`DomainViews.tsx`), que avisa con
`onPublicada` cuando la publicación termina bien.

## Calificación de sesiones

En **Mis sesiones → Calificar una sesión**, la lista **Sesión completada** muestra solo
las sesiones que la persona **todavía no ha calificado** en su rol (tutor o aprendiz).
Al enviar la calificación, la sesión desaparece de la lista y se propone la siguiente
pendiente. Si no queda ninguna, se muestra "No tienes sesiones pendientes por calificar".
El servidor sigue rechazando una segunda calificación de la misma sesión y del mismo rol.

| Método | Ruta | Propósito |
|--------|------|-----------|
| `GET` | `/api/v1/sesiones/me/calificadas` | IDs de las sesiones que la persona autenticada ya calificó |

En la arquitectura hexagonal: método `listarSesionesCalificadas` en `ReputacionUseCases`
y `ReputacionService`, puerto de salida `RepositorioResena.listarSesionesCalificadasPor`,
implementado en `RepositorioResenaJpa` con una consulta sobre `resena`, `sesion` y
`oferta`. No requiere migración.

## Flujo del administrador

La cuenta administradora no participa en el intercambio de horas: no tiene billetera,
pasaporte ni historial de clases. Por eso su menú muestra solo **Inicio**, **Explorar**,
**Administración** y su perfil. Las cuentas de persona y de entidad no cambian.

La vista **Administración** reúne:

- **Panel de impacto:** horas intercambiadas, personas formadas, habilidades nuevas,
  credenciales emitidas y verificaciones.
- **Revisión de reportes**: el motivo del reporte se muestra resaltado y cada decisión
  posible (completar, cancelar y devolver, ajustar horas o descartar) aparece como una
  tarjeta con una breve explicación.
- **Desbloqueo de personas**.
- **Entidades aliadas y avales** (ver la sección anterior).
- **Ofertas publicadas:** buscar ofertas activas y **retirarlas** del catálogo.

### Retirar ofertas

El administrador puede retirar una oferta de dos maneras: con el botón **Retirar oferta**
que aparece en cada tarjeta de **Explorar** (solo lo ve el administrador) o desde la
lista **Ofertas publicadas** de **Administración**. En ambos casos se pide confirmación.

Una oferta no se borra físicamente, porque sus sesiones, transacciones y reseñas dependen
de ella. Al retirarla queda con `activa = false`: desaparece de **Explorar** y de las
recomendaciones, y nadie puede solicitarla. Las sesiones que ya estaban solicitadas,
reservadas o en curso siguen su flujo normal.

| Método | Ruta | Propósito |
|--------|------|-----------|
| `PATCH` | `/api/v1/admin/ofertas/{ofertaId}/retiro` | Retirar una oferta del catálogo; responde `ofertaId` y `activa` |

En la arquitectura hexagonal: puerto `ModeracionUseCases`, servicio `ModeracionService`
(usa el método de dominio `Oferta.desactivar()`) y adaptador `ModeracionRestController`.
En el frontend: `frontend/src/features/learning/ModeracionOfertas.tsx` y el botón de
`TarjetaOferta` en `LearningDashboard.tsx`. Los estilos de las secciones de
administración están en `frontend/src/features/learning/administracion.css`.

### Perfil del administrador

El administrador abre su perfil desde la barra lateral, igual que una persona. Es de
**solo lectura**: muestra nombre, correo, avatar, tipo de cuenta y nivel de acceso
(`frontend/src/features/profile/AdminProfileView.tsx`). El nivel de acceso existe en la
base de datos (valor por defecto `1`), pero hoy no restringe ningún permiso.

### Crear una cuenta administradora

No hay pantalla para crear administradores. Para crear uno sin afectar los datos
existentes:

1. Registrar una cuenta de persona normal desde la aplicación.
2. En el **SQL Editor** de Supabase, crear el administrador copiando el hash de la
   contraseña de esa cuenta (reemplaza los correos):

```sql
BEGIN;
WITH nuevo_usuario AS (
    INSERT INTO usuario (tipo, nombre, correo, contrasena_hash, habeas_data_en)
    SELECT 'ADMIN', 'Administrador', 'correo-admin@ejemplo.com', contrasena_hash, now()
    FROM usuario
    WHERE correo = 'correo-persona@ejemplo.com'
      AND NOT EXISTS (SELECT 1 FROM usuario WHERE correo = 'correo-admin@ejemplo.com')
    RETURNING id
)
INSERT INTO administrador (usuario_id, tipo, nivel_acceso)
SELECT id, 'ADMIN', 1 FROM nuevo_usuario;
COMMIT;
```

El administrador inicia sesión con la misma contraseña de la cuenta de persona. No se
recomienda convertir la cuenta de persona en administradora, porque habría que borrar su
billetera y su bono inicial, y eso descuadra el libro de horas.

### Mejoras recomendadas a futuro

- **Panel propio para las entidades aliadas:** que la entidad vea las solicitudes de aval
  y emita o revoque sus propios avales.
- **Solicitud de aval desde la persona:** guardar las solicitudes en una tabla (requiere
  migración) en lugar de solo enviar un correo.
- **Retirar una oferta cancelando sus sesiones pendientes** y devolviendo las horas
  reservadas.
- **Ver las ofertas retiradas** y poder reactivarlas.
- **Gestionar personas:** listado, búsqueda y suspensión. Hoy el desbloqueo exige
  conocer el ID de la persona.
- **Gestionar el catálogo de habilidades:** renombrar, unificar duplicados y eliminar las
  que no se usan.
- **Auditoría:** registrar qué administrador eliminó una entidad o retiró una oferta, y
  por qué.
- **Usar el nivel de acceso** para distinguir, por ejemplo, un administrador general de un
  moderador.
- **Editar el perfil del administrador** (nombre y foto) y crear administradores desde la
  aplicación.

## Despliegue (Render + Vercel)

El proyecto se despliega en dos partes:

```
Usuario → Vercel (frontend) → Render (backend) → Supabase (base de datos)
```

- **Frontend en Vercel**: Vite compila la app a archivos estáticos y Vercel los sirve.
- **Backend en Render**: Vercel no ejecuta programas que deben estar encendidos todo el
  tiempo, como Spring Boot. Render construye el backend con el `Dockerfile` de
  `pasaporte-saberes/`.
- **Base de datos**: sigue en Supabase. El backend desplegado usa la misma base que el
  entorno de desarrollo, salvo que se configure otra en `SUPABASE_DB_URL`.

El `Dockerfile` y el `.dockerignore` de `pasaporte-saberes/` solo se usan para el
despliegue. En desarrollo el proyecto se sigue corriendo con `start.ps1` o `mvnw`.

### 1. Backend en Render

1. Crear una cuenta en https://render.com e iniciar sesión con GitHub.
2. **New → Web Service** y elegir este repositorio.
3. Configurar:
   - **Root Directory**: `pasaporte-saberes`
   - **Language / Runtime**: `Docker`
   - **Instance Type**: `Free`
   - **Health Check Path** (en *Advanced*): `/actuator/health/liveness`
4. En **Environment Variables** agregar las mismas variables de la sección
   [Variables de entorno](#variables-de-entorno), con los **valores del equipo**:
   `SUPABASE_DB_URL`, `SUPABASE_DB_USER`, `SUPABASE_DB_PASSWORD`, `JWT_SECRET_BASE64`,
   `DOC_PEPPER`, `FIRMA_CLAVE`, los cuatro `PASAPORTE_*` y las opcionales que se usen.
   `CORS_ORIGINS` se completa en el paso 3.
5. **Create Web Service**. La primera construcción tarda varios minutos. Termina cuando
   el registro muestra `Started PasaporteSaberesApplication`.
6. Copiar la URL del servicio, por ejemplo `https://pasaporte-saberes.onrender.com`, y
   comprobar `https://<url>/swagger-ui.html`.

El plan gratuito de Render apaga el servicio tras unos 15 minutos sin uso; la siguiente
petición tarda alrededor de un minuto mientras se enciende. Antes de una demostración
conviene abrir la URL del backend para despertarlo.

`/actuator/health` (sin `/liveness`) aparece `DOWN` si no hay servidor de correo
configurado. Por eso el chequeo de salud usa `/actuator/health/liveness`.

### 2. Frontend en Vercel

1. Crear una cuenta en https://vercel.com e iniciar sesión con GitHub.
2. **Add New → Project** e importar este repositorio.
3. Configurar:
   - **Root Directory**: `frontend`
   - **Framework Preset**: `Vite` (Vercel lo detecta solo)
   - **Environment Variables**: `VITE_API_BASE_URL` = `https://<url-de-render>/api/v1`
4. **Deploy** y copiar la URL que entrega Vercel, por ejemplo
   `https://pasaporte-saberes.vercel.app`.

`VITE_API_BASE_URL` se lee al compilar: si se cambia, hay que volver a desplegar el
frontend (**Deployments → Redeploy**).

### 3. Conectar ambos (CORS)

En Render, agregar o editar la variable `CORS_ORIGINS` con la URL exacta de Vercel, sin
`/` al final:

```
CORS_ORIGINS=https://pasaporte-saberes.vercel.app
```

Guardar; Render reinicia el backend solo. Después de eso la app de Vercel ya puede
iniciar sesión y consultar datos.

### Actualizaciones

Render y Vercel vuelven a desplegar automáticamente cada vez que se hace `git push` a
`main`.
