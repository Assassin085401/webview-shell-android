# 构建 WebView Shell Android APK（不依赖 Android Studio / Gradle）
#
# 用法：在本机装好 JDK 与 Android SDK build-tools（aapt2 / d8 / zipalign / apksigner）后，
#       按下面「本机环境变量」把路径改成你自己机器上的位置，再执行：
#         powershell -ExecutionPolicy Bypass -File .\build.ps1
#
# 注意：本脚本不内置任何签名口令；正式发布请使用你自己的 keystore 与口令，
#       口令不要提交进仓库（可通过环境变量 KEYSTORE_PASS 传入）。

$ErrorActionPreference = 'Stop'

# ---------- 本机环境变量（按需修改） ----------
$proj   = $PSScriptRoot
# Android SDK / build-tools 所在目录，按本机实际位置填写
$sdk    = "C:\Android\Sdk"
$bt     = "$sdk\build-tools\34.0.0"
$aj     = "$sdk\platforms\android-34\android.jar"
$java   = "java"
$javac  = "javac"
$keytool= "keytool"
$aapt2  = "$bt\aapt2.exe"
$zipalign = "$bt\zipalign.exe"
$apksignerJar = "$bt\lib\apksigner.jar"

# 版本信息（与 AndroidManifest.xml、MainActivity.VERSION_CODE 保持一致）
$versionCode = 1
$versionName = "1.0"

# 签名 keystore：不存在则自动生成一个本地调试用 keystore；
# 正式发布请替换为你自己的密钥库，口令从环境变量读取，不写死在脚本里。
$ks = "$proj\debug.keystore"
$ksPass = if ($env:KEYSTORE_PASS) { $env:KEYSTORE_PASS } else { "changeit" }

$build  = "$proj\build"
Remove-Item $build -Recurse -Force -ErrorAction SilentlyContinue
New-Item -ItemType Directory -Force -Path $build, "$build\gen", "$build\classes", "$build\dex" | Out-Null

Write-Host "[1/6] aapt2 compile 资源"
& $aapt2 compile --dir "$proj\res" -o "$build\res.zip"
if ($LASTEXITCODE -ne 0) { throw "aapt2 compile 失败" }

Write-Host "[2/6] aapt2 link"
& $aapt2 link -o "$build\app.unsigned.apk" -I $aj --manifest "$proj\AndroidManifest.xml" `
    -R "$build\res.zip" --java "$build\gen" `
    --min-sdk-version 21 --target-sdk-version 34 --version-code $versionCode --version-name $versionName --auto-add-overlay
if ($LASTEXITCODE -ne 0) { throw "aapt2 link 失败" }

Write-Host "[3/6] javac 编译 Java"
$srcs = @(Get-ChildItem "$build\gen" -Recurse -Filter *.java | ForEach-Object { $_.FullName }) + @(Get-ChildItem "$proj\src" -Recurse -Filter *.java | ForEach-Object { $_.FullName })
& $javac -encoding UTF-8 -source 8 -target 8 -nowarn -classpath $aj -d "$build\classes" @srcs 2>&1 | Where-Object { $_ -notmatch 'bootstrap class path|source value 8|target value 8|deprecat' }
if ($LASTEXITCODE -ne 0) { throw "javac 失败" }

Write-Host "[4/6] d8 生成 classes.dex"
$classes = @(Get-ChildItem "$build\classes" -Recurse -Filter *.class | ForEach-Object { $_.FullName })
& $java -cp "$bt\lib\d8.jar" com.android.tools.r8.D8 --lib $aj --min-api 21 --output "$build\dex" @classes
if ($LASTEXITCODE -ne 0) { throw "d8 失败" }

Write-Host "[5/6] 打包 dex 并 zipalign"
& jar uf "$build\app.unsigned.apk" -C "$build\dex" classes.dex
if ($LASTEXITCODE -ne 0) { throw "jar 打包失败" }
& $zipalign -f -p 4 "$build\app.unsigned.apk" "$build\app.aligned.apk"
if ($LASTEXITCODE -ne 0) { throw "zipalign 失败" }

Write-Host "[6/6] 签名"
if (-not (Test-Path $ks)) {
    & $keytool -genkeypair -v -keystore $ks -alias shell -keyalg RSA -keysize 2048 -validity 10000 `
        -storepass $ksPass -keypass $ksPass -dname "CN=WebView Shell, OU=Dev, O=Personal, C=CN" 2>&1 | Out-Null
}
& $java -jar $apksignerJar sign --ks $ks --ks-pass "pass:$ksPass" --key-pass "pass:$ksPass" `
    --out "$build\app-release.apk" "$build\app.aligned.apk"
if ($LASTEXITCODE -ne 0) { throw "apksigner 失败" }

Write-Host ""
Write-Host "构建完成: $build\app-release.apk" -ForegroundColor Green
& $java -jar $apksignerJar verify --print-certs "$build\app-release.apk" 2>&1 | Select-Object -First 4
