# Grabadora de Voz Activada por Voz

Aplicación Android de grabación de audio activada por voz que utiliza reconocimiento de voz offline (Vosk) para detectar frases de inicio y detención.

## 🎯 Características Principales

- ✅ **100% Offline** - No requiere conexión a internet (después de la descarga inicial del modelo)
- 🎤 **Detección de Comandos por Voz** - Usa Vosk para iniciar ("hay que empezar") y detener ("hay que detenerse") grabaciones.
- 📁 **Fácil Acceso a Grabaciones** - Los archivos se guardan en la carpeta pública de "Descargas".
- 🔋 **Optimizado para Batería** - Servicio en primer plano eficiente.
- 📱 **Interfaz Moderna** - Jetpack Compose con Material3.
- 🎵 **Alta Calidad de Audio** - Codec AAC a 128kbps.
- 🔔 **Notificaciones Inteligentes** - Control desde la barra de notificaciones.

## 📋 Requisitos

- Android Studio Hedgehog (2023.1.1) o superior
- Android SDK 26+ (Android 8.0 Oreo)
- Dispositivo Android físico o emulador con Android 8.0+
- Conexión a internet en el primer inicio para descargar el modelo de voz.

## 🚀 Configuración Inicial

### 1. Descarga Automática del Modelo
El modelo de reconocimiento de voz de Vosk (39MB) se descargará automáticamente la primera vez que inicies la aplicación. Asegúrate de tener una conexión a internet estable.

### 2. Sincronizar el Proyecto
1. Abre el proyecto en Android Studio.
2. Espera a que Gradle sincronice las dependencias.
3. Si hay errores, haz clic en "Sync Project with Gradle Files".

### 3. Compilar la Aplicación
```bash
# Desde la terminal de Android Studio o línea de comandos:
./gradlew assembleDebug
```
O usa el botón "Build" en Android Studio.

## 📱 Instalación en Dispositivo

### Opción 1: Desde Android Studio
1. Conecta tu dispositivo Android por USB.
2. Habilita "Depuración USB" en las opciones de desarrollador.
3. Haz clic en el botón "Run" (▶️) en Android Studio.

### Opción 2: APK Manual
```bash
# Compilar APK
./gradlew assembleDebug

# Instalar en dispositivo conectado
adb install app/build/outputs/apk/debug/app-debug.apk
```

## 🎮 Uso de la Aplicación

### Primera Vez
1.  **Descarga del Modelo**: Al abrir la app, se mostrará una pantalla de descarga para el modelo de voz. Espera a que finalice.
2.  **Permisos**: Se solicitarán permisos:
    *   🎤 Micrófono (obligatorio)
    *   🔔 Notificaciones (recomendado)
3.  **Optimización de Batería**:
    *   La app te pedirá desactivar la optimización de batería.
    *   Esto es IMPORTANTE para que el servicio funcione continuamente.

### Funcionamiento Normal
1.  **Iniciar Servicio**:
    *   Presiona el botón "INICIAR SERVICIO".
    *   Verás una notificación persistente: "🎤 Escuchando...".
2.  **Activar Grabación por Voz**:
    *   Di claramente: **"Hay que empezar"**.
    *   La app detectará la frase y comenzará a grabar automáticamente.
3.  **Detener Grabación por Voz**:
    *   Mientras grabas, di claramente: **"Hay que detenerse"**.
    *   La grabación se detendrá y se guardará.
    *   La aplicación volverá al modo "Escuchando...", lista para una nueva grabación.
4.  **Detener Grabación Manualmente**:
    *   Presiona el botón "DETENER GRABACIÓN" en la pantalla.
    *   O usa el botón "DETENER" en la notificación.
5.  **Detener Servicio**:
    *   En modo escucha, presiona "Detener Servicio".

### Ubicación de las Grabaciones
Los archivos de audio se guardan en la carpeta pública de **Descargas**, dentro de una subcarpeta llamada `GrabadoraVoz`.

**Ruta:**
```
/storage/emulated/0/Download/GrabadoraVoz/
```

## 🏗️ Arquitectura del Proyecto
```
app/src/main/java/com/example/grabadoravoz/
├── MainActivity.kt                      # Actividad principal y lógica de UI
├── model/
│   ├── DownloadState.kt                # Estados de la descarga del modelo
│   └── RecordingState.kt               # Estados de la app (Idle, Listening, Recording)
├── service/
│   └── VoiceListeningService.kt        # Servicio en primer plano
├── vosk/
│   ├── ModelDownloader.kt              # Descarga y extrae el modelo de Vosk
│   └── VoskManager.kt                  # Gestor de reconocimiento de voz
├── recorder/
│   └── AudioRecorder.kt                # Grabador de audio con MediaRecorder
├── notification/
│   └── NotificationHelper.kt           # Gestor de notificaciones
├── util/
│   └── PermissionHelper.kt             # Gestor de permisos
└── ui/
    ├── MainScreen.kt                   # Pantalla principal Compose
    ├── ModelDownloadScreen.kt          # Pantalla de descarga del modelo
    ├── components/
    │   ├── PulsingMicIcon.kt           # Icono animado
    │   └── RecordingTimer.kt           # Cronómetro de grabación
    └── theme/
        ├── Color.kt
        ├── Theme.kt
        └── Type.kt
```

## 🔧 Tecnologías Utilizadas
- **Kotlin & Coroutines**
- **Jetpack Compose & Material3**
- **Vosk** para reconocimiento de voz offline
- **OkHttp** para descarga de archivos
- **MediaStore API** para guardar archivos
- **Foreground Service** para operación en segundo plano

---
