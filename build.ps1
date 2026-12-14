$ErrorActionPreference = 'Stop'
Set-Location -LiteralPath $PSScriptRoot
$classes = Join-Path $PSScriptRoot ('build\classes-' + [Guid]::NewGuid().ToString('N'))
New-Item -ItemType Directory -Path $classes -Force | Out-Null
$sources = @(Get-ChildItem -LiteralPath (Join-Path $PSScriptRoot 'src') -Filter '*.java' -File | ForEach-Object FullName)
& javac -encoding UTF-8 --release 17 --add-modules jdk.httpserver -d $classes @sources
if ($LASTEXITCODE -ne 0) { throw 'Java compilation failed. JDK 17 or newer is required.' }
& jar --create --file (Join-Path $PSScriptRoot 'CoreKeeperEditor.jar') --main-class Main -C $classes .
if ($LASTEXITCODE -ne 0) { throw 'JAR creation failed' }
Write-Output (Join-Path $PSScriptRoot 'CoreKeeperEditor.jar')
