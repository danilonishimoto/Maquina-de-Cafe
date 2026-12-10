
$env:DB_HOST = $null
$env:DB_NAME = $null
$env:DB_USERNAME = $null
$env:DB_PASSWORD = $null

$env:SPRING_DATASOURCE_URL = $null
$env:SPRING_DATASOURCE_USERNAME = $null
$env:SPRING_DATASOURCE_PASSWORD = $null

if (!(Test-Path ".env.prod")) {
    Write-Error "Arquivo .env.prod não encontrado."
    exit 1
}

Get-Content ".env.prod" | ForEach-Object {
    $line = $_.Trim()

    if ($line -and !$line.StartsWith("#")) {
        $parts = $line -split '=', 2

        if ($parts.Count -eq 2) {
            $key = $parts[0].Trim()
            $value = $parts[1].Trim()

            [Environment]::SetEnvironmentVariable(
                $key,
                $value,
                "Process"
            )
        }
    }
}

mvn spring-boot:run
