$ErrorActionPreference = 'Stop'
if ($env:OS -ne 'Windows_NT' -or -not [Environment]::Is64BitOperatingSystem) { throw 'Build this installer on Windows x64 with JDK 21, Maven and NSIS 3 installed.' }
$projectRoot = (Resolve-Path (Join-Path $PSScriptRoot '../..')).Path
Set-Location $projectRoot
$nsisCommand = Get-Command makensis.exe -ErrorAction SilentlyContinue
$makensis = if ($nsisCommand) { $nsisCommand.Source } else { Join-Path ${env:ProgramFiles(x86)} 'NSIS/makensis.exe' }
if (-not (Test-Path $makensis)) { throw 'Install NSIS 3 from https://nsis.sourceforge.io/Download and retry.' }
& mvn clean package dependency:copy-dependencies '-DincludeScope=runtime' '-DoutputDirectory=lib'
if ($LASTEXITCODE -ne 0) { throw 'Maven build or tests failed.' }
$stage = Join-Path $projectRoot 'target/windows-installer'
$payload = Join-Path $stage 'payload'
$app = Join-Path $payload 'app'
New-Item -ItemType Directory -Force $app | Out-Null
$dependencies = Get-Content (Join-Path $PSScriptRoot 'windows-dependencies.json') -Raw | ConvertFrom-Json
function Get-VerifiedFile($url, $hash, $destination) {
    Invoke-WebRequest -Uri $url -OutFile $destination -UseBasicParsing
    if ((Get-FileHash $destination -Algorithm SHA256).Hash -ne $hash) { throw "Checksum mismatch: $destination" }
}
$runtimeZip = Join-Path $stage 'jre.zip'
Get-VerifiedFile $dependencies.jre.url $dependencies.jre.sha256 $runtimeZip
$runtimeExtract = Join-Path $stage 'runtime-extracted'
Expand-Archive -Path $runtimeZip -DestinationPath $runtimeExtract
$runtime = Get-ChildItem $runtimeExtract -Directory | Where-Object { Test-Path (Join-Path $_.FullName 'bin/javaw.exe') } | Select-Object -First 1
if (-not $runtime) { throw 'Windows runtime archive layout is not recognized.' }
Copy-Item $runtime.FullName (Join-Path $payload 'runtime') -Recurse
Copy-Item 'target/nova-smart-1.0.0.jar' $app
Get-ChildItem 'lib/*.jar' | Where-Object { $_.Name -notlike 'javafx-*' } | Copy-Item -Destination $app
foreach ($module in @('base', 'graphics', 'controls', 'fxml')) {
    $dependency = $dependencies.javafx.$module
    Get-VerifiedFile $dependency.url $dependency.sha256 (Join-Path $app $dependency.filename)
}
foreach ($file in @('Diagnose-NOVA.cmd', 'README-WINDOWS.txt', 'NSIS-LICENSE.txt')) { Copy-Item (Join-Path $PSScriptRoot $file) $payload }
Copy-Item 'db.properties.example' $payload
$launcher = Join-Path $payload 'NOVA Smart.exe'
& $makensis "/DOUTPUT=$launcher" (Join-Path $PSScriptRoot 'launcher.nsi')
if ($LASTEXITCODE -ne 0) { throw 'Launcher compilation failed.' }
New-Item -ItemType Directory -Force 'dist' | Out-Null
$outputFile = Join-Path $projectRoot 'dist/NOVA-Smart-Setup-1.0.0-Windows-x64.exe'
& $makensis "/DPAYLOAD=$payload" "/DOUTPUT=$outputFile" (Join-Path $PSScriptRoot 'installer.nsi')
if ($LASTEXITCODE -ne 0) { throw 'Installer compilation failed.' }
Write-Host "Built: $outputFile"
