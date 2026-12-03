# Guia de Build — BaiXols

## 1. Pré-requisitos
- Windows 10/11 (ou Linux/macOS para CI)
- **JDK 17 ou 21** (testado com Android Studio JBR `21.0.9`)
- **Android SDK** com `platforms;android-36` e `build-tools;36.1.0`
- **Gradle Wrapper** incluído no repositório (`gradlew.bat` / `gradlew`, Gradle `8.14.8`)

## 2. Comandos Principais (PowerShell)

Validar ambiente e configurar `local.properties`:
```powershell
.\scripts\Setup-BaiXols.ps1
```

Compilar APK Debug:
```powershell
.\scripts\Build-BaiXols.ps1 -Variant debug
```

Executar testes unitários e Android Lint:
```powershell
.\scripts\Test-BaiXols.ps1
```

Executar testes unitários, Lint e testes instrumentados (com dispositivo/emulador conectado via ADB):
```powershell
.\scripts\Test-BaiXols.ps1 -IncludeInstrumented
```

Instalar e abrir no dispositivo/emulador:
```powershell
.\scripts\Install-BaiXols.ps1
```

Gerar artefatos verificados em `dist/`:
```powershell
.\scripts\Release-BaiXols.ps1
```

## 3. Variantes com Split por ABI
Para gerar APKs separados por ABI (`arm64-v8a`, `armeabi-v7a`, `x86_64`) além do universal:
```powershell
.\gradlew.bat assembleRelease -Pbaixols.abiSplits=true --no-daemon
```
