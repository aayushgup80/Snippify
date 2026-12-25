param([string]$AppDir = $PSScriptRoot)
$ErrorActionPreference = 'Stop'
$AppDir = [IO.Path]::GetFullPath($AppDir)
Set-Location -LiteralPath $AppDir
$logDir = Join-Path $AppDir 'logs'
$null = New-Item -ItemType Directory -Path $logDir -Force
$logFile = Join-Path $logDir ("launcher-{0}.log" -f (Get-Date -Format 'yyyyMMdd-HHmmss'))

Add-Type -AssemblyName System.Windows.Forms
Add-Type -AssemblyName System.Drawing
[System.Windows.Forms.Application]::EnableVisualStyles()

$form = New-Object System.Windows.Forms.Form
$form.Text = 'Snippify'
$form.StartPosition = 'CenterScreen'
$form.Size = New-Object System.Drawing.Size(500, 292)
$form.FormBorderStyle = [System.Windows.Forms.FormBorderStyle]::FixedDialog
$form.MaximizeBox = $false
$form.MinimizeBox = $false
$form.BackColor = [System.Drawing.Color]::FromArgb(10, 15, 29)
$form.ForeColor = [System.Drawing.Color]::FromArgb(232, 241, 250)
$form.Font = New-Object System.Drawing.Font('Segoe UI', 9)

$brand = New-Object System.Windows.Forms.Label
$brand.Text = 'SNIPPIFY'
$brand.Font = New-Object System.Drawing.Font('Segoe UI Semibold', 19, [System.Drawing.FontStyle]::Bold)
$brand.ForeColor = [System.Drawing.Color]::FromArgb(48, 220, 229)
$brand.Location = New-Object System.Drawing.Point(28, 22)
$brand.Size = New-Object System.Drawing.Size(420, 38)
$form.Controls.Add($brand)

$subtitle = New-Object System.Windows.Forms.Label
$subtitle.Text = 'Preparing your developer workspace'
$subtitle.ForeColor = [System.Drawing.Color]::FromArgb(151, 169, 190)
$subtitle.Location = New-Object System.Drawing.Point(31, 63)
$subtitle.Size = New-Object System.Drawing.Size(420, 22)
$form.Controls.Add($subtitle)

$status = New-Object System.Windows.Forms.Label
$status.Text = 'Starting launcher...'
$status.Location = New-Object System.Drawing.Point(31, 112)
$status.Size = New-Object System.Drawing.Size(425, 24)
$form.Controls.Add($status)

$progress = New-Object System.Windows.Forms.ProgressBar
$progress.Location = New-Object System.Drawing.Point(31, 145)
$progress.Size = New-Object System.Drawing.Size(425, 13)
$progress.Minimum = 0
$progress.Maximum = 100
$progress.Style = [System.Windows.Forms.ProgressBarStyle]::Continuous
$form.Controls.Add($progress)

$detail = New-Object System.Windows.Forms.Label
$detail.Text = 'This may take a moment on the first launch.'
$detail.ForeColor = [System.Drawing.Color]::FromArgb(126, 146, 169)
$detail.Location = New-Object System.Drawing.Point(31, 171)
$detail.Size = New-Object System.Drawing.Size(425, 38)
$form.Controls.Add($detail)

$footer = New-Object System.Windows.Forms.Label
$footer.Text = 'LOCAL BUILD  |  YOUR SNIPPETS STAY ON THIS DEVICE'
$footer.Font = New-Object System.Drawing.Font('Segoe UI', 7)
$footer.ForeColor = [System.Drawing.Color]::FromArgb(99, 122, 147)
$footer.Location = New-Object System.Drawing.Point(31, 230)
$footer.Size = New-Object System.Drawing.Size(425, 18)
$form.Controls.Add($footer)

function Update-Stage([int]$Value, [string]$Message, [string]$Extra = '') {
    $progress.Value = [Math]::Max(0, [Math]::Min(100, $Value))
    $status.Text = $Message
    if ($Extra) { $detail.Text = $Extra }
    [System.Windows.Forms.Application]::DoEvents()
    Add-Content -LiteralPath $logFile -Value ("[{0}] {1} {2}" -f (Get-Date -Format 'HH:mm:ss'), $Message, $Extra)
}

function Show-LauncherError([string]$Message) {
    Update-Stage -Value $progress.Value -Message 'Snippify could not start' -Extra $Message
    $nl = [Environment]::NewLine
    [System.Windows.Forms.MessageBox]::Show($form, ($Message + $nl + $nl + 'Detailed log: ' + $logFile), 'Snippify launcher error', [System.Windows.Forms.MessageBoxButtons]::OK, [System.Windows.Forms.MessageBoxIcon]::Error) | Out-Null
}

