@echo off
setlocal EnableExtensions

set "MVNW_ROOT=%~dp0"
set "MVNW_CMD="

for /f "usebackq delims=" %%I in (`powershell -NoProfile -ExecutionPolicy Bypass -Command "$ErrorActionPreference = 'Stop'; $root = (Resolve-Path '%MVNW_ROOT%').Path; $propertiesPath = Join-Path $root '.mvn\wrapper\maven-wrapper.properties'; if (-not (Test-Path -LiteralPath $propertiesPath)) { throw 'Cannot read Maven Wrapper properties.' }; $properties = ConvertFrom-StringData ([System.IO.File]::ReadAllText($propertiesPath)); $distributionUrl = $properties['distributionUrl']; if ([string]::IsNullOrWhiteSpace($distributionUrl)) { throw 'distributionUrl is missing from Maven Wrapper properties.' }; if ($env:MVNW_REPOURL) { $distributionUrl = $env:MVNW_REPOURL.TrimEnd('/') + '/org/apache/maven/' + ($distributionUrl -replace '^.*/org/apache/maven/', '') }; $mavenUserHome = if ($env:MAVEN_USER_HOME) { $env:MAVEN_USER_HOME } else { Join-Path $HOME '.m2' }; $archiveName = Split-Path $distributionUrl -Leaf; $distributionName = [System.IO.Path]::GetFileNameWithoutExtension($archiveName) -replace '-bin$', ''; $sha256 = [System.Security.Cryptography.SHA256]::Create(); $hashBytes = $sha256.ComputeHash([System.Text.Encoding]::UTF8.GetBytes($distributionUrl)); $hash = [System.BitConverter]::ToString($hashBytes).Replace('-', '').ToLowerInvariant(); $mavenHome = Join-Path (Join-Path (Join-Path $mavenUserHome 'wrapper\dists') $distributionName) $hash; $mavenCommand = Join-Path $mavenHome 'bin\mvn.cmd'; if (-not (Test-Path -LiteralPath $mavenCommand)) { $parent = Split-Path $mavenHome -Parent; New-Item -ItemType Directory -Force -Path $parent | Out-Null; $archive = Join-Path ([System.IO.Path]::GetTempPath()) ('maven-wrapper-' + [Guid]::NewGuid().ToString() + '.zip'); $extractDirectory = Join-Path ([System.IO.Path]::GetTempPath()) ('maven-wrapper-' + [Guid]::NewGuid().ToString()); try { [Net.ServicePointManager]::SecurityProtocol = [Net.SecurityProtocolType]::Tls12; Write-Host ('Downloading Maven from ' + $distributionUrl); Invoke-WebRequest -UseBasicParsing -Uri $distributionUrl -OutFile $archive; Expand-Archive -LiteralPath $archive -DestinationPath $extractDirectory -Force; $sourceDirectory = Join-Path $extractDirectory $distributionName; if (-not (Test-Path -LiteralPath (Join-Path $sourceDirectory 'bin\mvn.cmd'))) { throw 'Downloaded Maven distribution was invalid.' }; Move-Item -LiteralPath $sourceDirectory -Destination $mavenHome } finally { Remove-Item -LiteralPath $archive -Force -ErrorAction SilentlyContinue; Remove-Item -LiteralPath $extractDirectory -Recurse -Force -ErrorAction SilentlyContinue } }; Write-Output $mavenCommand"`) do set "MVNW_CMD=%%I"

if not defined MVNW_CMD (
  echo Cannot start Maven from the wrapper. >&2
  exit /b 1
)

call "%MVNW_CMD%" %*
exit /b %ERRORLEVEL%
