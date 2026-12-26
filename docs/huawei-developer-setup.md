# Cuenta de desarrollador Huawei + instalar CharmWave en tu GT 6 Pro

Guía paso a paso para Bruney: ya tienes cuenta Huawei (HUAWEI ID), una Mac, un
Android y un **Huawei Watch GT 6 Pro**. Aquí está todo lo que necesitas para
activar tu cuenta como desarrollador e instalar la app de [`watch/`](../watch/)
en tu reloj, en orden ejecutable y con checklist marcable.

> **Etiquetas:** **[Confirmado]** = documentado por Huawei o verificado en
> este repo. **[Pendiente de validar]** = todavía no lo hemos probado en tu
> reloj/teléfono; puede variar según versión de HarmonyOS, región o modelo de
> teléfono. Contexto técnico completo en [`../research.md`](../research.md).

---

## 1. Panorama: qué se necesita en total

Instalar una app propia en un reloj Lite Wearable **no** es como instalar un
APK: Huawei exige cuenta de desarrollador verificada y firma manual con
certificado y perfil ligados a tu dispositivo. En total necesitas:

- [ ] **Cuenta de desarrollador Huawei verificada** (individual), a partir de
  tu HUAWEI ID existente. ⏱️ La verificación tarda **1–2 días hábiles**
  [Confirmado].
- [ ] **DevEco Studio** instalado en tu Mac (con el SDK Lite Wearable).
- [ ] **AppGallery Connect** (la consola web): proyecto + app HarmonyOS
  registrada.
- [ ] **UDID de tu GT 6 Pro** (identificador único de 64 caracteres), obtenido
  con **DevEco Assistant** + **Huawei Health** en tu Android.
- [ ] **Llave y CSR** generados en DevEco Studio (archivos `.p12` + `.csr`).
- [ ] **Certificado de depuración** `.cer`, emitido por Huawei a partir de tu
  CSR.
- [ ] **Perfil de aprovisionamiento** `.p7b`, que liga app + certificado +
  UDID de tu reloj.
- [ ] **`.hap` firmado**: el paquete instalable que produce DevEco Studio.
- [ ] **DevEco Assistant** en tu Android para pasar el `.hap` al reloj.
- [ ] (Aparte, para la comunicación real reloj↔teléfono) **Aprobación de
  Wear Engine**. ⏱️ Tarda **1–2 semanas** [Confirmado], así que conviene
  pedirla en paralelo, no al final.

**Orden recomendado:** empieza hoy la verificación de identidad (paso 2) y,
mientras esperas, instala DevEco Studio (paso 3) y prepara el proyecto. La
solicitud de Wear Engine (paso 9) también puede ir en paralelo en cuanto
tengas la cuenta verificada.

| Archivo | Qué es | ¿Se sube al repo? |
|---|---|---|
| `.p12` | Tu llave privada de firma (con contraseña) | ❌ **Nunca** |
| `.csr` | Solicitud de certificado que generas de la llave | ❌ No hace falta |
| `.cer` | Certificado que Huawei emite para ti | ❌ No |
| `.p7b` | Perfil que autoriza tu app en tu reloj | ❌ No |
| `.hap` | La app compilada y firmada | ❌ No |

El `.gitignore` de `watch/` ya excluye todos estos archivos [Confirmado].

---

## 2. Activar tu cuenta de desarrollador desde tu HUAWEI ID

Ya tienes HUAWEI ID; no crees otra cuenta. Lo que falta es **verificar tu
identidad como desarrollador individual** sobre esa misma cuenta.

Documentación oficial:

- Registro de HUAWEI ID:
  https://developer.huawei.com/consumer/en/doc/start/registration-and-verification-0000001053628148
- Verificación de identidad individual:
  https://developer.huawei.com/consumer/en/doc/start/ibca-0000001062388135
- Preguntas frecuentes de verificación:
  https://developer.huawei.com/consumer/en/doc/help/identityverfication-0000001053292680

Pasos:

- [ ] Entra a **developer.huawei.com** e inicia sesión con tu HUAWEI ID
  existente.
- [ ] Ve a la **Console** y busca **Identity verification** (verificación de
  identidad). Si la consola te ofrece primero registrarte como desarrollador,
  acepta los acuerdos que pida y continúa a la verificación.
