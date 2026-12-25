
param(
    [string]$AppDir = $PSScriptRoot
)

$ErrorActionPreference = 'Stop'

$AppDir = [IO.Path]::GetFullPath($AppDir)
Set-Location -LiteralPath $AppDir

$logDir = Join-Path $AppDir 'logs'
New-Item -ItemType Directory -Path $logDir -Force | Out-Null

$logFile = Join-Path $logDir "launcher-$(Get-Date -Format 'yyyyMMdd-HHmmss').log"

Add-Type -AssemblyName System.Windows.Forms
Add-Type -AssemblyName System.Drawing

[System.Windows.Forms.Application]::EnableVisualStyles()

# ---------------- WINDOW ----------------

$form = New-Object System.Windows.Forms.Form
$form.Text = 'Snippify'
$form.StartPosition = 'CenterScreen'
$form.Size = New-Object System.Drawing.Size(500, 290)
$form.FormBorderStyle = 'FixedDialog'
$form.MaximizeBox = $false
$form.MinimizeBox = $false
$form.BackColor = [System.Drawing.Color]::FromArgb(10, 15, 29)
$form.ForeColor = [System.Drawing.Color]::White
$form.Font = New-Object System.Drawing.Font('Segoe UI', 9)

$brand = New-Object System.Windows.Forms.Label
$brand.Text = 'SNIPPIFY'
$brand.Font = New-Object System.Drawing.Font('Segoe UI', 21, [System.Drawing.FontStyle]::Bold)
$brand.ForeColor = [System.Drawing.Color]::FromArgb(48, 220, 229)
$brand.Location = New-Object System.Drawing.Point(28, 22)
$brand.Size = New-Object System.Drawing.Size(420, 40)
$form.Controls.Add($brand)

$subtitle = New-Object System.Windows.Forms.Label
$subtitle.Text = 'Preparing your developer workspace'
$subtitle.ForeColor = [System.Drawing.Color]::FromArgb(151, 169, 190)
$subtitle.Location = New-Object System.Drawing.Point(31, 65)
$subtitle.Size = New-Object System.Drawing.Size(420, 22)
$form.Controls.Add($subtitle)

$status = New-Object System.Windows.Forms.Label
$status.Text = 'Initialising...'
$status.Location = New-Object System.Drawing.Point(31, 112)
$status.Size = New-Object System.Drawing.Size(425, 24)
$form.Controls.Add($status)

$progress = New-Object System.Windows.Forms.ProgressBar
$progress.Location = New-Object System.Drawing.Point(31, 145)
$progress.Size = New-Object System.Drawing.Size(425, 14)
$progress.Minimum = 0
$progress.Maximum = 100
$form.Controls.Add($progress)

$detail = New-Object System.Windows.Forms.Label
$detail.Text = 'Please wait while Snippify prepares.'
$detail.ForeColor = [System.Drawing.Color]::FromArgb(126, 146, 169)
$detail.Location = New-Object System.Drawing.Point(31, 175)
$detail.Size = New-Object System.Drawing.Size(425, 38)
$form.Controls.Add($detail)

$footer = New-Object System.Windows.Forms.Label
$footer.Text = 'LOCAL BUILD | YOUR SNIPPETS STAY ON THIS DEVICE'
$footer.Font = New-Object System.Drawing.Font('Segoe UI', 7)
$footer.ForeColor = [System.Drawing.Color]::FromArgb(99, 122, 147)
$footer.Location = New-Object System.Drawing.Point(31, 230)
$footer.Size = New-Object System.Drawing.Size(425, 18)
$form.Controls.Add($footer)

function Update-Stage {
    param(
        [int]$Value,
        [string]$Message,
        [string]$Extra
    )

    $progress.Value = [Math]::Max(0, [Math]::Min(100, $Value))
    $status.Text = $Message
    $detail.Text = $Extra

    [System.Windows.Forms.Application]::DoEvents()

    Add-Content -LiteralPath $logFile -Value (
        "[$(Get-Date -Format 'HH:mm:ss')] $Message - $Extra"
    )
}

function Show-Error {
    param([string]$Message)

    $status.Text = 'Snippify could not start'
    $detail.Text = $Message

    Add-Content -LiteralPath $logFile -Value $Message

    [System.Windows.Forms.MessageBox]::Show(
        $form,
        "$Message`r`n`r`nLog: $logFile",
        'Snippify Error',
        [System.Windows.Forms.MessageBoxButtons]::OK,
        [System.Windows.Forms.MessageBoxIcon]::Error
    ) | Out-Null
}

