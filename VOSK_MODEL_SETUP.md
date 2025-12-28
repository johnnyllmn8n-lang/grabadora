# INSTRUCCIONES IMPORTANTES - MODELO VOSK

## ⚠️ PASO CRÍTICO: Descargar el Modelo de Vosk

El modelo de reconocimiento de voz NO está incluido en este proyecto debido a su tamaño (39MB).
Debes descargarlo manualmente ANTES de compilar la aplicación.

## 📥 Pasos para Descargar e Instalar el Modelo

### 1. Descargar el Modelo
Descarga el modelo español pequeño desde:
**https://alphacephei.com/vosk/models/vosk-model-small-es-0.42.zip**

### 2. Descomprimir
Extrae el archivo ZIP descargado.

### 3. Renombrar
Renombra la carpeta descomprimida (probablemente se llama `vosk-model-small-es-0.42`) a:
**`model-es`**

### 4. Copiar a Assets
Copia la carpeta `model-es` completa a:
```
app/src/main/assets/model-es/
```

### 5. Verificar Estructura
La estructura final debe verse así:
```
app/src/main/assets/
└── model-es/
    ├── am/
    │   └── (archivos del modelo acústico)
    ├── conf/
    │   └── mfcc.conf
    ├── graph/
    │   ├── phones/
    │   └── (otros archivos)
    └── README
```

## ✅ Verificación

Antes de compilar, asegúrate de que existe el archivo:
```
app/src/main/assets/model-es/README
```

Si este archivo existe, el modelo está correctamente instalado.

## 🚀 Después de Instalar el Modelo

1. Sincroniza el proyecto en Android Studio
2. Compila la aplicación: `./gradlew assembleDebug`
3. Instala en tu dispositivo Android

## ❌ Si NO Instalas el Modelo

La aplicación se cerrará al intentar iniciar el servicio de escucha, mostrando un error en Logcat:
```
Failed to unpack model
```

## 📝 Nota sobre el Tamaño

- El modelo pesa aproximadamente 39MB
- Es necesario para el reconocimiento de voz offline en español
- Solo se carga una vez al iniciar el servicio
- No requiere conexión a internet después de instalado

## 🔗 Enlace Directo

https://alphacephei.com/vosk/models/vosk-model-small-es-0.42.zip

---

**¿Por qué no está incluido?**
Los modelos de Vosk son demasiado grandes para incluirlos en repositorios Git.
Deben descargarse por separado para mantener el proyecto ligero.