- [ ] Elige tipo de cuenta **Individual** (no empresa).
- [ ] Elige país **México**. ⚠️ El país elegido en la verificación **no se
  puede cambiar después** [Confirmado].
- [ ] Prepara los documentos (escaneos o fotos legibles, sin recortes, sin
  reflejos):
  - [ ] **Identificación oficial**: INE o pasaporte, vigente.
  - [ ] **Documento bancario** (p. ej. estado de cuenta) donde se vea tu
    **nombre completo**, con vigencia de al menos **6 meses** [Confirmado].
- [ ] Sube los documentos, completa los datos tal como aparecen en ellos y
  envía la solicitud.
- [ ] Espera el correo de resultado: **1–2 días hábiles** [Confirmado]. Si lo
  rechazan, el correo indica el motivo; corrige y reenvía (ver paso 10).

Advertencias importantes:

- **Nombre consistente en caracteres latinos:** el nombre debe coincidir
  entre identificación y documento bancario, escrito con caracteres latinos
  (sin caracteres especiales que el formulario no acepte) [Confirmado].
- **Mayor de edad:** la cuenta individual requiere ser mayor de 18 años.
- **Una cuenta por correo/teléfono:** el correo y teléfono de tu HUAWEI ID
  quedan ligados a esta cuenta de desarrollador; no podrás usarlos para otra.
- **Individual ≠ empresa:** una cuenta verificada como individual **no puede
  convertirse** después en cuenta de empresa [Confirmado]. Para CharmWave,
  individual es suficiente.
- No compartas fotos de tus documentos fuera del portal oficial de Huawei.

---

## 3. Instalar DevEco Studio en tu Mac y abrir el proyecto

Documentación oficial de instalación:
https://developer.huawei.com/consumer/en/doc/harmonyos-guides/ide-software-install

- [ ] Descarga **DevEco Studio** desde el sitio de desarrolladores de Huawei
  (requiere iniciar sesión con tu HUAWEI ID). Elige la versión según tu chip:
  **ARM** (Apple Silicon, M1/M2/M3…) o **x86** (Intel). Si no sabes tu chip:
  menú Apple → Acerca de esta Mac.
- [ ] Instala y abre DevEco Studio; completa el asistente inicial y deja que
  descargue los SDK que pida. Asegúrate de incluir el SDK de **Lite
  Wearable** si el asistente lo ofrece como componente.
- [ ] Inicia sesión en DevEco Studio con tu HUAWEI ID si lo solicita.
- [ ] Abre el proyecto: **File → Open** y selecciona la carpeta
  [`watch/`](../watch/) de este repo.
- [ ] **Reconcilia la plantilla** [Pendiente de validar]: los valores de
  `apiVersion`/`compatibleSdkVersion` y archivos de build de `watch/` son un
  esqueleto plausible, no verificado contra un GT 6 Pro. Crea además un
  proyecto nuevo con la plantilla **`[Lite] Empty Ability`** y compara:
  estructura de carpetas, `config.json`, versiones de API. Si difieren,
  confía en la plantilla generada por tu versión de DevEco Studio y mueve ahí
  las fuentes de CharmWave.
- [ ] Prueba primero en el **simulador Lite** de DevEco Studio: la UI de
  CharmWave corre con transporte simulado (stub), sin necesidad de cuenta
  verificada ni firma. Esto valida pantalla y estados antes de tocar el
  reloj.

---

## 4. Obtener el UDID de tu GT 6 Pro

El UDID identifica tu reloj para autorizar la instalación de depuración. Se
obtiene con **DevEco Assistant**, la app compañera de depuración, junto con
**Huawei Health** (donde ya tienes emparejado el reloj).

Referencia oficial (artículo de Huawei Developers sobre apps Lite Wearable en
relojes GT):
https://medium.com/huawei-developers/running-lite-wearable-apps-on-huawei-gt-devices-d4d26db1251c

Pasos:

- [ ] En tu Android, instala **DevEco Assistant** (se descarga desde el sitio
  de desarrolladores de Huawei / DevEco Studio; sigue el enlace que indique
  la documentación oficial).
- [ ] Abre **Huawei Health** y confirma que tu GT 6 Pro está emparejado y
  conectado.
- [ ] Abre **DevEco Assistant**, ve a la pestaña **Lite Wearable** y toca
  **Connect**.
