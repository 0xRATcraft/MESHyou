param(
    [switch]$SkipDesktopCompile
)

$ErrorActionPreference = 'Stop'
$repoRoot = (Resolve-Path (Join-Path $PSScriptRoot '../..')).Path
Set-Location $repoRoot

if (-not $env:JAVA_HOME -or -not (Test-Path (Join-Path $env:JAVA_HOME 'bin/java.exe'))) {
    $candidates = @(
        'C:\Program Files\Microsoft\jdk-17.0.8.7-hotspot',
        'C:\Program Files\Eclipse Adoptium\jdk-17'
    )
    $env:JAVA_HOME = $candidates | Where-Object { Test-Path (Join-Path $_ 'bin/java.exe') } | Select-Object -First 1
}

if (-not $env:JAVA_HOME) {
    throw 'JDK 17 is required. Set JAVA_HOME to a JDK 17 installation.'
}

$java = Join-Path $env:JAVA_HOME 'bin/java.exe'
$wrapperJar = Join-Path $repoRoot 'gradle/wrapper/gradle-wrapper.jar'
if (-not (Test-Path $wrapperJar)) {
    throw "Gradle wrapper is missing: $wrapperJar"
}

function Invoke-Gradle([string[]]$Tasks) {
    & $java '-classpath' $wrapperJar 'org.gradle.wrapper.GradleWrapperMain' @Tasks '--no-daemon' '--console=plain'
    if ($LASTEXITCODE -ne 0) {
        throw "Gradle failed (exit $LASTEXITCODE): $($Tasks -join ' ')"
    }
}

Write-Host '==> Running shared mark-history regression tests'
Invoke-Gradle @(':composeApp:desktopTest')

if (-not $SkipDesktopCompile) {
    Write-Host '==> Compiling the shared and desktop Kotlin source sets'
    Invoke-Gradle @(':composeApp:compileKotlinDesktop')
}

Write-Host '==> Checking patch whitespace'
& git diff --check
if ($LASTEXITCODE -ne 0) {
    throw "git diff --check failed (exit $LASTEXITCODE)"
}

Write-Host 'QA checks passed. Run the iOS IPA workflow on macOS to validate the Apple targets and package.'
