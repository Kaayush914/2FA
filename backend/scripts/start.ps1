$ErrorActionPreference = "Stop"
function Load-EnvFile($path) {
  if (Test-Path $path) {
    Get-Content $path | ForEach-Object {
      if ($_ -match '^(?<k>[A-Za-z_][A-Za-z0-9_]*)=(?<v>.*)$') {
        [System.Environment]::SetEnvironmentVariable($Matches.k, $Matches.v, 'Process')
      }
    }
  }
}
Load-EnvFile "$PSScriptRoot/../.env"
Load-EnvFile "$PSScriptRoot/../.env.secrets"
npm start