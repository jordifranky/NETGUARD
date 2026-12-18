# Manual de Usuario — NETGUARD

**Versión de la aplicación:** `0.1.0-CL1`  
**Audiencia:** Administradores y Analistas de seguridad de red  
**Última actualización:** Diciembre 2026

---

## 1. Propósito y alcance operativo

NETGUARD es una consola web para el monitoreo y la gestión básica de eventos de seguridad de red en entornos autorizados. Centraliza cuatro tareas:

1. Mantener un inventario de dispositivos identificados por su dirección IP.
2. Ingerir eventos en formato Suricata EVE JSON o generar tráfico de prueba desde un simulador controlado.
3. Evaluar cada evento con un motor de reglas configurable para emitir y clasificar alertas.
4. Gestionar el estado de las alertas y registrar acciones de respuesta auditadas.

> **Alcance del aislamiento:** las acciones de **aislamiento** y **liberación** registradas desde la plataforma son simuladas (`simulated = true`). Se almacenan en la base de datos para trazabilidad operativa, pero no ejecutan comandos ni alteran reglas de firewall, switches o interfaces físicas de la red.

---

## 2. Acceso y gestión de sesión

### 2.1 Inicio de sesión

1. Abra en su navegador la dirección web de NETGUARD proporcionada por el administrador del sistema. Si no existe una sesión activa, el sistema redirige automáticamente a la pantalla de inicio de sesión (`/login`).
2. Ingrese su **Usuario** y **Contraseña** asignados por el administrador del entorno.
3. Pulse **Ingresar**.

Al autenticarse correctamente:

- La sesión se renueva automáticamente para prevenir fijación de sesión y la cookie `JSESSIONID` se marca como `HttpOnly` y `SameSite=Lax`.
- El navegador redirige al **Dashboard de Seguridad** (`/dashboard`).
- Aparece una notificación breve en la esquina superior derecha indicando su usuario y rol (`Bienvenido, <usuario> · Sesión iniciada · Administrador/Analista`). Se cierra sola después de 4,5 segundos o al pulsar `×`.

Si las credenciales son incorrectas, el formulario permanece en `/login` con el aviso *"Usuario o contraseña incorrectos"*.

### 2.2 Cierre de sesión

1. En la parte superior derecha de la barra de navegación, pulse **Salir**.
2. En el cuadro de confirmación **Cerrar sesión**, seleccione **Sí, salir** para finalizar o **Cancelar** para permanecer en la vista actual.

Al confirmar, la sesión se invalida en el servidor, se elimina la cookie `JSESSIONID` y vuelve a `/login` con la confirmación *"Sesión cerrada correctamente"*.

---

## 3. Roles y matriz de permisos

El acceso a cada operación se controla mediante dos roles definidos en la aplicación:

| Acción / Módulo | Analista (`ANALYST`) | Administrador (`ADMIN`) |
|---|---|---|
| Ver Dashboard, indicadores y gráficos | Sí | Sí |
| Consultar eventos de red y visor EVE JSON | Sí | Sí |
| Importar archivos EVE JSON (`/import`) | Sí | Sí |
| Ejecutar el simulador de eventos (`/simulator`) | Sí | Sí |
| Consultar alertas y actualizar su estado | Sí | Sí |
| Consultar inventario de dispositivos (`/devices`) | Sí | Sí |
| Registrar, editar, activar o desactivar dispositivos | No | Sí |
| Consultar historial de acciones (`/actions`) | Sí | Sí |
| Solicitar aislamiento simulado o liberar dispositivos | No | Sí |
| Acceder a Configuración y modificar reglas (`/settings`) | No | Sí |

Si un usuario con rol **Analista** intenta abrir directamente una ruta restringida (por ejemplo `/settings` o `/devices/new`) o enviar una solicitud protegida, el sistema responde con la pantalla **403 · Acceso denegado**.

---

## 4. Estructura de la interfaz

La aplicación se organiza en tres zonas fijas:

- **Menú lateral izquierdo:** agrupa la navegación en cuatro bloques:
  - `01 · Monitoreo`: **Dashboard**, **Eventos de red** y **Alertas** (con contador rojo cuando existen alertas en estado *Nueva*).
  - `02 · Gestión`: **Dispositivos** y **Respuesta y acciones**.
  - `03 · Ingesta`: **Importar EVE JSON** y **Simulador**.
  - `04 · Administración`: **Configuración** (visible solo para rol *Administrador*).
- **Barra superior:** muestra el título de la sección actual, la campana de notificaciones (despliega las alertas nuevas más recientes con acceso directo al detalle), el usuario activo con su rol y el botón **Salir**.
- **Área de trabajo:** contiene filtros, indicadores, gráficos, tablas y formularios. Los avisos de éxito o error tras cada operación aparecen en la parte superior y pueden cerrarse manualmente.

