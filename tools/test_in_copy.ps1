param([string]$Copy)
# Syncs the project into a separate copy, runs the game test there, and builds two picture sheets.
$root = Split-Path $PSScriptRoot
$py = "$env:LOCALAPPDATA\Programs\BlockbenchTools\python\Scripts\python.exe"
# An open game locks files in .gradle, so each side keeps its own.
robocopy $root $Copy /MIR /XD "$root\run" "$root\build" "$root\.gradle" "$root\art" "$root\.claude" "$Copy\run" "$Copy\build" "$Copy\.gradle" /R:2 /W:1 /NFL /NDL /NJH /NJS /NP | Out-Null
if ($LASTEXITCODE -ge 8) { "copy failed"; exit 1 }
$env:JAVA_HOME = "$env:USERPROFILE\.jdks\jdk-25.0.5.1+2"
Remove-Item "$Copy\run\smoke\screenshots\smoke_*.png" -ErrorAction SilentlyContinue
New-Item -ItemType Directory -Force "$Copy\build" | Out-Null
Push-Location $Copy
# In a process of its own: a new Gradle daemon would otherwise hold this script's output open for hours.
$run = Start-Process cmd.exe -ArgumentList '/c ".\gradlew.bat build runSmoke --priority=low --console=plain > build\smoke.log 2>&1"' -WindowStyle Hidden -PassThru
$null = $run.Handle
$run.WaitForExit()
$code = $run.ExitCode
Pop-Location
# Every run makes a new world. None of them is needed again.
Remove-Item "$Copy\run\smoke\saves\smoke-*" -Recurse -Force -ErrorAction SilentlyContinue
Get-Content "$Copy\build\smoke.log" | Select-String '\(smoke\)|\.java:\d+: error|/ERROR|InvalidInjection|Caused by|BUILD|went wrong' | Select-Object -First 25 | ForEach-Object { $_.Line }
& $py "$root\tools\hud_sheet.py" "$Copy\run\smoke\screenshots" "$Copy\build\hud_sheet.png"
exit $code