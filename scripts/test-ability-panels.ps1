param(
    [switch]$Client,
    [string]$Scenario = ""
)

$ErrorActionPreference = "Stop"
$root = Split-Path -Parent $PSScriptRoot
Set-Location $root

$env:JAVA_HOME = "C:\Program Files\Java\jdk-17"
$env:Path = "$env:JAVA_HOME\bin;" + $env:Path

.\gradlew.bat abilityPanelTest
if ($LASTEXITCODE -ne 0) {
    exit $LASTEXITCODE
}

if (-not $Client) {
    exit 0
}

$report = Join-Path $root "run\ui-panel-test.txt"
if (Test-Path $report) {
    Remove-Item $report
}

$clientArgs = @("runClient", "-PuiTest=true")
if ($Scenario) {
    $clientArgs += "-PuiTestScenario=$Scenario"
}
$clientProcess = Start-Process -FilePath ".\gradlew.bat" -ArgumentList $clientArgs -PassThru -NoNewWindow
$deadline = (Get-Date).AddMinutes(20)
$exitCode = 1
try {
    while ((Get-Date) -lt $deadline) {
        if (Test-Path $report) {
            Get-Content $report
            if (Select-String -Path $report -Pattern "UiPanelProbe ok" -Quiet) {
                $exitCode = 0
            }
            break
        }
        if ($clientProcess.HasExited) {
            Write-Error "Minecraft client exited before the UI probe wrote a report."
            break
        }
        Start-Sleep -Seconds 2
    }
    if (-not (Test-Path $report)) {
        Write-Error "UI probe did not finish within 20 minutes."
    }
}
finally {
    if (-not $clientProcess.HasExited) {
        Stop-Process -Id $clientProcess.Id -Force -ErrorAction SilentlyContinue
    }
    Get-Process -Name java -ErrorAction SilentlyContinue |
        Where-Object { $_.MainWindowTitle -match "Minecraft" } |
        Stop-Process -Force -ErrorAction SilentlyContinue
}
exit $exitCode