En pantallas estrechas o móviles, el menú lateral se oculta y se abre con el botón **`☰`** de la esquina superior izquierda.

---

## 5. Dashboard de Seguridad (`/dashboard`)

Ofrece una lectura rápida del estado actual del entorno. Los indicadores y gráficos se actualizan automáticamente cada **15 segundos** sin recargar la página.

### 5.1 Indicadores superiores (KPI)

| Indicador | Qué mide |
|---|---|
| **Dispositivos** | Total de equipos registrados en el inventario. |
| **Activos** | Dispositivos con monitoreo habilitado (`ACTIVE`). |
| **Eventos recibidos** | Total acumulado, desglosado en eventos de fuente `SURICATA` y `SIMULATED`. |
| **Alertas generadas** | Total de alertas emitidas, con el conteo de las marcadas como *Resuelta*. |
| **Alertas críticas** | Alertas cuya gravedad es `Crítica` (prioridad máxima). |
| **Alertas pendientes** | Suma de alertas en estado *Nueva* y *En revisión*. |

### 5.2 Gráficos y tablas recientes

- **Eventos por periodo:** barras apiladas (`Suricata` vs. `Simulados`). Use los botones **`24 h`**, **`7 días`** o **`30 días`** para ajustar el rango temporal. Ese mismo selector actualiza también **Evolución de incidentes**.
- **Alertas por gravedad:** gráfico de dona con la distribución entre *Baja*, *Media*, *Alta* y *Crítica*.
- **Evolución de incidentes:** curvas comparativas entre el total de alertas y las de gravedad *Crítica / Alta*.
- **Distribución de tipos de eventos:** barras horizontales con la frecuencia por `event_type` (`flow`, `alert`, `dns`, `http`, `tls`, etc.).
- **Últimos eventos registrados** y **Últimas alertas generadas:** resumen directo con enlaces para abrir el listado completo o inspeccionar el detalle de una alerta.

---

## 6. Guía operativa por módulo

### 6.1 Dispositivos (`/devices`)

Permite administrar el inventario que NETGUARD cruza con las IPs de origen y destino de cada evento.

- **Búsqueda y filtros:** combine texto libre (**Nombre**, **IP** o **MAC**), **Tipo** y **Estado** (`Activo` / `Inactivo`), luego pulse **Filtrar**. **Limpiar** restablece la tabla.
- **Registrar dispositivo** *(Administrador)*: pulse **`+ Registrar dispositivo`** y complete:
  - **Nombre** *(obligatorio, máx. 100 caracteres)*.
  - **Tipo**: `Servidor`, `Estación de trabajo`, `Router`, `Switch`, `Firewall`, `Dispositivo IoT` u `Otro`.
  - **Dirección IP** *(obligatoria, IPv4 válida y única en el inventario)*.
  - **Dirección MAC** *(opcional; se acepta con `:` o `-` y se normaliza automáticamente a formato `AA:BB:CC:DD:EE:FF` en mayúsculas)*.
- **Editar / Activar / Desactivar** *(Administrador)*: desde cada fila puede modificar los datos o cambiar el estado de monitoreo (se solicita confirmación previa).

> Los registros etiquetados con **`[DEMO]`** provienen de la carga inicial y utilizan direcciones reservadas para documentación (RFC 5737): `192.0.2.10`, `198.51.100.20`, `203.0.113.1` y `203.0.113.50`. Conviene reemplazarlos o desactivarlos al incorporar equipos reales del laboratorio.

### 6.2 Importar EVE JSON (`/import`)

Procesa archivos de eventos generados por Suricata en formato **JSON Lines** (un objeto JSON válido por línea).

**Requisitos del archivo:**
- Extensiones admitidas: `.json`, `.jsonl`, `.log`.
- Tamaño máximo: **10 MB**.
- Límite de líneas: **50 000** por archivo.
- El contenido binario o con bytes nulos se rechaza automáticamente.

**Procedimiento:**
1. Arrastre el archivo al recuadro de carga o selecciónelo desde el explorador.
2. Pulse **Importar y analizar eventos**.
3. Revise el panel **Resultado de importación**:
   - **Procesados:** líneas leídas del archivo.
   - **Importados:** eventos nuevos guardados en base de datos y evaluados por el motor de reglas.
   - **Duplicados:** líneas idénticas ya existentes (detectadas por huella `SHA-256`; reimportar un archivo no duplica eventos ni alertas).
   - **Rechazados:** suma de líneas con JSON inválido y registros ignorados por carecer de `src_ip` o `timestamp` (por ejemplo, eventos `stats`).
   - **Alertas:** nuevas alertas generadas durante ese lote.

