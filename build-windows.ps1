
$ErrorActionPreference = "Stop"

$AppName = "TinyScanner"
$MainClass = "com.tiny.scanner.TinyScannerApplication"
$JarName = "tiny-scanner-1.0.0.jar"

Write-Host "Building project..."
mvn clean package

if ($LASTEXITCODE -ne 0) {
    throw "Maven build failed."
}

Write-Host "Preparing package input..."
New-Item -ItemType Directory -Force -Path ".\package-input" | Out-Null
Copy-Item ".\target\$JarName" ".\package-input\$JarName" -Force

Write-Host "Creating Windows application..."
New-Item -ItemType Directory -Force -Path ".\dist" | Out-Null

jpackage --type app-image `
    --name $AppName `
    --input ".\package-input" `
    --main-jar $JarName `
    --main-class $MainClass `
    --dest ".\dist" `
    --win-console

if ($LASTEXITCODE -ne 0) {
    throw "JPackage failed."
}

Write-Host "Build completed: .\dist\TinyScanner\TinyScanner.exe"
