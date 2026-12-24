package com.stapimex.baobi.update;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.time.Duration;
import java.util.HexFormat;
import java.util.Locale;
import java.util.Optional;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.function.BooleanSupplier;

public final class UpdateService {

    public enum CheckStatus {
        UPDATE_AVAILABLE,
        UP_TO_DATE,
        NOT_CONFIGURED,
        OFFLINE_OR_ERROR
    }

    public record CheckResult(
            CheckStatus status,
            String currentVersion,
            UpdateManifest manifest,
            String message
    ) {
        public boolean hasUpdate() {
            return status == CheckStatus.UPDATE_AVAILABLE && manifest != null;
        }
    }

    @FunctionalInterface
    public interface ProgressListener {
        void onProgress(long bytesCopied, long totalBytes, String stageText);
    }

    private static final String DEFAULT_MANIFEST_NAME = "update.json";
    private static final int COPY_BUFFER_SIZE = 64 * 1024;

    private UpdateService() {
    }

    public static CheckResult checkForUpdate(String sourceOverride, int timeoutSeconds) {
        String currentVersion = AppVersion.getCurrentVersion();
        String rawSource = (sourceOverride != null && !sourceOverride.isBlank())
                ? sourceOverride.trim()
                : UpdateConfigStore.getUpdateSource();

        if (rawSource == null || rawSource.isBlank()) {
            return new CheckResult(CheckStatus.NOT_CONFIGURED, currentVersion, null,
                    "Chưa cấu hình đường dẫn nguồn cập nhật.");
        }

        try {
            UpdateManifest manifest = runWithTimeout(() -> readManifest(rawSource), timeoutSeconds);
            if (AppVersion.isNewer(manifest.version(), currentVersion)) {
                return new CheckResult(
                        CheckStatus.UPDATE_AVAILABLE,
                        currentVersion,
                        manifest,
                        "Đã có phiên bản mới " + manifest.version() + " (hiện tại: " + currentVersion + ")."
                );
            }
            return new CheckResult(
                    CheckStatus.UP_TO_DATE,
                    currentVersion,
                    manifest,
                    "Bạn đang sử dụng phiên bản mới nhất (" + currentVersion + ")."
            );
        } catch (TimeoutException te) {
            return new CheckResult(
                    CheckStatus.OFFLINE_OR_ERROR,
                    currentVersion,
                    null,
                    "Hết thời gian kết nối tới nguồn cập nhật (" + rawSource + ")."
            );
        } catch (Exception ex) {
            Throwable cause = ex.getCause() != null ? ex.getCause() : ex;
            String msg = cause.getMessage() != null ? cause.getMessage() : cause.getClass().getSimpleName();
            return new CheckResult(
                    CheckStatus.OFFLINE_OR_ERROR,
                    currentVersion,
                    null,
                    "Không thể kiểm tra cập nhật từ " + rawSource + ":\n" + msg
            );
        }
    }

    public static Path downloadInstaller(
            UpdateManifest manifest,
            ProgressListener listener,
            BooleanSupplier cancelled
    ) throws Exception {
        if (manifest == null || manifest.resolvedInstallerSource() == null || manifest.resolvedInstallerSource().isBlank()) {
            throw new IllegalArgumentException("Không xác định được đường dẫn file cài đặt bản mới.");
        }

        Path updatesDir = getUpdatesDirectory();
        Files.createDirectories(updatesDir);

        String fileName = extractSafeFileName(manifest.file(), manifest.version());
        Path partFile = updatesDir.resolve(fileName + ".part");
        Path finalFile = updatesDir.resolve(fileName);

        String source = manifest.resolvedInstallerSource().trim();
        if (isHttpUrl(source)) {
            downloadFromHttp(source, partFile, listener, cancelled);
        } else {
            copyFromFileSystem(Paths.get(source), partFile, listener, cancelled);
        }

        if (cancelled != null && cancelled.getAsBoolean()) {
            Files.deleteIfExists(partFile);
            throw new IOException("Người dùng đã hủy tải bản cập nhật.");
        }

        if (manifest.sha256() != null && !manifest.sha256().isBlank()) {
            long finalSize = Files.size(partFile);
            if (listener != null) {
                listener.onProgress(finalSize, finalSize, "Đang kiểm tra mã toàn vẹn SHA-256...");
            }
            String actualSha = computeSha256(partFile);
            if (!actualSha.equalsIgnoreCase(manifest.sha256().trim())) {
                Files.deleteIfExists(partFile);
                throw new IOException("File cài đặt bị lỗi hoặc không khớp SHA-256!\n"
                        + "Mong đợi: " + manifest.sha256() + "\nThực tế: " + actualSha);
            }
        }

        Files.move(partFile, finalFile, StandardCopyOption.REPLACE_EXISTING);
        return finalFile;
    }

