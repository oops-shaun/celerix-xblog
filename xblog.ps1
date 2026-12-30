$ErrorActionPreference = 'Stop'
$tool = Join-Path $PSScriptRoot 'scripts\local\manager.py'
& python.exe -X utf8 -B -u $tool @args
exit $LASTEXITCODE