try {
    $form.Show()
    Update-Stage 5 'Initialising...' 'Checking application files.'

    $source = Join-Path $AppDir 'src\Main.java'

    if (!(Test-Path -LiteralPath $source)) {
        throw 'src\Main.java was not found.'
    }

    # JAVA CHECK

    Update-Stage 15 'Checking Java...' 'Looking for JDK 17 or newer.'

    $javac = Get-Command javac -ErrorAction SilentlyContinue
    $java = Get-Command java -ErrorAction SilentlyContinue

    if (!$javac -or !$java) {
        throw 'JDK 17 or newer is required. Install it from https://adoptium.net/'
    }

    $previousErrorActionPreference = $ErrorActionPreference
    $ErrorActionPreference = "Continue"

    try {
        $javaVersion = (& $java.Source -version 2>&1 | Out-String)
    }
    finally {
        $ErrorActionPreference = $previousErrorActionPreference
    }

    if ($javaVersion -match 'version "(\d+)') {
        if ([int]$Matches[1] -lt 17) {
            throw 'Your Java version is older than 17.'
        }
    }

    # DIRECTORIES

    $libDir = Join-Path $AppDir 'lib'
    $outDir = Join-Path $AppDir 'out'

    New-Item -ItemType Directory -Path $libDir -Force | Out-Null
    New-Item -ItemType Directory -Path $outDir -Force | Out-Null

    # DEPENDENCY

    Update-Stage 28 'Checking dependencies...' 'Checking JNativeHook.'

    $jar = Join-Path $libDir 'jnativehook-2.2.2.jar'

    if (!(Test-Path -LiteralPath $jar)) {
        Update-Stage 38 'Downloading JNativeHook...' 'Connecting to Maven Central.'

        $url = 'https://repo.maven.apache.org/maven2/com/github/kwhat/jnativehook/2.2.2/jnativehook-2.2.2.jar'

        Invoke-WebRequest -Uri $url -OutFile $jar -UseBasicParsing

        if (!(Test-Path $jar) -or (Get-Item $jar).Length -lt 10000) {
            throw 'JNativeHook download failed or produced an invalid file.'
        }
    }

    # PREPARE BUILD

    Update-Stage 55 'Preparing build...' 'Cleaning previous compiled output.'

    Get-ChildItem -LiteralPath $outDir -Force |
        Remove-Item -Recurse -Force

    # COMPILE

    Update-Stage 65 'Compiling Snippify...' 'Compiling Main.java.'

    $stdout = Join-Path $logDir 'compile.stdout.log'
    $stderr = Join-Path $logDir 'compile.stderr.log'

    $compileArgs = @(
        '-encoding UTF-8'
        '-cp'
        "`"$jar`""
        '-d'
        "`"$outDir`""
        "`"$source`""
    )

    $process = Start-Process `
        -FilePath $javac.Source `
        -ArgumentList ($compileArgs -join ' ') `
        -WorkingDirectory $AppDir `
        -NoNewWindow `
        -Wait `
        -PassThru `
        -RedirectStandardOutput $stdout `
        -RedirectStandardError $stderr

    if ($process.ExitCode -ne 0) {
        $compilerError = Get-Content $stderr -Raw -ErrorAction SilentlyContinue
        throw "Compilation failed:`r`n$compilerError"
    }

    if (!(Test-Path (Join-Path $outDir 'Main.class'))) {
        throw 'Main.class was not generated.'
    }

    # LAUNCH

    Update-Stage 90 'Launching Snippify...' 'Starting the desktop application.'

    $javaArgs = "--enable-native-access=ALL-UNNAMED -cp `"$outDir;$jar`" Main"

    $startInfo = New-Object System.Diagnostics.ProcessStartInfo
    $startInfo.FileName = $java.Source
    $startInfo.Arguments = $javaArgs
    $startInfo.WorkingDirectory = $AppDir
    $startInfo.UseShellExecute = $false

    $app = [System.Diagnostics.Process]::Start($startInfo)

    if (!$app) {
        throw 'Could not start the Snippify process.'
    }

    Update-Stage 100 'Snippify is starting!' 'Enjoy your coding workflow.'

    Start-Sleep -Milliseconds 500
    $form.Close()
}
catch {
    $message = $_.Exception.Message

    Add-Content -LiteralPath $logFile -Value ($_ | Out-String)

    Show-Error $message

    $form.Close()
    exit 1
}
finally {
    if ($form -and !$form.IsDisposed) {
        $form.Dispose()
    }
}

exit 0
