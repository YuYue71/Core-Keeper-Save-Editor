param([string]$Version = '3.0.1')
$ErrorActionPreference = 'Stop'
if ($Version -notmatch '^\d+\.\d+\.\d+$') { throw 'Version must be numeric x.y.z' }
$root = [IO.Path]::GetFullPath($PSScriptRoot)
$repo = Join-Path $root 'Repo'
$stage = Join-Path $root ('build\source-' + [Guid]::NewGuid().ToString('N'))
$files = @('README.md','LICENSE','THIRD_PARTY_NOTICES.md','CHANGELOG.md','.gitignore','build.cmd','start.cmd','test.cmd','package-release.ps1','prepare-github.ps1','啟動.cmd','使用說明.txt')
$docs = @('ARCHITECTURE.md','VALIDATION.md','PET_TALENTS.md','CHARACTER_STATS.md','PUBLISHING.md','GITHUB_ABOUT.md','RELEASE_NOTES.md','DISCORD_POST.txt')
foreach ($name in $docs) { $files += 'docs\' + $name }
foreach ($folder in @('src','web','tests','licenses')) {
    foreach ($file in Get-ChildItem -LiteralPath (Join-Path $root $folder) -File -Recurse) {
        if ($file.Attributes -band [IO.FileAttributes]::ReparsePoint) { throw 'Source links are not allowed' }
        $files += $file.FullName.Substring($root.Length + 1)
    }
}
foreach ($dest in @($repo,$stage)) {
    New-Item -ItemType Directory -Path $dest -Force | Out-Null
    foreach ($relative in $files) {
        $target = Join-Path $dest $relative
        New-Item -ItemType Directory -Path (Split-Path -Parent $target) -Force | Out-Null
        Copy-Item -LiteralPath (Join-Path $root $relative) -Destination $target
    }
}
$release = Join-Path $root ('Releases\v' + $Version)
New-Item -ItemType Directory -Path $release -Force | Out-Null
$zip = Join-Path $release ('CoreKeeperEditor-v' + $Version + '-source.zip')
if (Test-Path -LiteralPath $zip) { throw 'Source archive already exists' }
# Zip only the clean allowlisted stage, including the dot-prefixed gitignore.
Add-Type -AssemblyName System.IO.Compression.FileSystem
[IO.Compression.ZipFile]::CreateFromDirectory($stage, $zip, [IO.Compression.CompressionLevel]::Optimal, $false)
foreach ($name in @('RELEASE_NOTES.md','DISCORD_POST.txt')) {
    Copy-Item -LiteralPath (Join-Path $root ('docs\' + $name)) -Destination $release
}
$lines = @(Get-ChildItem -LiteralPath $release -Filter '*.zip' -File | Sort-Object Name | ForEach-Object {
    (Get-FileHash -LiteralPath $_.FullName -Algorithm SHA256).Hash.ToLowerInvariant() + '  ' + $_.Name
})
[IO.File]::WriteAllLines((Join-Path $release 'SHA256SUMS.txt'), $lines, [Text.UTF8Encoding]::new($false))
Write-Output ('SOURCE ' + $zip)
