# Charge les variables du fichier .env dans la session PowerShell courante.
# Usage (a la racine du projet) :  . .\scripts\load-env.ps1
Get-Content .env | Where-Object { $_ -match '^\s*[^#\s][^=]*=' } | ForEach-Object {
    $name, $value = $_ -split '=', 2
    [System.Environment]::SetEnvironmentVariable($name.Trim(), $value.Trim(), 'Process')
}
Write-Host "Variables du fichier .env chargees dans cette session."
