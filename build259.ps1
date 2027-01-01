$ErrorActionPreference="Stop"
Set-Location $PSScriptRoot
$jdk="$env:JAVA_HOME/bin"
$w=$env:V200_TOOLS
$bt=$env:V200_BUILD_TOOLS
$android=$env:V200_ANDROID_JAR
foreach ($name in "JAVA_HOME","V200_TOOLS","V200_BUILD_TOOLS","V200_ANDROID_JAR","V200_KEYSTORE","V200_KEY_ALIAS") {
    if ([string]::IsNullOrWhiteSpace([Environment]::GetEnvironmentVariable($name))) {
        throw "Set $name before building. See README.md."
    }
}
$java="$jdk/java.exe"
function CheckBuild { if ($LASTEXITCODE) { throw "Build error $LASTEXITCODE" } }
New-Item -ItemType Directory -Force classes259,dex259,../outputs | Out-Null
& "$bt/aapt2.exe" compile --dir res -o res.zip
CheckBuild
& "$bt/aapt2.exe" link -A assets -I $android --manifest AndroidManifest.xml -o app.apk res.zip
CheckBuild
$files=Get-ChildItem *.java,link/*.java | ForEach-Object FullName
& "$jdk/javac.exe" --release 8 -encoding UTF-8 -Xlint:-options -cp $android -d classes259 $files
CheckBuild
& "$jdk/jar.exe" cf code.jar -C classes259 .
CheckBuild
& $java -cp "$w/r8.jar" com.android.tools.r8.D8 --min-api 27 --lib $android --output dex259 code.jar
CheckBuild
& "$jdk/jar.exe" uf app.apk -C dex259 classes.dex
CheckBuild
& "$bt/zipalign.exe" -f 4 app.apk align.apk
CheckBuild
& $java --enable-native-access=ALL-UNNAMED -jar "$bt/lib/apksigner.jar" sign --v4-signing-enabled false --ks "$env:V200_KEYSTORE" --ks-key-alias "$env:V200_KEY_ALIAS" --out ../outputs/V200-Dash-2.59.apk align.apk
CheckBuild
& $java --enable-native-access=ALL-UNNAMED -jar "$bt/lib/apksigner.jar" verify ../outputs/V200-Dash-2.59.apk
CheckBuild
