    /**
     * Khởi chạy tiến trình PowerShell nền có giao diện thanh tiến trình cài đặt:
     * đợi app hiện tại thoát, cài đè file .msi/.exe và tự mở lại app.
     */
    public static void launchInstallerAndRestart(Path installerPath) throws IOException {
        launchInstallerAndRestart(installerPath, "");
    }

    public static void launchInstallerAndRestart(Path installerPath, String targetVersion) throws IOException {
        if (installerPath == null || !Files.exists(installerPath)) {
            throw new IOException("Không tìm thấy file cài đặt đã tải: " + installerPath);
        }

        Path updatesDir = getUpdatesDirectory();
        Files.createDirectories(updatesDir);
        Path scriptPath = updatesDir.resolve("apply-update.ps1");
        Path logPath = updatesDir.resolve("update.log");

        long currentPid = ProcessHandle.current().pid();
        String currentExe = detectPackagedExecutable().orElse("");

        String psScript = buildApplyUpdateScript(
                currentPid,
                installerPath.toAbsolutePath().toString(),
                currentExe,
                logPath.toAbsolutePath().toString(),
                targetVersion == null ? "" : targetVersion.trim()
        );

        // Ghi UTF-8 with BOM để Windows PowerShell 5.1 đọc đúng tiếng Việt & đường dẫn có dấu
        byte[] bom = new byte[]{(byte) 0xEF, (byte) 0xBB, (byte) 0xBF};
        byte[] content = psScript.getBytes(StandardCharsets.UTF_8);
        byte[] all = new byte[bom.length + content.length];
        System.arraycopy(bom, 0, all, 0, bom.length);
        System.arraycopy(content, 0, all, bom.length, content.length);
        Files.write(scriptPath, all);

        new ProcessBuilder(
                "powershell.exe",
                "-NoProfile",
                "-ExecutionPolicy", "Bypass",
                "-STA",
                "-WindowStyle", "Hidden",
                "-File", scriptPath.toAbsolutePath().toString()
        )
                .directory(updatesDir.toFile())
                .start();
    }

    public static Path getUpdatesDirectory() {
        // PHẢI nằm ngoài %LOCALAPPDATA%\StapimexBaoBi (thư mục cài đặt mặc định của jpackage --win-per-user-install).
        // Nếu đặt bên trong thư mục cài đặt, quá trình gỡ bản cũ khi nâng cấp MSI sẽ xóa luôn chính file .msi đang chạy
        // gây lỗi 1603 (Error 1316) ở lần 1 và 1619 (không tìm thấy gói MSI) ở lần 2.
        String userHome = System.getProperty("user.home");
        if (userHome != null && !userHome.isBlank()) {
            return Paths.get(userHome, ".stapimex-baobi", "updates");
        }
        String localAppData = System.getenv("LOCALAPPDATA");
        if (localAppData != null && !localAppData.isBlank()) {
            return Paths.get(localAppData, "StapimexBaoBi-Updater", "updates");
        }
        return Paths.get(System.getProperty("java.io.tmpdir"), "StapimexBaoBi-updates");
    }

