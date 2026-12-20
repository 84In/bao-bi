$ErrorActionPreference = "Stop"

$projectRoot = Split-Path -Parent $MyInvocation.MyCommand.Path
Set-Location $projectRoot

$appVersion  = "1.0.2"
$upgradeUuid = "a3f1c8e2-7b4d-4c9a-9e12-5d8f0b3c6a11"

$targetDir   = Join-Path $projectRoot "target"
$workDir     = Join-Path $targetDir "installer-work"
$appImageDir = Join-Path $workDir "StapimexBaoBi"
$distDir     = Join-Path $targetDir "dist"
$inputDir    = Join-Path $targetDir "jpackage-input"

$jfxJmodsDir = $env:JFX_JMODS

# 1. Build JAR + copy dependency vào target\dependency
& mvn.cmd -DskipTests clean package dependency:copy-dependencies -DoutputDirectory=target\dependency
if ($LASTEXITCODE -ne 0) {
    throw "mvn package/copy-dependencies failed (exit code $LASTEXITCODE)."
}

# 2. Reset thư mục làm việc
foreach ($d in @($workDir, $distDir, $inputDir)) {
    if (Test-Path -LiteralPath $d) {
        Remove-Item -LiteralPath $d -Recurse -Force
    }
    New-Item -ItemType Directory -Path $d -Force | Out-Null
}

# 3. Copy JAR chính + các dependency JAR vào inputDir
$jarFile = Get-ChildItem -LiteralPath $targetDir -Filter "*.jar" |
    Where-Object { $_.Name -notmatch "^(original-|.*-sources\.jar$|.*-javadoc\.jar$)" } |
    Sort-Object Length -Descending |
    Select-Object -First 1

if (-not $jarFile) {
    throw "No JAR file found in $targetDir."
}
Copy-Item -LiteralPath $jarFile.FullName -Destination $inputDir -Force

$depDir = Join-Path $targetDir "dependency"
if (Test-Path -LiteralPath $depDir) {
    Get-ChildItem -LiteralPath $depDir -Filter "*.jar" | ForEach-Object {
        Copy-Item -LiteralPath $_.FullName -Destination $inputDir -Force
    }
}

# 4. Tạo app-image GUI (bỏ --win-console để không bật cửa sổ console)
$appImgArgs = @(
    "--type", "app-image",
    "--input", $inputDir,
    "--dest", $workDir,
    "--name", "StapimexBaoBi",
    "--main-jar", $jarFile.Name,
    "--main-class", "com.stapimex.baobi.Launcher",
    "--app-version", $appVersion,
    "--vendor", "STAPIMEX"
)

if ($jfxJmodsDir -and (Test-Path -LiteralPath $jfxJmodsDir)) {
    $appImgArgs += @("--module-path", $jfxJmodsDir, "--add-modules", "javafx.controls,javafx.fxml,javafx.graphics,javafx.base")
}

jpackage @appImgArgs
if ($LASTEXITCODE -ne 0) {
    throw "jpackage app-image failed (exit code $LASTEXITCODE)."
}

# 5. Đóng gói MSI nâng cấp giữ nguyên UpgradeCode
$msiArgs = @(
    "--type", "msi",
    "--app-image", $appImageDir,
    "--dest", $distDir,
    "--name", "StapimexBaoBi",
    "--app-version", $appVersion,
    "--vendor", "STAPIMEX",
    "--win-upgrade-uuid", $upgradeUuid,
    "--win-dir-chooser",
    "--win-menu",
    "--win-shortcut"
)
jpackage @msiArgs
if ($LASTEXITCODE -ne 0) {
    throw "jpackage msi failed (exit code $LASTEXITCODE)."
}

Write-Host "DONE: $distDir\StapimexBaoBi-$appVersion.msi"
