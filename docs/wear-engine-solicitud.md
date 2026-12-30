# CharmWave — Solicitud de Wear Engine: qué escribir en cada campo

Documento para tener abierto mientras llenas el portal de Huawei. Todo lo que
está en bloques de código es para **copiar y pegar**; lo que dice
`REEMPLAZA_...` lo tienes que sustituir tú.

**Qué vamos a pedir y por qué.** Wear Engine es lo que permite que la app del
teléfono (Charm) y la app del reloj se manden mensajes y archivos. Con cuenta de
**desarrollador individual** solo se pueden pedir dos permisos, y son justo los
que el hito 1 necesita:

| Permiso | Para qué lo usamos |
| --- | --- |
| **DEVICE_MANAGER** (información básica del dispositivo) | Ver el reloj emparejado y su estado; **enviar y recibir mensajes P2P (≤1 KB) y archivos (≤4 MB)** entre Charm en el teléfono y CharmWave en el reloj |
| **NOTIFY** (notificación de mensajes) | Mostrar la respuesta del asistente en el reloj con plantilla (título, texto y botón) cuando la app del reloj no está abierta |

Tiempo de aprobación: **1 a 2 semanas**. Por eso esto va en paralelo a todo lo
demás, no al final.

**Orden obligatorio.** Cada paso desbloquea el siguiente:

1. Verificación de identidad como desarrollador individual.
2. Proyecto + app **Android** registrada en AppGallery Connect.
3. Servicio **HUAWEI ID** habilitado para esa app (pide package name y huella
   SHA-256).
4. Solicitud de **Wear Engine**.

---

## Paso 1 — Verificación de identidad (individual)

Entra a developer.huawei.com con tu HUAWEI ID y abre **Console** o
**Identity verification**.

- Tipo de cuenta: **Individual** (no empresa).
- País/región: **México**. Los documentos tienen que estar emitidos por
  autoridades de ese país.
- Mayoría de edad: obligatorio.

**Documentos** (el portal acepta estas combinaciones):

| Combinación | Qué subir |
| --- | --- |
| INE + documento bancario | Escaneo legible de tu INE con tu **nombre completo en caracteres latinos** |
| Pasaporte + documento bancario | Escaneo legible del pasaporte, mismo requisito de nombre |

- **Documento bancario**: estado de cuenta, carátula de cuenta, carta de
  apertura o cualquier documento válido del banco, con tu **nombre completo en
  caracteres latinos** y **vigencia de al menos 6 meses**.
- Fotos derechas, sin recortes y sin reflejos. El nombre debe coincidir
  exactamente entre la identificación y el documento bancario.

Envía y espera el correo: **1 a 2 días hábiles**. El resultado también aparece
en el aviso de la consola.

> Dos avisos que conviene saber antes de mandarlo: una cuenta individual **no se
> puede convertir** después en cuenta de empresa, y el correo y el teléfono de
> tu HUAWEI ID quedan ligados a esta cuenta de desarrollador.

---

## Paso 2 — Registrar la app Android en AppGallery Connect

Con la identidad ya verificada: **Console → AppGallery Connect → My projects →
New project** (nombre sugerido: `CharmWave`), y dentro del proyecto **Add app**:

| Campo | Qué poner |
| --- | --- |
| Platform | **Android** |
| App name | `Charm` |
| Package name | `REEMPLAZA_PACKAGE_DE_CHARM` (el `applicationId` real de tu APK; **no se puede cambiar después**) |
| App category / language | los que uses en la app |
| SHA-256 certificate fingerprint | `REEMPLAZA_SHA256` — huella del certificado con el que firmas Charm. Se obtiene con `keytool -list -v -keystore TU.jks -alias TU_ALIAS` (busca la línea `SHA256:`) |

El `package name` y la huella tienen que ser los reales: con ellos Huawei
verifica que la app del teléfono que habla con el reloj es la tuya. Si más
adelante firmas con otra llave, hay que actualizar la huella.

---

## Paso 3 — Habilitar el servicio HUAWEI ID

**Console → App services → Development → HUAWEI ID → Apply for HUAWEI ID**,
acepta el acuerdo y llena:

| Campo | Qué poner |
| --- | --- |
| Product type | **Mobile app** |
| Product | la app `Charm` que acabas de crear (o créala aquí si no aparece) |
| Package name | el mismo de Charm, otra vez |
| SHA-256 certificate fingerprint | la misma huella del paso 2 |
| Callback URL | déjalo vacío |

**Submit**. El servicio queda habilitado y el interruptor de **Account Kit** de
la app se enciende solo en AppGallery Connect. Sin este paso, la lista de apps
del formulario de Wear Engine sale vacía.

---

## Paso 4 — Solicitar Wear Engine

**Console → App services → Development → Wear Engine → Apply for Wear Engine**,
acepta el acuerdo y llena la pantalla de permisos de datos:

- **Android app** → selecciona `Charm`.
- Marca **solo** estos dos permisos:
  - **Basic device information — DEVICE_MANAGER**
  - **Message notification — NOTIFY**