Para validar el módulo antes de operar con tráfico real, el entorno dispone de dos archivos de ejemplo:
- `samples/eve/eve_lab_ejemplo.json` (42 líneas: 41 eventos válidos, 1 registro `stats` ignorado y 5 alertas esperadas).
- `samples/eve/eve_lineas_invalidas.json` (diseñado para comprobar el reporte de errores de formato).

### 6.3 Simulador (`/simulator`)

Permite generar eventos controlados con etiqueta `SIMULATED` que pasan exactamente por el mismo motor de detección que los eventos de Suricata.

- Puede llenar el formulario manualmente (IP origen/destino IPv4, puertos `0–65535`, protocolo `TCP`/`UDP`/`ICMP`, tipo `flow`/`alert`/`dns`/`http`/`tls`, firma opcional, gravedad y **Cantidad de eventos** entre `1` y `200`).
- Marcar **Incrementar el puerto de destino en cada evento** simula un barrido secuencial de puertos (útil para probar la regla `PORT_SCAN`).
- A la derecha dispone de tres **Plantillas rápidas** que precargan el formulario en un clic:
  1. **Posible escaneo de puertos** (15 eventos `flow` a puertos 1–15).
  2. **Conexiones repetitivas** (25 eventos `flow` al mismo puerto 80).
  3. **Alerta tipo Suricata** (1 evento `alert` hacia puerto 445).
- Tras precargar o editar, pulse **Generar y evaluar reglas**. El resumen superior informa cuántos eventos y alertas se crearon con accesos directos a ambas vistas.

### 6.4 Eventos de red (`/events`)

Concentra el historial completo de eventos normalizados (`SURICATA` y `SIMULATED`).

- **Filtros disponibles:** texto libre (IP origen/destino, firma o protocolo), **Fuente**, **Tipo**, **Gravedad** e **IP de origen exacta**.
- **Inspección técnica:** pulse **Ver JSON** en cualquier fila para abrir el registro EVE original formateado dentro de un modal oscuro. El botón **Copiar JSON** envía el contenido completo al portapapeles para pegarlo en un informe o ticket.

### 6.5 Alertas (`/alerts` y `/alerts/{id}`)

#### Listado (`/alerts`)
Filtra por texto (IP o descripción), **Estado**, **Gravedad** y **Regla activada**. Las filas de gravedad **Crítica** y **Alta** muestran una franja vertical izquierda en rojo o naranja oscuro para facilitar su identificación rápida.

**Correspondencia de gravedad (escala Suricata → NETGUARD):**

| Suricata `alert.severity` | NETGUARD |
|---|---|
| `1` | Crítica |
| `2` | Alta |
| `3` (o sin valor) | Media |
| `4` o superior | Baja |

#### Detalle de alerta (`/alerts/{id}`)
Reúne toda la información necesaria para investigar y cerrar un incidente:

1. **Resumen de regla:** nombre, código (`SURICATA_ALERT`, `PORT_SCAN`, `REPEATED_CONNECTIONS`), descripción, identificador, fecha de creación y última actualización.
2. **Evento relacionado:** metadatos normalizados (fecha, tipo, IP:puerto origen y destino, protocolo, firma) y JSON original completo con botón **Copiar JSON**.
3. **Gestión de estado:** cambie el estado entre **`Nueva`**, **`En revisión`**, **`Resuelta`** o **`Falso positivo`** y pulse **Actualizar**. Cada transición queda registrada en auditoría con el usuario y la fecha.
4. **Dispositivos involucrados:** cruza automáticamente la IP de origen y destino con el inventario. Si hay coincidencia, un **Administrador** puede registrar un aislamiento simulado (con motivo obligatorio) o liberar un equipo aislado desde esta misma tarjeta.
5. **Historial de la alerta:** línea de tiempo cronológica con cambios de estado y acciones de respuesta ejecutadas.

### 6.6 Respuesta y acciones (`/actions`)

- **Solicitar aislamiento (simulado)** *(Administrador)*: seleccione un dispositivo no aislado, indique el motivo (máx. 500 caracteres) y confirme en el modal.
- **Dispositivos aislados actualmente** *(Administrador)*: lista los equipos cuya última acción fue un aislamiento; permite registrar su **Liberación** (motivo opcional).
- **Historial de acciones:** tabla filtrable por tipo de acción (`Solicitud de aislamiento`, `Liberación del dispositivo`, `Cambio de estado de alerta`), enlazando cada registro con el dispositivo, la alerta (si aplica) y el usuario responsable.

### 6.7 Configuración (`/settings` — Solo Administrador)

Permite ajustar en caliente las tres reglas del motor de detección sin reiniciar la aplicación:

| Código | Regla | Gravedad inicial | Umbral inicial | Ventana inicial |
|---|---|---|---|---|
| `SURICATA_ALERT` | Alerta proveniente de Suricata | Media | Por evento (sin umbral) | — |
| `PORT_SCAN` | Posible escaneo de puertos | Alta | 10 puertos distintos | 60 s |
| `REPEATED_CONNECTIONS` | Conexiones repetitivas | Media | 20 eventos | 60 s |