function Invoke-LoggedProcess([string]$FilePath, [string]$Arguments, [string]$WorkingDirectory) {
    $stdout = Join-Path $logDir 'compile.stdout.log'
    $stderr = Join-Path $logDir 'compile.stderr.log'
    Remove-Item -LiteralPath $stdout,$stderr -Force -ErrorAction SilentlyContinue
    $proc = Start-Process -FilePath $FilePath -ArgumentList $Arguments -WorkingDirectory $WorkingDirectory -PassThru -NoNewWindow -RedirectStandardOutput $stdout -RedirectStandardError $stderr
    while (-not $proc.HasExited) {
        [System.Windows.Forms.Application]::DoEvents()
        Start-Sleep -Milliseconds 80
    }
    $proc.WaitForExit()
    if (Test-Path $stdout) { Get-Content $stdout -ErrorAction SilentlyContinue | Add-Content $logFile }
    if (Test-Path $stderr) { Get-Content $stderr -ErrorAction SilentlyContinue | Add-Content $logFile }
    return $proc.ExitCode
}

try {
    $form.Show()
    Update-Stage 5 'Initialising Snippify...' 'Checking the application folder.'
    $source = Join-Path $AppDir 'src\Main.java'
    if (-not (Test-Path -LiteralPath $source -PathType Leaf)) { throw "Missing source file: $source" }

    Update-Stage 15 'Checking Java installation...' 'A JDK 17 or newer is required.'
    $javacCommand = Get-Command javac -ErrorAction SilentlyContinue
    $javaCommand = Get-Command java -ErrorAction SilentlyContinue
    if (-not $javacCommand -or -not $javaCommand) { throw 'JDK 17 or newer was not found. Install a JDK from https://adoptium.net/ and retry.' }
    # Java prints version information to stderr; capture it without allowing
    # PowerShell's native-command error preference to abort the launcher.
    $savedErrorPreference = $ErrorActionPreference
    $ErrorActionPreference = 'Continue'
    try {
        $javacVersion = (& $javacCommand.Source -version 2>&1 | Out-String).Trim()
        $javaVersionText = (& $javaCommand.Source -version 2>&1 | Out-String)
    }
    finally {
        $ErrorActionPreference = $savedErrorPreference
    }
    Add-Content -LiteralPath $logFile -Value "Compiler: $javacVersion"
    if ($javaVersionText -match 'version "(\d+)') {
        if ([int]$Matches[1] -lt 17) { throw "Java 17 or newer is required. Found Java $($Matches[1])." }
    }

    $libDir = Join-Path $AppDir 'lib'
    $outDir = Join-Path $AppDir 'out'
    $null = New-Item -ItemType Directory -Path $libDir -Force
    $null = New-Item -ItemType Directory -Path $outDir -Force
    $jar = Join-Path $libDir 'jnativehook-2.2.2.jar'

    Update-Stage 28 'Checking required dependencies...' 'JNativeHook is downloaded only when missing.'
    if (-not (Test-Path -LiteralPath $jar -PathType Leaf)) {
        Update-Stage 35 'Downloading JNativeHook...' 'Connecting to Maven Central.'
        $url = 'https://repo.maven.apache.org/maven2/com/github/kwhat/jnativehook/2.2.2/jnativehook-2.2.2.jar'
        Invoke-WebRequest -Uri $url -OutFile $jar -UseBasicParsing
        if (-not (Test-Path $jar) -or (Get-Item $jar).Length -lt 10000) { throw 'JNativeHook download did not produce a valid JAR.' }
    }

    Update-Stage 58 'Preparing build directory...' 'Removing only previously compiled output.'
    Get-ChildItem -LiteralPath $outDir -Force -ErrorAction SilentlyContinue | Remove-Item -Recurse -Force

    Update-Stage 68 'Compiling Snippify...' 'Compiling src\Main.java.'
    $compileArgs = '-encoding UTF-8 -cp "' + $jar + '" -d "' + $outDir + '" "' + $source + '"'
    $compileExit = Invoke-LoggedProcess -FilePath $javacCommand.Source -Arguments $compileArgs -WorkingDirectory $AppDir
    if ($compileExit -ne 0) { throw "Compilation failed with exit code $compileExit. See logs\compile.stderr.log." }
    if (-not (Test-Path (Join-Path $outDir 'Main.class'))) { throw 'Compilation reported success but Main.class was not created.' }

    Update-Stage 92 'Launching Snippify...' 'Starting the desktop application.'
    $javaArgs = '--enable-native-access=ALL-UNNAMED -cp "' + $outDir + ';' + $jar + '" Main'
    $startInfo = New-Object System.Diagnostics.ProcessStartInfo
    $startInfo.FileName = $javaCommand.Source
    $startInfo.Arguments = $javaArgs
    $startInfo.WorkingDirectory = $AppDir
    $startInfo.UseShellExecute = $false
    $appProcess = [System.Diagnostics.Process]::Start($startInfo)
    if (-not $appProcess) { throw 'Windows could not start the Snippify Java process.' }
    Update-Stage 100 'Snippify is starting...' 'The launcher can now close.'
    Start-Sleep -Milliseconds 350
    $form.Close()
}
catch {
    $message = $_.Exception.Message
    Add-Content -LiteralPath $logFile -Value ("ERROR: " + ($_ | Out-String))
    if (-not $form.Visible) { $form.Show() }
    Show-LauncherError -Message $message
    $form.Close()
    exit 1
}
finally {
    if ($form -and -not $form.IsDisposed) { $form.Dispose() }
}
exit 0