- [ ] Empareja/conecta con tu reloj cuando lo pida y acepta los permisos.
- [ ] Una vez conectado, la app muestra el **UDID** del reloj: una cadena de
  **64 caracteres**. Cópiala completa, sin espacios, y guárdala en un lugar
  seguro (la necesitarás en el paso 5; no la subas al repo).

> ⚠️ La documentación oficial describe este flujo con **teléfono Huawei**.
> Con un Android de otra marca el flujo puede variar o fallar
> **[Pendiente de validar en tu caso]**. Si DevEco Assistant no conecta,
> revisa el paso 10 antes de rendirte: es el punto más frágil de toda la
> cadena.

---

## 5. AppGallery Connect: proyecto, app y dispositivo

Con la cuenta ya verificada (paso 2), entra a **AppGallery Connect** desde la
consola de desarrollador.

Documentación oficial para registrar dispositivos:
https://developer.huawei.com/consumer/en/doc/app/agc-help-add-device-0000002283189937

- [ ] Crea un **proyecto** nuevo (p. ej. `CharmWave`).
- [ ] Dentro del proyecto, agrega una **app HarmonyOS** para reloj deportivo /
  Lite Wearable (Sports watch).
- [ ] El **bundle name** debe ser exactamente
  `com.brun3y.charmwave.watch`, el mismo que declara
  [`watch/entry/src/main/config.json`](../watch/entry/src/main/config.json)
  [Confirmado en el repo]. Si no coinciden, la firma fallará (paso 10).
- [ ] Registra tu reloj como dispositivo de depuración: en la sección de
  dispositivos (Devices / Add device) pega el **UDID** del paso 4 y ponle un
  nombre reconocible (p. ej. `GT 6 Pro Bruney`). Puedes registrar hasta
  **100 dispositivos por año** [Confirmado].

---

## 6. Firma paso a paso: llave, certificado y perfil

La firma para Lite Wearable es **manual** (la firma automática no aplica)
[Confirmado]. Son tres piezas que se generan en cadena:

### 6.1 Generar llave (.p12) y CSR (.csr) en DevEco Studio

- [ ] En DevEco Studio: **Build → Generate Key and CSR**.
- [ ] Elige dónde guardar la llave (fuera del repo, p. ej. una carpeta
  privada de tu Mac) y crea la contraseña del almacén de llaves.
- [ ] Define el **alias** de la llave y su contraseña (puede ser la misma).
- [ ] Completa los datos del certificado (nombre, organización, país `MX`,
  etc.) y genera. Obtienes:
  - `*.p12` — tu llave privada. **Guárdala con sus contraseñas y alias en un
    gestor de contraseñas; si la pierdes, tendrás que rehacer certificado y
    perfil.**
  - `*.csr` — la solicitud que subirás a Huawei.

### 6.2 Certificado de depuración (.cer) en AppGallery Connect

- [ ] En AppGallery Connect ve a **Certificates, app IDs and profiles →
  Certificates → New**.
- [ ] Tipo: **Debug** (depuración). Ponle un nombre (p. ej.
  `charmwave-debug`).
- [ ] Sube el archivo `.csr` del paso 6.1 y confirma.
- [ ] Descarga el certificado generado: archivo **`.cer`**. Guárdalo junto a
  la llave, fuera del repo.

### 6.3 Perfil de aprovisionamiento (.p7b)

- [ ] En **Certificates, app IDs and profiles → Profiles → New**.
- [ ] Tipo: **Debug**. Selecciona:
  - [ ] La **app** `com.brun3y.charmwave.watch` (paso 5).
  - [ ] El **certificado** `.cer` del paso 6.2.
  - [ ] El **dispositivo** (tu GT 6 Pro registrado con UDID, paso 5).
- [ ] Genera y descarga el perfil: archivo **`.p7b`**.

### 6.4 Configurar la firma en DevEco Studio

- [ ] Abre el proyecto `watch/` y ve a **File → Project Structure → Signing
  Configs** (o la sección de firma que muestre tu versión).
- [ ] Configura la firma manual indicando:
  - [ ] **Store file:** tu `.p12` + contraseña del almacén.
  - [ ] **Key alias** + contraseña de la llave.
  - [ ] **Certpath:** el `.cer` descargado.
  - [ ] **Profile:** el `.p7b` descargado.