En cada fila puede:
- Activar o desactivar la regla con el interruptor **Activa**.
- Cambiar la **Gravedad** asignada a futuras alertas.
- Ajustar el **Umbral** (entero ≥ 1) y la **Ventana (s)** en reglas agregadas (`PORT_SCAN` y `REPEATED_CONNECTIONS`).
- Pulsar **Guardar** en esa misma fila para aplicar el cambio.

Los cambios afectan únicamente a los eventos procesados a partir de ese momento; las alertas ya generadas conservan sus valores originales.

La tarjeta inferior **Parámetros del sistema (solo lectura)** muestra los límites activos de importación (`10 MB` y `50 000` líneas).

---

## 7. Flujo recomendado para atender un incidente

```mermaid
flowchart LR
    A[Campana / Dashboard] --> B[Abrir Alertas · Nueva]
    B --> C[Revisar Detalle y JSON]
    C --> D[Cambiar a En revisión]
    D --> E{¿Amenaza confirmada?}
    E -->|Sí| F[Registrar aislamiento simulado y pasar a Resuelta]
    E -->|No| G[Marcar como Falso positivo]
```

1. **Detectar:** revise la campana superior o el KPI **Alertas pendientes** en `/dashboard`.
2. **Priorizar:** entre a `/alerts` y filtre por **Estado = Nueva** y **Gravedad = Crítica / Alta**.
3. **Investigar:** abra el detalle, contraste las IPs con el inventario, inspeccione el **EVE JSON** original y, si requiere contexto adicional, filtre esa IP en `/events` usando **IP de origen exacta**.
4. **Contener y documentar:** pase la alerta a **`En revisión`**. Si procede, un Administrador registra la **Solicitud de aislamiento** con un motivo claro (ej.: evidencia observada o puerto afectado).
5. **Cerrar:** cuando concluya el análisis, actualice el estado a **`Resuelta`** o **`Falso positivo`**. Todo queda trazado en `/actions`.

---

## 8. Resolución de problemas frecuentes

| Síntoma | Causa habitual | Solución |
|---|---|---|
| No se puede iniciar sesión y vuelve a `/login?error` | Usuario o contraseña incorrectos o la cuenta aún no ha sido habilitada por el administrador. | Verifique las credenciales locales con el administrador y confirme que no haya espacios adicionales. |
| Aparece **403 · Acceso denegado** | La cuenta tiene rol `ANALYST` e intentó una acción exclusiva de `ADMIN`. | Solicite la operación a un Administrador (alta/edición de dispositivos, aislamiento o configuración de reglas). |
| Al reimportar un `eve.json`, **Importados** marca `0` | Todas las líneas válidas ya existen en la base de datos (deduplicación SHA-256). | Compruebe el contador **Duplicados**; es el comportamiento esperado para evitar alertas repetidas. |
| El archivo EVE es rechazado al subir | Extensión no permitida, archivo mayor a 10 MB, más de 50 000 líneas o archivo binario. | Use `.json`, `.jsonl` o `.log` en texto plano UTF-8 y divida archivos demasiado grandes antes de importarlos. |
| Una regla no dispara alertas en pruebas del simulador | La regla está desactivada o el número de eventos está por debajo del umbral configurado. | Pida a un Administrador revisar el estado, umbral y ventana en `/settings`. |
| Un dispositivo no aparece en *Dispositivos involucrados* | La IP registrada en `/devices` no coincide exactamente con `src_ip` ni `dest_ip` del evento. | Verifique el formato IPv4 del equipo en el inventario y corríjalo si difiere. |
| No se ven los cambios visuales tras actualizar el proyecto | Caché antigua de CSS/JS en el navegador. | Recargue la pestaña de forma forzada con `Ctrl + F5`. |

---

## 9. Referencia rápida de rutas

| Ruta | Descripción | Acceso |
|---|---|---|
| `/login` | Inicio de sesión | Público |
| `/dashboard` | Panel general, KPIs y gráficos | Autenticado |
| `/events` | Listado de eventos y visor EVE JSON | Autenticado |
| `/alerts` | Listado y filtrado de alertas | Autenticado |
| `/alerts/{id}` | Detalle de alerta, estado y auditoría | Autenticado |
| `/devices` | Inventario de dispositivos | Autenticado (edición solo *Admin*) |
| `/actions` | Solicitud de aislamiento y auditoría | Autenticado (acciones solo *Admin*) |
| `/import` | Carga y análisis de archivos EVE JSON | Autenticado |
| `/simulator` | Generador de eventos de prueba | Autenticado |
| `/settings` | Reglas de detección y parámetros | Solo *Administrador* |
