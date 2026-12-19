$ErrorActionPreference = 'Stop'

if (-not (Test-Path '.\pom.xml')) {
    Write-Host 'Run this script from the BuildFFA project root (the folder containing pom.xml).' -ForegroundColor Red
    exit 1
}

# Remove files left behind when an older BuildFFA version was extracted over
# this project. They belong to the retired POS1/POS2 listener workflow.
$obsoleteFiles = @(
    '.\src\main\java\james\cyflixel\buildffa\listener\PlatformSelectionListener.java',
    '.\src\main\java\james\cyflixel\buildffa\arena\PlatformSelection.java'
)

foreach ($file in $obsoleteFiles) {
    if (Test-Path -LiteralPath $file) {
        Remove-Item -LiteralPath $file -Force
        Write-Host "Removed obsolete source: $file" -ForegroundColor Yellow
    }
}

Write-Host 'Building BuildFFA...' -ForegroundColor Cyan
& mvn clean package
if ($LASTEXITCODE -ne 0) {
    exit $LASTEXITCODE
}

Write-Host ''
Write-Host 'Build completed. Plugin JAR: target\buildffa.jar' -ForegroundColor Green