    public static Optional<String> detectPackagedExecutable() {
        try {
            Optional<String> cmd = ProcessHandle.current().info().command();
            if (cmd.isPresent()) {
                String path = cmd.get();
                String lower = path.toLowerCase(Locale.ROOT);
                if (lower.endsWith("stapimexbaobi.exe") && Files.exists(Paths.get(path))) {
                    return Optional.of(path);
                }
            }
        } catch (Exception ignored) {
        }
        return Optional.empty();
    }

    // ==================== INTERNAL HELPERS ====================

    private static UpdateManifest readManifest(String rawSource) throws Exception {
        if (isHttpUrl(rawSource)) {
            String manifestUrl = rawSource.toLowerCase(Locale.ROOT).endsWith(".json")
                    ? rawSource
                    : (rawSource.endsWith("/") ? rawSource + DEFAULT_MANIFEST_NAME : rawSource + "/" + DEFAULT_MANIFEST_NAME);

            HttpClient client = HttpClient.newBuilder()
                    .connectTimeout(Duration.ofSeconds(8))
                    .followRedirects(HttpClient.Redirect.NORMAL)
                    .build();
            HttpRequest req = HttpRequest.newBuilder(URI.create(manifestUrl))
                    .timeout(Duration.ofSeconds(10))
                    .GET()
                    .build();
            HttpResponse<String> resp = client.send(req, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            if (resp.statusCode() < 200 || resp.statusCode() >= 300) {
                throw new IOException("HTTP " + resp.statusCode() + " khi đọc " + manifestUrl);
            }
            UpdateManifest parsed = UpdateManifest.parse(resp.body(), "");
            String resolved = resolveInstallerAgainstHttp(manifestUrl, parsed.file());
            return parsed.withResolvedInstallerSource(resolved);
        }

        // SMB / UNC hoặc thư mục cục bộ
        Path sourcePath = Paths.get(rawSource);
        Path manifestPath = rawSource.toLowerCase(Locale.ROOT).endsWith(".json")
                ? sourcePath
                : sourcePath.resolve(DEFAULT_MANIFEST_NAME);

        if (!Files.exists(manifestPath) || !Files.isRegularFile(manifestPath)) {
            throw new IOException("Không tìm thấy file " + manifestPath
                    + " (kiểm tra kết nối mạng LAN hoặc quyền truy cập thư mục chia sẻ).");
        }

        String json = Files.readString(manifestPath, StandardCharsets.UTF_8);
        // Loại bỏ BOM UTF-8 nếu có
        if (!json.isEmpty() && json.charAt(0) == '\uFEFF') {
            json = json.substring(1);
        }
        UpdateManifest parsed = UpdateManifest.parse(json, "");
        String resolved = resolveInstallerAgainstPath(manifestPath.getParent(), parsed.file());
        return parsed.withResolvedInstallerSource(resolved);
    }

    private static String resolveInstallerAgainstHttp(String manifestUrl, String fileField) {
        if (isHttpUrl(fileField) || fileField.startsWith("\\\\") || isWindowsAbsolutePath(fileField)) {
            return fileField;
        }
        URI base = URI.create(manifestUrl);
        return base.resolve(fileField).toString();
    }

    private static String resolveInstallerAgainstPath(Path manifestDir, String fileField) {
        if (isHttpUrl(fileField) || fileField.startsWith("\\\\") || isWindowsAbsolutePath(fileField)) {
            return fileField;
        }
        return manifestDir != null ? manifestDir.resolve(fileField).toString() : fileField;
    }

    private static void copyFromFileSystem(
            Path sourceFile,
            Path targetPartFile,
            ProgressListener listener,
            BooleanSupplier cancelled
    ) throws IOException {
        if (!Files.exists(sourceFile) || !Files.isRegularFile(sourceFile)) {
            throw new IOException("Không tìm thấy file cài đặt trên thư mục chia sẻ:\n" + sourceFile);
        }
        long totalBytes = Files.size(sourceFile);
        try (InputStream in = Files.newInputStream(sourceFile);
             OutputStream out = Files.newOutputStream(targetPartFile)) {
            streamCopy(in, out, totalBytes, listener, cancelled);
        }
    }

    private static void downloadFromHttp(
            String url,
            Path targetPartFile,
            ProgressListener listener,
            BooleanSupplier cancelled
    ) throws Exception {
        HttpClient client = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(10))
                .followRedirects(HttpClient.Redirect.NORMAL)
                .build();
        HttpRequest req = HttpRequest.newBuilder(URI.create(url))
                .timeout(Duration.ofMinutes(10))
                .GET()
                .build();
        HttpResponse<InputStream> resp = client.send(req, HttpResponse.BodyHandlers.ofInputStream());
        if (resp.statusCode() < 200 || resp.statusCode() >= 300) {
            throw new IOException("HTTP " + resp.statusCode() + " khi tải " + url);
        }
        long totalBytes = resp.headers().firstValueAsLong("Content-Length").orElse(-1L);
        try (InputStream in = resp.body();
             OutputStream out = Files.newOutputStream(targetPartFile)) {
            streamCopy(in, out, totalBytes, listener, cancelled);
        }
    }

