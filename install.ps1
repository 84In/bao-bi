param(
    [string]$UpdateSource = "\\10.1.0.77\Share\baobi-update",
    [string]$PublishDir = "",
    [string]$ReleaseNotes = "",
    [switch]$Mandatory,
    [switch]$PerMachine
)

$ErrorActionPreference = "Stop"

$projectRoot = Split-Path -Parent $MyInvocation.MyCommand.Path
Set-Location $projectRoot

# Tự động đọc version từ pom.xml để đồng bộ giữa app và MSI
[xml]$pomXml = Get-Content -LiteralPath (Join-Path $projectRoot "pom.xml") -Encoding UTF8
$appVersion = $pomXml.project.version.Trim()
if (-not $appVersion) {
    throw "Không đọc được <version> từ pom.xml."
}

$upgradeUuid = "a3f1c8e2-7b4d-4c9a-9e12-5d8f0b3c6a11"

$targetDir   = Join-Path $projectRoot "target"
$workDir     = Join-Path $targetDir "installer-work"
$appImageDir = Join-Path $workDir "StapimexBaoBi"
$distDir     = Join-Path $targetDir "dist"
$inputDir    = Join-Path $targetDir "jpackage-input"

$jfxJmodsDir = $env:JFX_JMODS

Write-Host "=== Đóng gói StapimexBaoBi phiên bản $appVersion ==="
Write-Host "Nguồn cập nhật mặc định (SMB/URL): $UpdateSource"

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

# Ghi file update-defaults.properties vào gói cài đặt để máy trạm tự nhận đường dẫn SMB ngay từ lần cài đầu tiên
$escapedSource = $UpdateSource.Replace('\', '\\')
$defaultsContent = "update.source=$escapedSource`r`nupdate.autoCheck=true`r`n"
[System.IO.File]::WriteAllText(
    (Join-Path $inputDir "update-defaults.properties"),
    $defaultsContent,
    [System.Text.UTF8Encoding]::new($false)
)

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
# Mặc định cài theo user (--win-per-user-install) để tự cập nhật không bị hỏi mật khẩu Admin (UAC)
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
if (-not $PerMachine) {
    $msiArgs += "--win-per-user-install"
}

jpackage @msiArgs
if ($LASTEXITCODE -ne 0) {
    throw "jpackage msi failed (exit code $LASTEXITCODE)."
}

$msiName = "StapimexBaoBi-$appVersion.msi"
$msiPath = Join-Path $distDir $msiName
if (-not (Test-Path -LiteralPath $msiPath)) {
    throw "Không tìm thấy file MSI sau khi đóng gói: $msiPath"
}

# 6. Tính SHA-256 và xuất file update.json đi kèm trong target\dist
$sha256 = (Get-FileHash -LiteralPath $msiPath -Algorithm SHA256).Hash.ToLowerInvariant()
$releasedAt = Get-Date -Format "yyyy-MM-dd HH:mm:ss"

$manifestObj = [ordered]@{
    version      = $appVersion
    file         = $msiName
    sha256       = $sha256
    mandatory    = [bool]$Mandatory
    releaseNotes = $ReleaseNotes
    releasedAt   = $releasedAt
}
$manifestJson = $manifestObj | ConvertTo-Json -Depth 3
$manifestPath = Join-Path $distDir "update.json"
[System.IO.File]::WriteAllText($manifestPath, $manifestJson, [System.Text.UTF8Encoding]::new($false))

Write-Host "DONE MSI     : $msiPath"
Write-Host "DONE MANIFEST: $manifestPath"
Write-Host "SHA-256      : $sha256"

# 7. (Tùy chọn) Tự động phát hành thẳng lên thư mục chia sẻ SMB nội bộ
if ($PublishDir -and $PublishDir.Trim() -ne "") {
    if (-not (Test-Path -LiteralPath $PublishDir)) {
        New-Item -ItemType Directory -Path $PublishDir -Force | Out-Null
    }
    Write-Host "Đang phát hành lên thư mục chia sẻ: $PublishDir ..."
    # Copy MSI trước, ghi đè update.json sau cùng để máy trạm không đọc nhầm manifest khi MSI chưa copy xong
    Copy-Item -LiteralPath $msiPath -Destination (Join-Path $PublishDir $msiName) -Force
    Copy-Item -LiteralPath $manifestPath -Destination (Join-Path $PublishDir "update.json") -Force
    Write-Host "PUBLISHED    : $PublishDir"
}
