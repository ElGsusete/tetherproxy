# Compila dist/Puente.apk sin Gradle (aapt2 + javac + d8 + zipalign + apksigner).
# Requisitos:
#   JAVA_HOME          -> JDK 17 o superior
#   ANDROID_SDK_ROOT   -> SDK con platforms/android-35 y build-tools/35.0.0
# Opcionales:
#   PUENTE_KEYSTORE, PUENTE_KS_PASS, PUENTE_KEY_ALIAS  -> firma release propia
#   Si no se indica keystore, se crea/usa build-local/puente-release.jks (clave local de desarrollo).
param(
    [string]$SdkRoot = $env:ANDROID_SDK_ROOT,
    [string]$JdkHome = $env:JAVA_HOME,
    [string]$Keystore = $env:PUENTE_KEYSTORE,
    [string]$StorePass = $(if ($env:PUENTE_KS_PASS) { $env:PUENTE_KS_PASS } else { 'puente-local' }),
    [string]$KeyAlias = $(if ($env:PUENTE_KEY_ALIAS) { $env:PUENTE_KEY_ALIAS } else { 'puente' })
)

$ErrorActionPreference = 'Continue'
$androidDir = $PSScriptRoot
$repoRoot = Split-Path -Parent $androidDir

if (-not $JdkHome) { throw "Falta JAVA_HOME (JDK 17+)." }
if (-not $SdkRoot) { throw "Falta ANDROID_SDK_ROOT." }

$bt = Join-Path $SdkRoot 'build-tools\35.0.0'
$androidJar = Join-Path $SdkRoot 'platforms\android-35\android.jar'
foreach ($p in @((Join-Path $JdkHome 'bin\javac.exe'), (Join-Path $bt 'aapt2.exe'), (Join-Path $bt 'd8.bat'), (Join-Path $bt 'apksigner.bat'), (Join-Path $bt 'zipalign.exe'), $androidJar)) {
    if (-not (Test-Path $p)) { throw "No encontrado: $p" }
}

if (-not $Keystore) { $Keystore = Join-Path $repoRoot 'build-local\puente-release.jks' }
$ksDir = Split-Path -Parent $Keystore
if (-not (Test-Path $ksDir)) { New-Item -ItemType Directory -Force -Path $ksDir | Out-Null }

$out = Join-Path $env:TEMP 'puente-build'
if (Test-Path $out) { Remove-Item $out -Recurse -Force }
New-Item -ItemType Directory -Force -Path $out, "$out\gen", "$out\classes", "$out\dex" | Out-Null

& (Join-Path $bt 'aapt2.exe') compile --dir (Join-Path $androidDir 'res') -o "$out\res.zip" | Out-Null
if ($LASTEXITCODE -ne 0) { throw "aapt2 compile ha fallado" }

& (Join-Path $bt 'aapt2.exe') link -o "$out\base.apk" -I $androidJar --manifest (Join-Path $androidDir 'AndroidManifest.xml') --java "$out\gen" --min-sdk-version 26 --target-sdk-version 34 --version-code 1 --version-name 1.0 "$out\res.zip" | Out-Null
if ($LASTEXITCODE -ne 0) { throw "aapt2 link ha fallado" }

$sources = @("$out\gen\com\gsuse\puente\R.java") + (Get-ChildItem (Join-Path $androidDir 'src') -Recurse -Filter *.java | ForEach-Object FullName)
$javac = & (Join-Path $JdkHome 'bin\javac.exe') -encoding UTF-8 --release 8 -classpath $androidJar -d "$out\classes" @sources 2>&1
if ($LASTEXITCODE -ne 0) { $javac | Out-String | Write-Output; throw "javac ha fallado" }

$env:JAVA_HOME = $JdkHome
$env:Path = (Join-Path $JdkHome 'bin') + ';' + $env:Path
$classes = Get-ChildItem "$out\classes" -Recurse -Filter *.class | ForEach-Object FullName
& (Join-Path $bt 'd8.bat') --lib $androidJar --min-api 26 --output "$out\dex" @classes | Out-Null
if ($LASTEXITCODE -ne 0) { throw "d8 ha fallado" }

$zipPy = Join-Path $out 'add_dex.py'
Set-Content -Path $zipPy -Encoding ASCII -Value @'
import sys, zipfile
out = sys.argv[1]
with zipfile.ZipFile(out + "/base.apk", "a", zipfile.ZIP_DEFLATED) as z:
    z.write(out + "/dex/classes.dex", "classes.dex")
'@
& python $zipPy $out
if ($LASTEXITCODE -ne 0) { throw "No se pudo añadir classes.dex" }

& (Join-Path $bt 'zipalign.exe') -f -p 4 "$out\base.apk" "$out\aligned.apk" | Out-Null
if ($LASTEXITCODE -ne 0) { throw "zipalign ha fallado" }

if (-not (Test-Path $Keystore)) {
    & (Join-Path $JdkHome 'bin\keytool.exe') -genkeypair -keystore $Keystore -storetype PKCS12 -storepass $StorePass -keypass $StorePass -alias $KeyAlias -keyalg RSA -keysize 2048 -validity 10000 -dname "CN=Puente, OU=Local, O=Local, L=Local, ST=Local, C=ES" 2>$null | Out-Null
    if ($LASTEXITCODE -ne 0) { throw "keytool ha fallado" }
}

$dist = Join-Path $repoRoot 'dist'
if (-not (Test-Path $dist)) { New-Item -ItemType Directory -Force -Path $dist | Out-Null }
$final = Join-Path $dist 'Puente.apk'
Remove-Item $final -ErrorAction SilentlyContinue
& (Join-Path $bt 'apksigner.bat') sign --ks $Keystore --ks-key-alias $KeyAlias --ks-pass "pass:$StorePass" --key-pass "pass:$StorePass" --out $final "$out\aligned.apk" | Out-Null
if ($LASTEXITCODE -ne 0) { throw "apksigner sign ha fallado" }

& (Join-Path $bt 'apksigner.bat') verify $final | Out-Null
if ($LASTEXITCODE -ne 0) { throw "La firma de la APK no es válida" }

$hash = (Get-FileHash $final -Algorithm SHA256).Hash
Write-Output "OK -> $final  ($((Get-Item $final).Length) bytes)  SHA256=$hash"