- [ ] Aplica/guarda. DevEco Studio puede escribir estas rutas en
  `build-profile.json5`: revisa que **no** queden contraseñas en texto plano
  en archivos que vayas a commitear; si aparecen, no subas ese cambio.

**Qué archivo es qué, en una frase:** el `.p12` prueba que eres tú, el `.cer`
es Huawei reconociendo tu llave, y el `.p7b` es el permiso que dice «esta app,
firmada con este certificado, puede instalarse en este reloj». **Ninguno se
sube al repo** (el `.gitignore` de `watch/` ya los excluye).

---

## 7. Compilar el .hap firmado

- [ ] Con la firma configurada, en DevEco Studio: **Build → Build Hap(s)**
  (o Build App(s), según versión).
- [ ] Espera a que termine sin errores de firma. El `.hap` firmado queda en
  la carpeta de salida del módulo `entry` (típicamente
  `entry/build/default/outputs/default/` o similar; DevEco Studio muestra la
  ruta en la consola de build) [Pendiente de validar la ruta exacta en tu
  versión].
- [ ] Copia el `.hap` a tu Android (cable, Drive, mensajería a ti mismo…).
  Es un archivo de depuración ligado a tu reloj: no lo compartas
  públicamente.

---

## 8. Instalar en el reloj

- [ ] En tu Android, abre **Huawei Health** y confirma que el GT 6 Pro está
  conectado.
- [ ] Abre **DevEco Assistant**, pestaña **Lite Wearable**, conecta con el
  reloj (como en el paso 4).
- [ ] Ve a **Apps → Install** y selecciona el `.hap` que copiaste.
- [ ] Espera la confirmación y busca la app en el reloj: debería aparecer
  **CharmWave** en la lista de aplicaciones. Ábrela y verifica que se ve la
  pantalla (avatar, estado, botón Hablar) con la respuesta simulada del stub.

> 🧪 **Primera prueba recomendada: hola mundo antes que CharmWave.** Hay un
> reporte de diciembre de 2026 de un GT 6 Pro (HarmonyOS 6.1.0.118) donde
> incluso el proyecto `[Lite] Empty Ability` sin modificar se instala pero
> abre en **pantalla negra** (citado en [`../research.md`](../research.md)).
> Por eso el primer `.hap` que instales debería ser la plantilla vacía:
> si esa no abre, el problema es de SDK/versión, no de CharmWave, y se itera
> con versiones de DevEco Studio/SDK antes de culpar a nuestro código.

---

## 9. Wear Engine (después): comunicación real reloj ↔ teléfono

Instalar la app no basta para que hable con tu Android: el transporte real
(mensajes y archivos entre la app del reloj y la app puente **Charm**) usa
**Wear Engine**, que requiere aprobación aparte. Empieza este trámite en
paralelo porque tarda **1–2 semanas** [Confirmado].

Documentación oficial:

- Aplicar a Wear Engine:
  https://developer.huawei.com/consumer/en/doc/connectivity-Guides/applying-wearengine-0000001050777982
- Prerrequisito, servicio HUAWEI ID:
  https://developer.huawei.com/consumer/en/doc/connectivity-Guides/registering-applying-account-0000001050818011

Pasos:

- [ ] **Prerrequisito HUAWEI ID service:** en AppGallery Connect, habilita el
  servicio de HUAWEI ID para tu proyecto registrando el **package name** de la
  app Android Charm y la **huella SHA-256** de su certificado de firma.
- [ ] Ve a **App services → Wear Engine** y presenta la solicitud para tu
  app.
- [ ] Como desarrollador individual, el permiso básico incluye
  **DEVICE_MANAGER** (mensajes y archivos P2P entre reloj y teléfono) y
  **NOTIFY** (notificaciones con plantilla) [Confirmado]. Es lo que
  CharmWave necesita: mensajes ≤1 KB y archivos ≤4 MB.
- [ ] Describe el uso de datos con honestidad: app personal, el reloj envía
  comandos al teléfono del mismo usuario y recibe respuestas en texto; sin
  recolección de datos de terceros.
- [ ] Espera la aprobación (**1–2 semanas**) y atiende cualquier correo de
  Huawei pidiendo aclaraciones.
- [ ] Con la aprobación, descarga el `wearengine.js` oficial y colócalo en
  `watch/entry/src/main/js/MainAbility/wearengine/` (hoy esa carpeta solo
  tiene un README explicando el hueco), y completa el SDK de Wear Engine en
  la app Android.

