param([string]$Version = '3.0.5')
$ErrorActionPreference = 'Stop'
$root = [IO.Path]::GetFullPath($PSScriptRoot)
Set-Location -LiteralPath $root
if ($Version -notmatch '^\d+\.\d+\.\d+$') { throw 'Version must be numeric x.y.z' }
$release = Join-Path $root ('Releases\v' + $Version)
if (Test-Path -LiteralPath $release) { throw 'Release already exists. Build in a clean copy, verify it, and explicitly replace the existing local release.' }
& (Join-Path $root 'build.ps1')
$stage = Join-Path $root ('build\publication-' + [Guid]::NewGuid().ToString('N'))
$inputRoot = Join-Path $stage 'input'
$runtime = Join-Path $stage 'runtime'
New-Item -ItemType Directory -Path $inputRoot -Force | Out-Null
Copy-Item -LiteralPath (Join-Path $root 'CoreKeeperEditor.jar') -Destination $inputRoot
Copy-Item -LiteralPath (Join-Path $root 'web') -Destination $inputRoot -Recurse
& jlink --add-modules java.base,java.desktop,jdk.httpserver --strip-debug --no-header-files --no-man-pages --output $runtime
if ($LASTEXITCODE -ne 0) { throw 'Runtime build failed' }
& jpackage --type app-image --name CoreKeeperEditor --input $inputRoot --main-jar CoreKeeperEditor.jar --main-class Main --runtime-image $runtime --dest $stage --app-version $Version --vendor 'Core Keeper Save Editor' --description 'Local Core Keeper save editor' --java-options '--add-modules=jdk.httpserver'
if ($LASTEXITCODE -ne 0) { throw 'Native packaging failed' }
$image = Join-Path $stage 'CoreKeeperEditor'
foreach ($name in @('README.md','LICENSE','THIRD_PARTY_NOTICES.md','CHANGELOG.md','licenses')) {
    Copy-Item -LiteralPath (Join-Path $root $name) -Destination $image -Recurse
}
New-Item -ItemType Directory -Path (Join-Path $image 'docs') | Out-Null
foreach ($name in @('ARCHITECTURE.md','VALIDATION.md','PET_TALENTS.md','CHARACTER_STATS.md')) {
    Copy-Item -LiteralPath (Join-Path $root ('docs\' + $name)) -Destination (Join-Path $image 'docs')
}
New-Item -ItemType Directory -Path $release -Force | Out-Null
$target = Join-Path $release 'CoreKeeperEditor'
foreach ($path in @($image,$target)) {
    if (-not [IO.Path]::GetFullPath($path).StartsWith($root + '\', [StringComparison]::OrdinalIgnoreCase)) { throw 'Target outside project' }
}
Move-Item -LiteralPath $image -Destination $target
$zip = Join-Path $release ('CoreKeeperEditor-v' + $Version + '-windows-x64.zip')
Compress-Archive -LiteralPath $target -DestinationPath $zip -CompressionLevel Optimal
$checksum = (Get-FileHash -LiteralPath $zip -Algorithm SHA256).Hash.ToLowerInvariant() + '  ' + [IO.Path]::GetFileName($zip)
[IO.File]::WriteAllText((Join-Path $release 'SHA256SUMS.txt'), $checksum + [Environment]::NewLine, [Text.UTF8Encoding]::new($false))
Write-Output ('RELEASE ' + (Join-Path $target 'CoreKeeperEditor.exe'))
Write-Output ('ZIP ' + $zip)
