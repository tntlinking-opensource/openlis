[CmdletBinding()]
param(
    [Parameter(Mandatory = $true)]
    [string]$Name
)

$ErrorActionPreference = "Stop"

$serverRoot = Split-Path -Parent $PSScriptRoot
$migrationRoot = Join-Path $serverRoot "src\main\resources\db\migrations"

if (-not (Test-Path -LiteralPath $migrationRoot -PathType Container)) {
    New-Item -ItemType Directory -Path $migrationRoot -Force | Out-Null
}

$safeName = $Name.Trim()
foreach ($invalidChar in [IO.Path]::GetInvalidFileNameChars()) {
    $safeName = $safeName.Replace($invalidChar, "_")
}
$safeName = $safeName.Replace(" ", "_").Trim(".", "_")

if ([string]::IsNullOrWhiteSpace($safeName)) {
    throw "Migration name is empty after normalization."
}

$timestamp = Get-Date -Format "yyyyMMddHHmmss"
$fileName = "V${timestamp}__${safeName}.sql"
$filePath = Join-Path $migrationRoot $fileName

if (Test-Path -LiteralPath $filePath) {
    throw "Migration file already exists: $filePath"
}

$content = @(
    "-- Change: $Name",
    "-- Created: $(Get-Date -Format 'yyyy-MM-dd HH:mm:ss')",
    "",
    "-- Write one database change only.",
    ""
) -join [Environment]::NewLine

[IO.File]::WriteAllText($filePath, $content, [Text.UTF8Encoding]::new($false))

Write-Host "Created: $filePath"