---

## 10. Problemas frecuentes

- **Verificación de identidad rechazada.** Causas típicas: documento borroso
  o recortado, nombre distinto entre identificación y documento bancario,
  documento bancario sin nombre completo o vencido. Revisa el motivo en el
  correo/consola, corrige y reenvía. FAQ oficial:
  https://developer.huawei.com/consumer/en/doc/help/identityverfication-0000001053292680
- **UDID incorrecto o incompleto.** Debe tener 64 caracteres, sin espacios.
  Vuelve a copiarlo desde DevEco Assistant; un solo carácter mal y el perfil
  no autorizará tu reloj.
- **Firma / perfil que no coinciden (signing mismatch).** Casi siempre es
  una de tres: el `.p7b` se generó con otro certificado, el perfil no incluye
  tu UDID, o el bundle name de la consola difiere del proyecto. Regenera el
  perfil seleccionando app + certificado + dispositivo correctos.
- **Bundle name distinto entre consola y proyecto.** Debe ser
  `com.brun3y.charmwave.watch` en ambos lados: AppGallery Connect y
  [`watch/entry/src/main/config.json`](../watch/entry/src/main/config.json).
- **Pantalla negra al abrir la app.** Reportado en GT 6 Pro con HarmonyOS
  6.1.0.118 incluso con la plantilla vacía. Prueba primero el
  `[Lite] Empty Ability`; si también falla, prueba otra versión de DevEco
  Studio/SDK y revisa `apiVersion`/`compatibleSdkVersion` contra la plantilla
  fresca. [Pendiente de validar en tu unidad]
- **DevEco Assistant no descarga o no conecta.** Verifica: Huawei Health
  abierto y reloj conectado, Bluetooth encendido, permisos concedidos a
  DevEco Assistant, y que reloj y teléfono estén cerca. Recuerda que el flujo
  oficial asume teléfono Huawei; en Android de otra marca puede requerir
  reintentos o no funcionar [Pendiente de validar en tu caso].
- **La app se instala pero no aparece.** Reinicia el reloj, revisa la lista
  completa de aplicaciones y confirma que instalaste el `.hap` firmado de
  depuración (no uno sin firmar).

---

## 11. Checklist final (imprimible)

**Cuenta**
- [ ] Entré a developer.huawei.com con mi HUAWEI ID existente
- [ ] Verificación de identidad **Individual**, país **México**
- [ ] INE o pasaporte vigente escaneado, legible
- [ ] Documento bancario con nombre completo, vigencia ≥6 meses
- [ ] Solicitud enviada → correo de aprobación recibido (1–2 días hábiles)

**Herramientas**
- [ ] DevEco Studio instalado en la Mac (ARM o x86 según chip)
- [ ] Proyecto `watch/` abierto; UI probada en el simulador Lite
- [ ] Plantilla `[Lite] Empty Ability` creada para reconciliar versiones

**Reloj y consola**
- [ ] DevEco Assistant instalado en el Android; reloj conectado vía Huawei Health
- [ ] UDID del GT 6 Pro copiado (64 caracteres)
- [ ] Proyecto creado en AppGallery Connect
- [ ] App HarmonyOS registrada con bundle `com.brun3y.charmwave.watch`
- [ ] Dispositivo registrado con el UDID

**Firma**
- [ ] Llave `.p12` + `.csr` generados; contraseñas y alias guardados
- [ ] Certificado Debug `.cer` descargado
- [ ] Perfil Debug `.p7b` descargado (app + certificado + UDID)
- [ ] Signing Configs configurado en DevEco Studio; nada de esto en el repo

**Instalación**
- [ ] `.hap` de la plantilla vacía instalado y abre en el reloj (hola mundo)
- [ ] `.hap` de CharmWave compilado, copiado al Android e instalado
- [ ] CharmWave abre en el GT 6 Pro y muestra su pantalla

**Wear Engine (en paralelo)**
- [ ] HUAWEI ID service habilitado (package + SHA-256 de la app Charm)
- [ ] Solicitud de Wear Engine enviada → aprobación recibida (1–2 semanas)
- [ ] `wearengine.js` oficial colocado en el proyecto del reloj

---

*Guía de CharmWave. Contexto y fuentes en [`../research.md`](../research.md);
diseño de integración con Muse en [`integration.md`](integration.md).*
