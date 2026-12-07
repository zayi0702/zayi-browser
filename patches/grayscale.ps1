$ErrorActionPreference='Stop'
$root='C:\Users\zenis\zayi-browser-ff\mobile\android'
function GrayHex($hex){
  # $hex like AARRGGBB or RRGGBB
  if($hex.Length -eq 8){ $a=$hex.Substring(0,2); $r=[Convert]::ToInt32($hex.Substring(2,2),16); $g=[Convert]::ToInt32($hex.Substring(4,2),16); $b=[Convert]::ToInt32($hex.Substring(6,2),16) }
  else { $a=''; $r=[Convert]::ToInt32($hex.Substring(0,2),16); $g=[Convert]::ToInt32($hex.Substring(2,2),16); $b=[Convert]::ToInt32($hex.Substring(4,2),16) }
  $y=[int][math]::Round(0.299*$r+0.587*$g+0.114*$b)
  # push near-white to white and near-black to black for e-ink
  if($y -ge 245){$y=255}; if($y -le 10){$y=0}
  $s='{0:X2}' -f $y
  return "$a$s$s$s"
}
$count=0
# PhotonColors.kt + any compose theme color files in ui/colors and compose/base
$files=@()
$files+=Get-ChildItem "$root\android-components\components\ui\colors" -Recurse -Filter *.kt
$files+=Get-ChildItem "$root\android-components\components\compose\base\src\main" -Recurse -Filter *.kt -ErrorAction SilentlyContinue
foreach($f in $files){
  $t=[IO.File]::ReadAllText($f.FullName); $orig=$t
  $t=[regex]::Replace($t,'Color\(0x([0-9A-Fa-f]{8})\)',{param($m) 'Color(0x'+(GrayHex $m.Groups[1].Value.ToUpper())+')'})
  if($t -ne $orig){ [IO.File]::WriteAllText($f.FullName,$t); $count++; "gray kt $($f.Name)" }
}
# colors.xml in fenix main + android-components components (values + values-night)
$xmls=Get-ChildItem "$root\fenix\app\src\main\res","$root\android-components\components" -Recurse -Filter colors.xml -ErrorAction SilentlyContinue |
  Where-Object { $_.FullName -match 'res\\values(-night)?\\colors.xml$' }
foreach($f in $xmls){
  $t=[IO.File]::ReadAllText($f.FullName); $orig=$t
  $t=[regex]::Replace($t,'#([0-9A-Fa-f]{8}|[0-9A-Fa-f]{6})\b',{param($m) '#'+(GrayHex $m.Groups[1].Value.ToUpper())})
  if($t -ne $orig){ [IO.File]::WriteAllText($f.FullName,$t); $count++ }
}
"gray files changed: $count"