- No marques nada más (ver «Lo que no hay que pedir»).

### 4.1 Data permission (una fila por permiso)

| Data permission | Uso que declaramos |
| --- | --- |
| DEVICE_MANAGER | Consultar el reloj emparejado; enviar y recibir mensajes P2P y archivos entre Charm (teléfono) y CharmWave (reloj) |
| NOTIFY | Mostrar en el reloj la respuesta del asistente mediante notificación con plantilla |

### 4.2 Data usage description (pega este texto)

```text
CharmWave is a personal voice-assistant app for the user's own HUAWEI WATCH GT 6 Pro.

DEVICE_MANAGER: the phone app lists the user's paired wearable and its status, and
exchanges P2P messages (each under 1 KB) and small audio files (well under the 4 MB
limit) with our companion app on that same watch. The watch sends a short request
(start/stop) and the phone returns short text replies or a file. Communication only
happens between the user's own phone and the user's own watch. We do not collect
health, location, contact or third-party data through Wear Engine, we do not send
data to other people, and we do not sell or share it. Requests the user starts are
sent to the assistant service the user configured, and that is described in the app's
privacy policy.

NOTIFY: notifications are used only to display the assistant's reply on the watch
(title, short body, one action button that opens the reply) when our watch app is not
in the foreground. They are generated only in response to a request the user started
on the watch. No promotional or third-party notifications are sent.

The app is a personal project of a single developer and does not operate a public
service for other users.
```

### 4.3 User authorization path description

Pide capturas de las pantallas de autorización y el texto de la ruta. Sube estas
tres capturas (en cuanto existan; si aún no, capturas del flujo tal como lo vas a
construir, marcadas como diseño):

1. Pantalla de Charm con el botón **«Conectar reloj»**.
2. Pantalla de autorización de HMS Core / Wear Engine que ve el usuario.
3. Pantalla del reloj ya conectada («Listo»).

Y pega este texto:

```text
Authorization path: Charm app > Settings > "Connect watch" > Wear Engine authorization
screen shown by HMS Core > user taps "Allow". The watch-side app then shows "Ready".
No permission is requested at first launch; it is requested only when the user taps
"Connect watch", and the app remains fully usable without granting it (the watch
features simply stay disabled).
```

### 4.4 Logo de HUAWEI en la pantalla de autorización

Marca **no mostrar**. Es opcional y no aporta nada a un proyecto personal;
mostrar el logo puede dar a entender que Huawei respalda la app.

---

## Lo que NO hay que pedir

- **WEAR_USER_STATUS** (estado del usuario: puesto, frecuencia cardiaca): está
  restringido a instituciones cualificadas y no lo necesitamos.
- **DEVICE_SN** (número de serie): no lo usamos.
- Permisos para la **app del reloj**: por defecto no se piden; los permisos se
  solicitan para la app del teléfono.

Pedir de más alarga la revisión y es motivo de rechazo.

---

## Después de la aprobación

1. Descarga el **`wearengine.js`** oficial del paquete de Wear Engine y colócalo
   en `watch/entry/src/main/js/MainAbility/wearengine/` del repo (esa carpeta hoy
   solo tiene un README explicando el hueco).
2. Integra el SDK de Wear Engine en la app Android (Charm).
3. Respeta los límites: **mensaje ≤1 KB**, **archivo ≤4 MB** por envío. Para
   texto, trocea en paquetes de ≤900 bytes con `seq/total`; para audio, un
   archivo por grabación (10 s en AAC son 40–80 KB).

## Si rechazan la solicitud

Motivos típicos y arreglo:

- **Descripción de datos genérica** («para conectar el reloj»): di qué dato, en
  qué pantalla, para qué y a dónde va. El texto de 4.2 ya lo hace; ajústalo si tu
  caso cambia.
- **Ruta de autorización sin capturas**: sube las pantallas, aunque sean de
  diseño.
- **Package name o huella que no coinciden** con el APK: corrige en el paso 2 y
  vuelve a enviar.
- **Permisos de más**: deja solo DEVICE_MANAGER y NOTIFY.

Se puede volver a enviar cuantas veces haga falta; si cambia el alcance, hay un
botón **Modify** para reenviar.

---

## Fuentes oficiales

- Solicitar Wear Engine (permisos, campos, 1–2 semanas):
  https://developer.huawei.com/consumer/en/doc/connectivity-Guides/applying-wearengine-0000001050777982
- Prerrequisito: registrar HUAWEI ID y habilitar el servicio HUAWEI ID (package
  name + huella SHA-256):
  https://developer.huawei.com/consumer/en/doc/connectivity-Guides/registering-applying-account-0000001050818011
- Verificación de identidad para desarrollador individual (documentos, proceso,
  1–2 días hábiles):
  https://developer.huawei.com/consumer/en/doc/start/ibca-0000001062388135
- Wear Engine (qué permite):
  https://developer.huawei.com/consumer/en/hms/huawei-wearengine
- Mensajes P2P (límite 1 KB) y archivos (4 MB):
  https://developer.huawei.com/consumer/en/doc/connectivity-Guides/send-message-0000001052540469
