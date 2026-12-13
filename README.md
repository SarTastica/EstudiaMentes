# EstudiaMentes

## Índice

1. [Autores](#autores)
2. [Descripción y objetivos](#descripción-y-objetivos)
3. [Funcionalidades](#funcionalidades)
4. [Capturas de pantalla](#capturas-de-pantalla)
5. [Tecnologías y versiones](#tecnologías-y-versiones)
6. [Arquitectura](#arquitectura)
7. [Configuración, compilación y ejecución](#configuración-compilación-y-ejecución)
8. [Servicios y recursos](#servicios-y-recursos)
9. [Gestión del proyecto](#gestión-del-proyecto)

## Autores
  - [Eduardo Arbelo Rua-Figueroa](https://github.com/edulanarf)
  - [Salwa Madani Lazaar](https://github.com/SarTastica)

## Descripción y objetivos
App enfocada en el estudio individual o en grupo. **EstudiaMentes** permite cronometrar el tiempo que dedicas a estudiar y asignar tiempos de descanso. También permite la creación de grupos incluyendo en estos un chat, gráficas de los tiempos estudiados de cada integrante y una manera de compartir archivos, además de un sistema de gamificación con un prado virtual personalizable.  
El público objetivo de la app son estudiantes de enseñanzas medias y universitarias que quieren organizar el tiempo al estudiar y mantener la motivación viendo cómo los compañeros de su grupo hacen lo mismo.  

Objetivos de la app:  
- Ayudar a gestionar el tiempo de estudio y descansos a los estudiantes.
- Incentivar la constancia mediante un sistema de recompensas (manzanas y prado virtual).
- Facilitar una manera de compartir apuntes, archivos y mensajes a través de salas de estudio.
- Ofrecer estadísticas semanales del tiempo estudiado (individual y en grupo).

## Funcionalidades
- **Autenticación y perfil académico**: Registro e inicio de sesión con correo electrónico, Google y Facebook, recuperación de contraseña y perfil editable (nombre único, centro educativo, rama, objetivos y foto/cabecera).
- **Cronómetro de estudio y prado virtual**: Medir el tiempo estudiado con modos configurables (*Leve*, *Clásico* e *Intenso*), tiempos de descanso y recompensas en manzanas para personalizar un prado interactivo.
- **Estadísticas**: Gráficas semanales del tiempo estudiado de manera individual frente al objetivo diario, y ranking en vivo en salas con árboles evolutivos según las horas acumuladas.
- **Salas de estudio**: Creación de grupos públicos o privados (con código único de 6 dígitos y aforo de hasta 8 miembros) permitiendo enviar mensajes en tiempo real, compartir apuntes y consultar el ranking.
- **Repositorio general de apuntes**: Subida y búsqueda de apuntes (PDF, imágenes y enlaces) filtrados por categorías y etiquetas, visor integrado, sistema de valoraciones (*me gusta* / *no me gusta*) y notificaciones al autor.
- **Notas y lista de tareas (to-do)**: Apartado en la pantalla de inicio para apuntar notas rápidas y gestionar una lista de tareas pendientes sincronizadas en la nube.

## Capturas de pantalla

### Autenticación

<br>
  <p align="center">
    <img src="ImagesReadme/Inicio.jpeg" width="300">
    <img src="ImagesReadme/Login.jpeg" width="300">
    <img src="ImagesReadme/Register.jpeg" width="300">
  </p>
<br>

### Home

<br>
  <p align="center">
    <img src="ImagesReadme/Home1.jpeg" width="300">
    <img src="ImagesReadme/Home2.jpeg" width="300">
  </p>
<br>

### Cronómetro

<br>
  <p align="center">
    <img src="ImagesReadme/Cronometro1.jpeg" width="300">
    <img src="ImagesReadme/Cronometro3.jpeg" width="300">
    <img src="ImagesReadme/Cronometro2.jpeg" width="300">
  </p>
<br>

### Salas

<br>
  <p align="center">
    <img src="ImagesReadme/Salas1.jpeg" width="300">
    <img src="ImagesReadme/Salas2.jpeg" width="300">
    <img src="ImagesReadme/Salas3.jpeg" width="300">
    <img src="ImagesReadme/Salas4.jpeg" width="300">
    <img src="ImagesReadme/Salas5.jpeg" width="300">
  </p>
<br>

### Perfil

<br>
  <p align="center">
    <img src="ImagesReadme/Perfil2.jpeg" width="300">
    <img src="ImagesReadme/Perfil1.jpeg" width="300">
    <img src="ImagesReadme/EditarPerfil1.jpeg" width="300">
  </p>
<br>

## Tecnologías y versiones

- **Lenguaje:** Kotlin
- **Interfaz de usuario:** Jetpack Compose (BOM `2026.02.01`) y Material Design 3
- **Navegación y ciclo de vida:** Navigation Compose `2.8.0`, Activity Compose `1.8.0`, Lifecycle Runtime KTX `2.6.1`
- **Backend y persistencia:** Firebase BOM `33.9.0` (Firebase Authentication, Cloud Firestore, Firebase Storage, Firebase Analytics) y `SharedPreferences`
- **Proveedores OAuth y red:** Facebook Login SDK `18.0.3`, Google Services (`4.5.0`), AndroidX Browser `1.8.0`
- **Carga de imágenes:** Coil Compose `2.7.0` y decodificación de `Bitmap` en Base64
- **Requisitos de compilación:** Android Studio (Ladybug o superior), JDK 11, `minSdk = 24` (Android 7.0), `compileSdk = 37`, `targetSdk = 37`

## Arquitectura

La aplicación sigue una arquitectura modular por capas que separa la interfaz declarativa de la lógica de acceso a datos:

- **`ui/`**: Pantallas y componentes desarrollados íntegramente en **Jetpack Compose**, organizados por módulos (`auth`, `estudio`, `archivos`, `screens`, `setup`, `navigation`, `theme`). El flujo de autenticación implementa el patrón **MVVM** (`AuthViewModel` + `AuthState`), mientras que las pantallas principales gestionan el estado reactivo mediante `remember`, `mutableStateOf` y `DisposableEffect`.
- **`data/`**: Capa de **Repositorios** (`AuthRepository`, `ProfileRepository`, `EstudioTrackerRepository`, `StudyStatsRepository`, `TodoNotesRepository`, `CatalogoEducativoRepository`, `GroupRepository`) que encapsula las consultas y escuchas en tiempo real contra Cloud Firestore y el almacenamiento local en `SharedPreferences`.
- **`model/`**: Clases de dominio que representan las entidades de la aplicación (`User`, `SalaModel`, `ApunteGeneral`, `EstudioModels`).
- **`notifications/`**: Gestión de notificaciones locales y planificación de recordatorios diarios de estudio (`StudyReminderScheduler`).

## Configuración, compilación y ejecución

### 1. Configuración de credenciales (sin claves reales en el repositorio)
Por motivos de seguridad, los archivos con credenciales privadas están excluidos mediante `.gitignore`. Para ejecutar el proyecto en un entorno local:

1. **Firebase (`app/google-services.json`):**
   - Crea un proyecto en la consola de Firebase con el paquete `com.example.estudiamentes`, activa **Authentication** (Correo/Contraseña, Google y Facebook) y **Cloud Firestore**.
   - Descarga el fichero `google-services.json` y colócalo dentro de la carpeta `app/` siguiendo la estructura de `app/google-services.example.json`.

2. **Facebook Login (`local.properties`):**
   - Abre o crea el fichero `local.properties` en la raíz del proyecto y añade los identificadores de tu aplicación de Meta for Developers:
   ```properties
   FACEBOOK_APP_ID=TU_FACEBOOK_APP_ID
   FB_LOGIN_PROTOCOL_SCHEME=fbTU_FACEBOOK_APP_ID
   FACEBOOK_CLIENT_TOKEN=TU_FACEBOOK_CLIENT_TOKEN
