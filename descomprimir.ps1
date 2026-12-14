param(
    [string]$ZipFile = "RODSER-HUB-Android-GitHub.zip",
    [string]$DestDir = "RodserHubRepo"
)

if (-not (Test-Path -Path $ZipFile)) {
    Write-Error "No se encontro el archivo '$ZipFile'."
    exit 1
}

New-Item -ItemType Directory -Force -Path $DestDir | Out-Null
Expand-Archive -Path $ZipFile -DestinationPath $DestDir -Force
Write-Host "Listo: archivos extraidos en '$DestDir'."
