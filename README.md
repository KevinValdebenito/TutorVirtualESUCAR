# Tutor Virtual ESUCAR

**Aplicación Móvil de Acompañamiento Académico para la Escuela de Suboficiales de Carabineros**

Proyecto desarrollado para la asignatura **Desarrollo de Aplicaciones Móviles (DSY1105)** — **Evaluación Final Transversal (EFT)**, Duoc UC.

---

## 1. Integrantes del Equipo

| Integrante | GitHub | Rol en el equipo |
| :--- | :--- | :--- |
| **Kevin Valdebenito** | [@KevinValdebenito](https://github.com/KevinValdebenito) | Arquitectura MVVM, POO y roles, microservicios Spring Boot, seguridad JWT/Keystore, pruebas unitarias (JaCoCo) y firma de APK release |
| **Benjamín Sepúlveda** | [@benjasepulvedar-prog](https://github.com/benjasepulvedar-prog) | Integración API externa Crossref (Retrofit), módulo Guía Metodológica, vistas y flujo de navegación |
| **Javier Gajardo** | [@jagajardop-sys](https://github.com/jagajardop-sys) | Apoyo en desarrollo de módulos locales y documentación inicial |

* **Carrera:** Ingeniería en Informática / Analista Programador
* **Institución:** Duoc UC — 4to Semestre
* **Tablero de planificación (Trello):** [TutorVirtualESUCAR en Trello](https://trello.com/b/8Bbj3fFc/tutorvirtualesucar)

---

## 2. Repositorios del Código Fuente

El proyecto completo está dividido en dos repositorios públicos con flujo Git Flow (`main`, `develop`, `feature/*`, `chore/*`, `docs/*`):

* **App Móvil Android (Kotlin + Jetpack Compose):** https://github.com/KevinValdebenito/TutorVirtualESUCAR
* **Backend Microservicios (Spring Boot + H2):** https://github.com/KevinValdebenito/TutorVirtualESUCAR_Backend

---

## 3. Funcionalidades Principales y Cumplimiento EFT

### 3.1 Programación Orientada a Objetos (POO) y 4 Roles Diferenciados (IE 1.3.1 / IE 3.1.1)
* Jerarquía explícita en `data/model/UsuarioSistema.kt`: clase abstracta `UsuarioSistema` con 4 subclases polimórficas (`EstudianteUsuario`, `ProfesorGuiaUsuario`, `CoordinadorUsuario`, `AdministradorUsuario`) instanciadas mediante `UsuarioSistemaFactory`.
* Manejo específico de excepciones (`IllegalArgumentException`, `HttpException`, `IOException`) en repositorios y rechazo controlado de roles desconocidos.
* Barra de navegación inferior (`NavigationBar`) y guardas de ruta dinámicas (`ui/navigation/NavegacionRoles.kt` + `MainActivity.kt`) adaptadas al rol autenticado, reforzadas con validación autoritativa en el backend Spring Boot:

| Rol | Rutas habilitadas en barra | Privilegios principales |
| :--- | :--- | :--- |
| **Estudiante** (`ESTUDIANTE`) | Inicio, Guía, FAQ, Avances, Perfil | Consultar Guía Metodológica + Crossref, ver FAQs/Hitos, registrar y eliminar sus propios avances, editar perfil |
| **Profesor Guía** (`PROFESOR_GUIA`) | Inicio, FAQ, Hitos, Perfil | Evaluar hitos, ingresar retroalimentación docente, supervisar avances, CRUD de FAQs |
| **Coordinador Académico** (`COORDINADOR`) | Inicio, FAQ, Hitos, Perfil | Crear/editar/eliminar hitos del Calendario ESUCAR 2026, evaluar hitos, CRUD de FAQs |
| **Administrador** (`ADMINISTRADOR`) | Inicio, Hitos, FAQ, Usuarios, Perfil | Control CRUD completo de usuarios y asignación de roles, hitos, avances y FAQs |

### 3.2 Flujos Obligatorios y Seguridad
* **Inicio de sesión, registro público (`ESTUDIANTE`), recuperación de contraseña en 2 pasos y edición de perfil** con cambio opcional de contraseña sincronizado con `usuarios-service`.
* **Validación desacoplada** en `domain/AuthValidator.kt` y `ViewModel` con retroalimentación visual (`isError`, `Icons.Default.Warning`, `supportingText`) y animaciones (`AnimatedContent`, `AnimatedVisibility`).
* **Token JWT cifrado en reposo** con Android Keystore (`AES/GCM/NoPadding` 256-bit en `KeystoreTokenCrypto.kt`), preferencias de sesión excluidas de respaldo (`backup_rules.xml` y `data_extraction_rules.xml`) y política `network_security_config.xml` (HTTPS por defecto en release; cleartext restringido a hosts locales y entorno `debug`).

### 3.3 Persistencia Dual (Backend + SQLite Offline) y Recursos Nativos (IE 2.3.1 / IE 2.4.1 / IE 3.1.2)
* **Microservicios propios (Spring Boot 4.2 + H2 persistente):**
  * `usuarios-service` (puerto `8081`): autenticación JWT (Nimbus JOSE+JWT HS256), hash `PBKDF2WithHmacSHA256`, recuperación con código hasheado + vencimiento 15 min + limitador atómico de solicitudes, y CRUD de usuarios con RBAC.
  * `academico-service` (puerto `8082`): CRUD de Hitos (fechas estrictas `dd/MM/yyyy`), Avances con propiedad por `autorUsuarioId` extraído del JWT y FAQs, con migrador automático de esquemas legados.
* **Respaldo offline en SQLite (`tutor_esucar.db`) y limitaciones:**
  * *Lectura:* `HitoRepository` y `FaqRepository` consultan `academico-service` cuando hay conexión y actualizan la caché local SQLite; si no hay red (`IOException`), muestran los datos almacenados localmente.
  * *Escritura y limitación:* en `HitoRepository`, registrar/eliminar avances y evaluar/actualizar hitos guardan cambios localmente en SQLite como respaldo ante falta de conexión, pero **no existe una cola de sincronización diferida** que reenvíe automáticamente esos cambios al recuperar la red. Por su parte, crear/eliminar hitos y todas las operaciones de escritura sobre FAQs (crear, editar, eliminar) requieren conexión activa con `academico-service`.
* **API Externa Pública (IE 3.1.3):** consumo de **Crossref API** vía Retrofit (`RetrofitInstance.kt` / `GuiaRepository.kt`) integrado en la pantalla *Guía Metodológica*, completamente independiente de los microservicios propios y SQLite.
* **Recursos Nativos (3 integrados):**
  1. **Cámara** con `FileProvider` para fotografía de credencial (`FotoPerfil.kt`).
  2. **Galería** para selección de imagen desde el dispositivo (`FotoPerfil.kt`).
  3. **Notificaciones locales y alarmas** con `AlarmManager` para recordatorios de entrega de hitos (`RecordatoriosHitos.kt`).

---

## 4. Endpoints Utilizados (Propios y Externos)

### 4.1 Microservicio Propio — `usuarios-service` (`http://<host>:8081`)

| Método | Endpoint | Acceso | Descripción |
| :--- | :--- | :--- | :--- |
| `POST` | `/api/auth/login` | Público | Autentica credenciales y retorna JWT + datos de usuario |
| `POST` | `/api/auth/register` | Público | Registra una nueva cuenta (siempre con rol `ESTUDIANTE`) |
| `POST` | `/api/auth/recover` | Público | Inicia recuperación de contraseña (correo + RUT) con respuesta neutra |
| `POST` | `/api/auth/reset-password` | Público | Valida código temporal de 6 dígitos y actualiza contraseña |
| `GET` | `/api/roles` | Público | Lista el catálogo oficial de los 4 roles y sus permisos |
| `GET` | `/api/usuarios` | Autenticado | Lista usuarios (filtro opcional `?rol=`) |
| `GET` | `/api/usuarios/{id}` | Autenticado | Obtiene detalle de un usuario por ID |
| `POST` | `/api/usuarios` | `ADMINISTRADOR` | Crea usuario institucional asignando cualquiera de los 4 roles |
| `PUT` | `/api/usuarios/{id}` | Propio / `ADMINISTRADOR` | Actualiza perfil, contraseña opcional o rol/estado |
| `DELETE` | `/api/usuarios/{id}` | `ADMINISTRADOR` | Elimina un usuario |

### 4.2 Microservicio Propio — `academico-service` (`http://<host>:8082`)

| Método | Endpoint | Acceso | Descripción |
| :--- | :--- | :--- | :--- |
| `GET` | `/api/hitos` | Público / JWT | Lista hitos del Calendario Académico ESUCAR 2026 |
| `POST` | `/api/hitos` | `COORDINADOR`, `ADMINISTRADOR` | Crea un nuevo hito validando fecha `dd/MM/yyyy` |
| `PUT` | `/api/hitos/{id}` | `PROFESOR_GUIA`, `COORDINADOR`, `ADMINISTRADOR` | Evalúa hito, actualiza estado, avance, fecha o comentarios |
| `DELETE` | `/api/hitos/{id}` | `COORDINADOR`, `ADMINISTRADOR` | Elimina un hito |
| `GET` | `/api/avances` | Autenticado | Lista avances propios (`ESTUDIANTE`) o supervisados (otros roles) |
| `POST` | `/api/avances` | `ESTUDIANTE`, `ADMINISTRADOR` | Registra avance tomando identidad desde el JWT |
| `DELETE` | `/api/avances/{id}` | Propietario / `ADMINISTRADOR` | Elimina un avance |
| `GET` | `/api/faqs` | Público / JWT | Lista preguntas frecuentes (filtros opcionales `?categoria=` y `?q=`) |
| `GET` | `/api/faqs/categorias` | Público / JWT | Lista categorías disponibles de FAQs |
| `POST` / `PUT` / `DELETE` | `/api/faqs` y `/api/faqs/{id}` | `PROFESOR_GUIA`, `COORDINADOR`, `ADMINISTRADOR` | Gestión CRUD de preguntas frecuentes |

### 4.3 API Externa Pública — Crossref

| Método | Endpoint | Descripción |
| :--- | :--- | :--- |
| `GET` | `https://api.crossref.org/works?query=metodologia+investigacion&rows=5` | Obtiene referencias académicas (DOI y títulos) para la pantalla *Guía Metodológica* sin interferir con los microservicios propios |

---

## 5. Arquitectura Modular del Proyecto

```text
TutorVirtualESUCAR/app/src/main/java/cl/duoc/tutorvirtual/
├── MainActivity.kt                      # Scaffold, NavHost, flujo Auth y guardas de ruta
├── TutorApplication.kt                  # Inicialización de AppContainer
├── di/AppContainer.kt                   # Inyección manual de dependencias
├── domain/AuthValidator.kt              # Validaciones puras en Kotlin (100% testeadas)
├── data/
│   ├── local/
│   │   ├── KeystoreTokenCrypto.kt       # Cifrado AES-256-GCM respaldado por Android Keystore
│   │   ├── SesionLocalDataSource.kt     # Persistencia de sesión, token cifrado y host
│   │   ├── TutorDbHelper.kt             # Base de datos local SQLite (offline)
│   │   ├── HitoLocalDataSource.kt       # DAO SQLite de hitos y avances
│   │   ├── FaqLocalDataSource.kt        # DAO SQLite de FAQs
│   │   └── PerfilLocalDataSource.kt     # DAO SQLite de perfil
│   ├── model/                           # UsuarioSistema (POO), Hito, Avance, FAQ, ReferenciaAcademica
│   ├── remote/
│   │   ├── BackendRetrofitFactory.kt    # Clientes Retrofit 8081 y 8082 con interceptor Bearer JWT
│   │   ├── UsuariosApiService.kt / UsuariosDto.kt
│   │   ├── AcademicoApiService.kt / AcademicoDto.kt
│   │   └── ApiService.kt / RetrofitInstance.kt   # Cliente Retrofit externo (Crossref)
│   └── repository/                      # AuthRepository, HitoRepository, FaqRepository, PerfilRepository, GuiaRepository
├── ui/
│   ├── navigation/NavegacionRoles.kt    # Política de destinos y control de acceso por rol
│   ├── components/ContenidoAdaptable.kt # Diseño responsivo teléfono/tablet
│   ├── screens/                         # Login, Register, RecoverPassword, Inicio, Guia, Faq, Avances, AdminUsuarios, Perfil, FotoPerfil
│   ├── theme/                           # Identidad visual institucional Material 3
│   └── viewmodel/                       # AuthViewModel, AdminUsuariosViewModel, HitoViewModel, FaqViewModel, PerfilViewModel, GuiaViewModel
├── notificaciones/RecordatoriosHitos.kt # AlarmManager y notificaciones locales
└── util/FechasHito.kt                   # Parser estricto dd/MM/uuuu
```

---

## 6. Pruebas Unitarias y Cobertura de Código (IE 3.2.1 — Exigencia ≥ 80%)

### App Android (`TutorVirtualESUCAR`)
Configuradas con **JUnit 4**, **MockK**, **kotlinx-coroutines-test** y **JaCoCo 0.8.14** con verificación automática obligatoria (`jacocoTestCoverageVerification` con mínimo `0.80` en líneas).

* **Última ejecución registrada:** `16/12/2026` sobre los commits `216c63f` (PR `#14`) y `f9dba06` (PR `#15`) mediante `.\gradlew.bat testDebugUnitTest jacocoTestReport jacocoTestCoverageVerification compileDebugAndroidTestKotlin`.
* **Pruebas unitarias JVM:** **48 / 48 aprobadas** (0 fallos).
* **Pruebas de interfaz Compose UI (`androidTest`):** 5 pruebas en `NavegacionRolesUiTest.kt` que validan la barra inferior y guardas de ruta por rol (compilación verificada con `compileDebugAndroidTestKotlin`; su ejecución requiere emulador o dispositivo Android vía `.\gradlew.bat connectedDebugAndroidTest`).
* **Cobertura medida por JaCoCo sobre lógica de negocio, seguridad de sesión y navegación:**
  * **Líneas:** **96.8%** (`1652 / 1707`)
  * **Instrucciones:** **90.5%** (`10548 / 11657`)
  * **Ramas:** **80.6%** (`374 / 464`)

| Paquete lógico | Cobertura de líneas |
| :--- | :---: |
| `domain` (`AuthValidator`) | **100.0%** |
| `util` (`FechasHito`) | **100.0%** |
| `ui/navigation` (`NavegacionRoles`) | **100.0%** |
| `ui/viewmodel` (los 6 ViewModels) | **99.2%** |
| `data/repository` (los 5 Repositorios) | **97.6%** |
| `data/model` (Jerarquía POO y modelos) | **96.9%** |
| `data/local` (`AesGcmTokenCrypto` y `SesionLocalDataSource`) | **90.7%** |
| `data/remote` (Retrofit Factory y DTOs) | **88.2%** |

### Backend Spring Boot (`TutorVirtualESUCAR_Backend`)
* **Última ejecución registrada:** `16/12/2026` sobre `main` (`cfd08dd`) mediante `.\mvnw.cmd clean verify`.
* `usuarios-service`: **6 / 6 pruebas aprobadas**, **89.1%** cobertura de líneas (`jacoco:check` ≥ 80% OK).
* `academico-service`: **7 / 7 pruebas aprobadas** (incluye migración sobre H2 persistente legado), **95.9%** cobertura de líneas (`jacoco:check` ≥ 80% OK).

---

## 7. APK Firmado y Configuración de Firma (IE 3.3.1)

* **APK Release firmado en el repositorio:** [`release/TutorVirtualESUCAR-release-signed.apk`](release/TutorVirtualESUCAR-release-signed.apk) (`2.05 MB`, compilado con `assembleRelease` y optimizado con R8 en el commit `f9dba06`, `16/12/2026`).
* **Verificación ejecutada localmente con Android SDK `build-tools 36.1.0`:**
  ```powershell
  apksigner verify --verbose --print-certs release/TutorVirtualESUCAR-release-signed.apk
  ```
  * Resultado registrado: **Verifies** (`APK Signature Scheme v2: true`, `v3: true`)
  * Certificado: `CN=Tutor Virtual ESUCAR, OU=DSY1105, O=Duoc UC, L=Santiago, ST=RM, C=CL` (`RSA 2048-bit`)
  * Huella SHA-256: `2f7804c02e83be5e0ef70d3651d0b3ad39475e4f5e605296d9bb5a6005da475f`
* **Ubicación del archivo `.jks` y política de seguridad:**
  * Ruta local configurada en Gradle: `app/keystore/tutorvirtual-release.jks` (alias `tutorvirtual-esucar`).
  * Por buenas prácticas de seguridad en repositorios públicos, tanto `/app/keystore/` como `keystore.properties` están excluidos en `.gitignore`. La plantilla de configuración está disponible en [`keystore.properties.example`](keystore.properties.example) y la configuración técnica de `signingConfigs` junto con la tarea `verifyReleaseSigningConfig` (que impide generar releases sin firma válida) está en [`app/build.gradle.kts`](app/build.gradle.kts).
  * El archivo `.jks` local se conserva fuera del repositorio público para su presentación en AVA y defensa técnica.

---

## 8. Instrucciones para Ejecutar el Proyecto

### Requisitos previos
* **JDK 17 o superior** (verificado con Adoptium JDK 25 / Java 17 target).
* **Android Studio** con Android SDK API 37 (mínimo API 26 para emulador o dispositivo físico).

### Paso 1: Clonar e iniciar los microservicios (Backend)
```powershell
git clone https://github.com/KevinValdebenito/TutorVirtualESUCAR_Backend.git
cd TutorVirtualESUCAR_Backend
.\iniciar-backend.ps1
```
El script detecta un JDK ≥ 17, genera un `JWT_SECRET` aleatorio en memoria compartido entre ambos servicios e inicia:
* `usuarios-service` en `http://localhost:8081`
* `academico-service` en `http://localhost:8082`

#### Cuentas de demostración precargadas (datos sintéticos ESUCAR)
| Rol | Correo | Contraseña | RUT |
| :--- | :--- | :--- | :--- |
| Estudiante | `rodrigo.morales@esucar.cl` | `Esucar2026!` | `18.345.678-9` |
| Profesor Guía | `nelson.melo@esucar.cl` | `Guia2026!` | `12.456.789-0` |
| Coordinador Académico | `claudia.fuentes@esucar.cl` | `Coord2026!` | `14.222.333-4` |
| Administrador | `admin@esucar.cl` | `Admin2026!` | `11.111.111-1` |

### Paso 2: Clonar y ejecutar la App Android
```powershell
git clone https://github.com/KevinValdebenito/TutorVirtualESUCAR.git
cd TutorVirtualESUCAR
```
1. Abrir `TutorVirtualESUCAR` en Android Studio y ejecutar en un **Emulador Android (API 26+)** (usa `10.0.2.2` por defecto) o en un dispositivo físico (configurando la IP LAN del PC desde el ícono de servidor en la pantalla de Login).
2. Alternativamente, compilar desde terminal:
   ```powershell
   .\gradlew.bat assembleDebug
   ```

### Paso 3: Ejecutar pruebas unitarias y reporte JaCoCo
```powershell
.\gradlew.bat testDebugUnitTest jacocoTestReport jacocoTestCoverageVerification
```
El reporte HTML se genera en `app/build/reports/jacoco/jacocoTestReport/html/index.html`.

### Paso 4: Regenerar el APK Release firmado
1. Copiar `keystore.properties.example` como `keystore.properties` (ignorado por Git) completando las credenciales del keystore ubicado en `app/keystore/tutorvirtual-release.jks` (o definir las variables de entorno `RELEASE_STORE_FILE`, `RELEASE_STORE_PASSWORD`, `RELEASE_KEY_ALIAS`, `RELEASE_KEY_PASSWORD`).
2. Ejecutar:
   ```powershell
   .\gradlew.bat assembleRelease
   ```
   El ejecutable firmado queda en `app/build/outputs/apk/release/app-release.apk`.

---

## 9. Evidencia de Trabajo Colaborativo (Git Flow y Commits)

El proyecto sigue el flujo **Git Flow** con integración mediante **Pull Requests** hacia `develop` y promoción controlada hacia `main`, coordinado con el tablero [Trello del equipo](https://trello.com/b/8Bbj3fFc/tutorvirtualesucar).

### Commits registrados por integrante

| Integrante | Repo App Android (`TutorVirtualESUCAR`) | Repo Backend (`TutorVirtualESUCAR_Backend`) | Principales aportes |
| :--- | :---: | :---: | :--- |
| **Kevin Valdebenito** (`Kevin Valdebenito` / `KevinValdebenito`) | 33 commits (+ PRs #1–#15) | 32 commits (PRs #1–#8) | Microservicios Spring Boot, POO y 4 roles, autenticación/seguridad Keystore, integración Retrofit `8081`/`8082`, pruebas unitarias + JaCoCo (96.8%), firma APK release |
| **Benjamín Sepúlveda** (`benjasepulvedar-prog`) | 12 commits (incl. PR #12) | — | Consumo API externa Crossref (`feature/consumo-api-rest`), Guía Metodológica, vistas y navegación |
| **Javier Gajardo** (`jagajardop-sys`) | 4 commits (ramas de desarrollo) | — | Módulos base y documentación inicial del proyecto |

### Pull Requests integrados principales (App Android)
* `PR #1`–`PR #10`: Navegación, FAQ, Avances, Perfil, Cámara/Galería, Alarmas/Notificaciones, Diseño Institucional y documentación parcial.
* `PR #12` (`feature/consumo-api-rest`): Integración API externa Crossref (`@benjasepulvedar-prog`).
* `PR #13` (`feature/poo-y-autenticacion`): Jerarquía POO, 4 roles con navegación dinámica, cifrado JWT Keystore e integración completa con `usuarios-service` (8081) y `academico-service` (8082).
* `PR #14` (`feature/pruebas-unitarias`): 48 pruebas unitarias (JUnit + MockK + Coroutines Test), 5 pruebas Compose UI y JaCoCo 96.8% con umbral ≥ 80%.
* `PR #15` (`chore/firma-apk-release`): Configuración de firma segura (`signingConfigs` + bloqueo sin credenciales) y APK release firmado y verificado.

---

## Carácter Académico e Identidad Visual

Este repositorio corresponde a un **prototipo estudiantil no oficial** desarrollado con fines académicos para Duoc UC. Los datos de usuarios y trabajos de título son ficticios/sintéticos y los recursos institucionales se incorporaron sin alterar sus proporciones desde fuentes públicas ([portal ESUCAR](https://sigaesucar.carabineros.cl/) y [Kit Digital Gobierno de Chile](https://kitdigital.gob.cl/manual-normas-graficas/)).