    private static void streamCopy(
            InputStream in,
            OutputStream out,
            long totalBytes,
            ProgressListener listener,
            BooleanSupplier cancelled
    ) throws IOException {
        byte[] buffer = new byte[COPY_BUFFER_SIZE];
        long copied = 0;
        long lastNotify = 0;
        int read;
        while ((read = in.read(buffer)) != -1) {
            if (cancelled != null && cancelled.getAsBoolean()) {
                return;
            }
            out.write(buffer, 0, read);
            copied += read;
            long now = System.currentTimeMillis();
            if (listener != null && (now - lastNotify >= 100 || copied == totalBytes)) {
                lastNotify = now;
                listener.onProgress(copied, totalBytes, formatDownloadStage(copied, totalBytes));
            }
        }
        if (listener != null) {
            listener.onProgress(copied, totalBytes, formatDownloadStage(copied, totalBytes));
        }
    }

    private static String formatDownloadStage(long copied, long total) {
        if (total > 0) {
            int pct = (int) Math.min(100, (copied * 100L) / total);
            return String.format("Đang tải bản cập nhật: %.1f MB / %.1f MB (%d%%)",
                    copied / (1024.0 * 1024.0), total / (1024.0 * 1024.0), pct);
        }
        return String.format("Đang tải bản cập nhật: %.1f MB...", copied / (1024.0 * 1024.0));
    }

    public static String computeSha256(Path file) throws Exception {
        MessageDigest md = MessageDigest.getInstance("SHA-256");
        byte[] buf = new byte[COPY_BUFFER_SIZE];
        try (InputStream in = Files.newInputStream(file)) {
            int r;
            while ((r = in.read(buf)) != -1) {
                md.update(buf, 0, r);
            }
        }
        return HexFormat.of().formatHex(md.digest());
    }

