param([switch]$Offline, [string[]]$Tasks = @('build'))
$ErrorActionPreference = 'Stop'
$projectDir = Split-Path -Parent $PSScriptRoot
$localJdk = Join-Path $projectDir '.tools/jdk-25.0.4.1+1'
if (Test-Path -LiteralPath $localJdk) { $env:JAVA_HOME = $localJdk }
if (-not $env:JAVA_HOME) { throw 'Defina JAVA_HOME para um JDK 25 antes do build.' }
$env:GRADLE_USER_HOME = Join-Path $projectDir '.gradle-home'
Push-Location $projectDir
try {
    $gradleArgs = @('--console=plain') + $Tasks
    if ($Offline) { $gradleArgs += '--offline' }
    & './gradlew.bat' @gradleArgs
    if ($LASTEXITCODE -ne 0) { throw "Gradle falhou: $LASTEXITCODE" }
} finally { Pop-Location }