    static String buildApplyUpdateScript(
            long appPid,
            String installerPath,
            String currentExe,
            String logPath,
            String targetVersion
    ) {
        String safeInstaller = escapePs(installerPath);
        String safeExe = escapePs(currentExe);
        String safeLog = escapePs(logPath);
        String safeVer = escapePs(targetVersion);

        return """
                $ErrorActionPreference = 'Continue'
                $logFile = '%s'
                $targetVer = '%s'
                function Write-Log($msg) {
                    $ts = Get-Date -Format 'yyyy-MM-dd HH:mm:ss'
                    Add-Content -Path $logFile -Value "[$ts] $msg" -Encoding UTF8
                }

                Write-Log '=== Bat dau qua trinh cap nhat StapimexBaoBi ==='

                # Tạo cửa sổ tiến trình gọn đẹp (WinForms có sẵn trên Windows) để người dùng theo dõi đỡ chờ
                $uiReady = $false
                try {
                    Add-Type -AssemblyName System.Windows.Forms
                    Add-Type -AssemblyName System.Drawing
                    [System.Windows.Forms.Application]::EnableVisualStyles()

                    $form = New-Object System.Windows.Forms.Form
                    $form.Text = 'Cập nhật Stapimex Bao Bì'
                    $form.Size = New-Object System.Drawing.Size(460, 195)
                    $form.StartPosition = 'CenterScreen'
                    $form.FormBorderStyle = 'FixedDialog'
                    $form.MaximizeBox = $false
                    $form.MinimizeBox = $false
                    $form.ControlBox = $false
                    $form.TopMost = $true
                    $form.BackColor = [System.Drawing.Color]::White

                    $topAccent = New-Object System.Windows.Forms.Panel
                    $topAccent.Dock = 'Top'
                    $topAccent.Height = 5
                    $topAccent.BackColor = [System.Drawing.Color]::FromArgb(2, 132, 199)
                    $form.Controls.Add($topAccent)

                    $lblTitle = New-Object System.Windows.Forms.Label
                    $lblTitle.Text = if ($targetVer) { "Đang cập nhật Stapimex Bao Bì v$targetVer" } else { 'Đang cập nhật Stapimex Bao Bì' }
                    $lblTitle.Font = New-Object System.Drawing.Font('Segoe UI', 12, [System.Drawing.FontStyle]::Bold)
                    $lblTitle.ForeColor = [System.Drawing.Color]::FromArgb(15, 23, 42)
                    $lblTitle.Location = New-Object System.Drawing.Point(22, 22)
                    $lblTitle.Size = New-Object System.Drawing.Size(410, 26)
                    $form.Controls.Add($lblTitle)

                    $lblStatus = New-Object System.Windows.Forms.Label
                    $lblStatus.Text = 'Bước 1/3: Đang đóng phiên bản cũ...'
                    $lblStatus.Font = New-Object System.Drawing.Font('Segoe UI', 9.5)
                    $lblStatus.ForeColor = [System.Drawing.Color]::FromArgb(71, 85, 105)
                    $lblStatus.Location = New-Object System.Drawing.Point(22, 54)
                    $lblStatus.Size = New-Object System.Drawing.Size(340, 22)
                    $form.Controls.Add($lblStatus)

                    $lblPct = New-Object System.Windows.Forms.Label
                    $lblPct.Text = '15%%'
                    $lblPct.TextAlign = 'MiddleRight'
                    $lblPct.Font = New-Object System.Drawing.Font('Segoe UI', 9.5, [System.Drawing.FontStyle]::Bold)
                    $lblPct.ForeColor = [System.Drawing.Color]::FromArgb(2, 132, 199)
                    $lblPct.Location = New-Object System.Drawing.Point(365, 54)
                    $lblPct.Size = New-Object System.Drawing.Size(65, 22)
                    $form.Controls.Add($lblPct)

                    $bar = New-Object System.Windows.Forms.ProgressBar
                    $bar.Location = New-Object System.Drawing.Point(22, 84)
                    $bar.Size = New-Object System.Drawing.Size(408, 22)
                    $bar.Minimum = 0
                    $bar.Maximum = 100
                    $bar.Value = 15
                    $form.Controls.Add($bar)

                    $lblHint = New-Object System.Windows.Forms.Label
                    $lblHint.Text = 'Vui lòng chờ trong giây lát, ứng dụng sẽ tự mở lại sau khi cài xong...'
                    $lblHint.Font = New-Object System.Drawing.Font('Segoe UI', 8.5)
                    $lblHint.ForeColor = [System.Drawing.Color]::FromArgb(100, 116, 139)
                    $lblHint.Location = New-Object System.Drawing.Point(22, 118)
                    $lblHint.Size = New-Object System.Drawing.Size(408, 22)
                    $form.Controls.Add($lblHint)

                    $form.Show()
                    [System.Windows.Forms.Application]::DoEvents()
                    $uiReady = $true
                } catch {
                    Write-Log "Khong tao duoc UI tien trinh: $_"
                }

                function Update-Ui([string]$text, [int]$pct) {
                    if ($uiReady) {
                        $clamped = [Math]::Max(0, [Math]::Min(100, $pct))
                        $lblStatus.Text = $text
                        $lblPct.Text = "$clamped%%"
                        $bar.Value = $clamped
                        [System.Windows.Forms.Application]::DoEvents()
                    }
                }

                $oldPid = %d
                for ($i = 0; $i -lt 40; $i++) {
                    if (-not (Get-Process -Id $oldPid -ErrorAction SilentlyContinue)) { break }
                    Update-Ui 'Bước 1/3: Đang đóng phiên bản cũ...' (15 + [Math]::Min(15, $i))
                    Start-Sleep -Milliseconds 300
                }
                Start-Sleep -Milliseconds 800

                $installer = '%s'
                $ext = [System.IO.Path]::GetExtension($installer).ToLowerInvariant()
                $msiLog = Join-Path (Split-Path -Parent $logFile) 'msi-install.log'
                Write-Log "Chay trinh cai dat: $installer"
                Update-Ui 'Bước 2/3: Đang cài đặt phiên bản mới...' 35

                if (-not (Test-Path -LiteralPath $installer)) {
                    Write-Log "Khong tim thay file cai dat truoc khi chay: $installer"
                    $exitCode = 1619
                } else {
                    if ($ext -eq '.msi') {
                        Write-Log "MSI log chi tiet: $msiLog"
                        $msiArgs1 = "/i `"$installer`" /qn /norestart /L*v `"$msiLog`""
                        $proc = Start-Process -FilePath 'msiexec.exe' -ArgumentList $msiArgs1 -PassThru
                    } else {
                        $proc = Start-Process -FilePath $installer -PassThru
                    }

                    $sw = [System.Diagnostics.Stopwatch]::StartNew()
                    while ($proc -and -not $proc.HasExited) {
                        $sec = [int]$sw.Elapsed.TotalSeconds
                        $estPct = 35 + [Math]::Min(53, [int]($sec * 3))
                        Update-Ui "Bước 2/3: Đang cài đặt phiên bản mới... (${sec}s)" $estPct
                        Start-Sleep -Milliseconds 250
                    }

                    $exitCode = if ($proc) { $proc.ExitCode } else { -1 }
                    Write-Log "Ma thoat trinh cai dat (lan 1): $exitCode"

                    # Nếu cài đặt per-machine yêu cầu quyền Admin (UAC) thì chạy lại chế độ /passive để Windows hiện UAC
                    if ($ext -eq '.msi' -and $exitCode -ne 0 -and $exitCode -ne 3010) {
                        if (-not (Test-Path -LiteralPath $installer)) {
                            Write-Log "File MSI da bi xoa trong lan cai 1, khong the thu lai: $installer"
                            $exitCode = 1619
                        } else {
                            Start-Sleep -Milliseconds 1000
                            Write-Log 'Thu lai voi che do /passive de ho tro nang quyen UAC...'
                            Update-Ui 'Bước 2/3: Đang cài đặt (xác nhận quyền Windows nếu có)...' 50
                            $msiArgs2 = "/i `"$installer`" /passive /norestart /L*v `"$msiLog`""
                            $proc2 = Start-Process -FilePath 'msiexec.exe' -ArgumentList $msiArgs2 -PassThru
                            while ($proc2 -and -not $proc2.HasExited) {
                                $sec2 = [int]$sw.Elapsed.TotalSeconds
                                Update-Ui "Bước 2/3: Đang cài đặt phiên bản mới... (${sec2}s)" (55 + [Math]::Min(33, $sec2))
                                Start-Sleep -Milliseconds 250
                            }
                            $exitCode = if ($proc2) { $proc2.ExitCode } else { -1 }
                            Write-Log "Ma thoat trinh cai dat (lan 2): $exitCode"
                        }
                    }
                }

                if ($exitCode -eq 0 -or $exitCode -eq 3010) {
                    Update-Ui 'Bước 3/3: Cài đặt hoàn tất! Đang khởi động lại ứng dụng...' 95
                    Start-Sleep -Milliseconds 700
                    $candidates = @(
                        '%s',
                        (Join-Path $env:LOCALAPPDATA 'StapimexBaoBi\\StapimexBaoBi.exe'),
                        (Join-Path $env:ProgramFiles 'StapimexBaoBi\\StapimexBaoBi.exe'),
                        (Join-Path ${env:ProgramFiles(x86)} 'StapimexBaoBi\\StapimexBaoBi.exe')
                    ) | Where-Object { $_ -and (Test-Path -LiteralPath $_) }

                    $exeToLaunch = $candidates | Select-Object -First 1
                    if ($exeToLaunch) {
                        Write-Log "Khoi dong lai ung dung: $exeToLaunch"
                        Update-Ui 'Hoàn tất! Đang mở Stapimex Bao Bì...' 100
                        Start-Process -FilePath $exeToLaunch
                        Start-Sleep -Milliseconds 1200
                    } else {
                        Write-Log 'Khong tim thay StapimexBaoBi.exe sau khi cai dat.'
                    }
                    try { Remove-Item -LiteralPath $installer -Force -ErrorAction SilentlyContinue } catch {}
                    if ($uiReady) { $form.Close(); $form.Dispose() }
                } else {
                    Write-Log "Cai dat khong thanh cong (exit code: $exitCode)."
                    if ($uiReady) {
                        $form.Close(); $form.Dispose()
                        [System.Windows.Forms.MessageBox]::Show(
                            "Cài đặt bản cập nhật chưa thành công (mã lỗi: $exitCode).`nVui lòng xem log tại: $logFile",
                            'Lỗi cập nhật Stapimex Bao Bì',
                            [System.Windows.Forms.MessageBoxButtons]::OK,
                            [System.Windows.Forms.MessageBoxIcon]::Warning
                        ) | Out-Null
                    }
                }
                """.formatted(safeLog, safeVer, appPid, safeInstaller, safeExe);
    }

    private static String escapePs(String s) {
        return s == null ? "" : s.replace("'", "''");
    }

    private static <T> T runWithTimeout(Callable<T> task, int timeoutSeconds) throws Exception {
        ExecutorService single = Executors.newSingleThreadExecutor(r -> {
            Thread t = new Thread(r, "baobi-update-check");
            t.setDaemon(true);
            return t;
        });
        Future<T> future = single.submit(task);
        try {
            return future.get(Math.max(2, timeoutSeconds), TimeUnit.SECONDS);
        } catch (TimeoutException te) {
            future.cancel(true);
            throw te;
        } finally {
            single.shutdownNow();
        }
    }

    private static String extractSafeFileName(String rawFile, String version) {
        String normalized = rawFile.replace('\\', '/');
        int slash = normalized.lastIndexOf('/');
        String name = slash >= 0 ? normalized.substring(slash + 1) : normalized;
        int query = name.indexOf('?');
        if (query >= 0) {
            name = name.substring(0, query);
        }
        name = name.replaceAll("[^a-zA-Z0-9._-]", "_");
        if (name.isBlank()) {
            name = "StapimexBaoBi-" + version + ".msi";
        }
        return name;
    }

    private static boolean isHttpUrl(String value) {
        String lower = value.toLowerCase(Locale.ROOT);
        return lower.startsWith("http://") || lower.startsWith("https://");
    }

    private static boolean isWindowsAbsolutePath(String value) {
        return value.length() >= 3 && Character.isLetter(value.charAt(0)) && value.charAt(1) == ':';
    }
}
