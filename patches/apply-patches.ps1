$ErrorActionPreference='Stop'
$root='C:\Users\zenis\zayi-browser-ff\mobile\android'
$fenix="$root\fenix"
function Patch($file,$old,$new,$label){
  $t=[IO.File]::ReadAllText($file)
  if($t.Contains($new) -and -not $t.Contains($old)){ "skip $label"; return }
  if(-not $t.Contains($old)){ throw "ANCHOR MISSING: $label in $file" }
  [IO.File]::WriteAllText($file,$t.Replace($old,$new))
  "patched $label"
}
# --- app/build.gradle: identity, signing, version, abi ---
$bg="$fenix\app\build.gradle"
Patch $bg 'applicationId "org.mozilla"' 'applicationId "id.zayi"' 'applicationId'
Patch $bg 'applicationIdSuffix ".firefox"' 'applicationIdSuffix ".browser"' 'release suffix'
Patch $bg '"sharedUserId": "org.mozilla.firefox.sharedID",' '' 'sharedUserId placeholder'
Patch $bg 'include "armeabi-v7a", "arm64-v8a", "x86_64"' 'include "arm64-v8a"' 'arm64 only'
# signing config from keystore.properties in fenix root (git-ignored)
$signBlock=@'
// Zayi Browser release signing: keystore.properties in the fenix root.
def zayiKeystoreProps = new Properties()
def zayiKeystoreFile = rootProject.file("keystore.properties")
if (zayiKeystoreFile.exists()) {
    zayiKeystoreFile.withInputStream { zayiKeystoreProps.load(it) }
}

android {
'@
Patch $bg "`nandroid {`n    project.maybeConfigForJetpackBenchmark(it)" "`n$signBlock    project.maybeConfigForJetpackBenchmark(it)" 'signing props load'
$signCfg=@'
    signingConfigs {
        if (zayiKeystoreFile.exists()) {
            zayi {
                storeFile file(zayiKeystoreProps.getProperty("storeFile"))
                storePassword zayiKeystoreProps.getProperty("storePassword")
                keyAlias zayiKeystoreProps.getProperty("keyAlias")
                keyPassword zayiKeystoreProps.getProperty("keyPassword")
            }
        }
    }

    buildTypes {
'@
Patch $bg "    buildTypes {`n        debug {" "$signCfg        debug {" 'signing config zayi'
# releaseTemplate: use zayi key when present, else debug (local only)
Patch $bg 'signingConfig = signingConfigs.debug
        }

        if (gradle.hasProperty("localProperties.debuggable")' 'signingConfig = zayiKeystoreFile.exists() ? signingConfigs.zayi : signingConfigs.debug
        }

        if (gradle.hasProperty("localProperties.debuggable")' 'release signing'
# version: branchBuild prop wins for release types too
Patch $bg 'def versionName = buildType == ''nightly'' ?
                    "${Config.nightlyVersionName(project)}" :
                    "${Config.releaseVersionName(project)}"' 'def versionName = gradle.hasProperty("localProperties.branchBuild.fenix.version") ?
                    gradle.getProperty("localProperties.branchBuild.fenix.version") :
                    (buildType == ''nightly'' ?
                    "${Config.nightlyVersionName(project)}" :
                    "${Config.releaseVersionName(project)}")' 'version name override'
Patch $bg 'def versionCodeOverride = Config.generateFennecVersionCode(abi)' 'def versionCodeOverride = gradle.hasProperty("localProperties.branchBuild.fenix.versionCode") ?
                        gradle.getProperty("localProperties.branchBuild.fenix.versionCode").toInteger() :
                        Config.generateFennecVersionCode(abi)' 'version code override'
# --- release manifest: no sharedUserId ---
$rm="$fenix\app\src\release\AndroidManifest.xml"
$t=[IO.File]::ReadAllText($rm)
$t=$t -replace '\s*android:sharedUserId="\$\{sharedUserId\}"',''
$t=$t -replace '\s*android:sharedUserMaxSdkVersion="32"',''
[IO.File]::WriteAllText($rm,$t); 'patched release manifest'
# --- names ---
foreach($f in @("$fenix\app\src\release\res\values\static_strings.xml")){
  $t=[IO.File]::ReadAllText($f); $t=$t.Replace('>Firefox<','>Zayi Browser<'); [IO.File]::WriteAllText($f,$t)
}
$ms="$fenix\app\src\main\res\values\static_strings.xml"
$t=[IO.File]::ReadAllText($ms)
$t=$t.Replace('>Firefox Fenix<','>Zayi Browser<')
$t=$t.Replace('<string name="firefox" translatable="false">Firefox</string>','<string name="firefox" translatable="false">Zayi Browser</string>')
[IO.File]::WriteAllText($ms,$t); 'patched names'
# --- icon: B/W geometric mark, white background ---
$icon=@'
<?xml version="1.0" encoding="utf-8"?>
<!-- Zayi Browser mark: black ring and bar on white. No gradient. -->
<vector xmlns:android="http://schemas.android.com/apk/res/android"
    android:width="108dp" android:height="108dp"
    android:viewportWidth="108" android:viewportHeight="108">
    <path android:fillColor="#FFFFFF" android:pathData="M0,0 h108 v108 h-108 Z"/>
    <path android:fillColor="#000000" android:fillType="evenOdd"
        android:pathData="M54,22 a32,32 0 1,0 0.01,0 M54,34 a20,20 0 1,1 -0.01,0 Z"/>
    <path android:fillColor="#000000" android:pathData="M34,50 h40 v8 h-40 Z"/>
</vector>
'@
foreach($d in @('release','main','nightly','beta','debug')){
  $p="$fenix\app\src\$d\res\drawable\ic_launcher_foreground.xml"
  if(Test-Path (Split-Path $p)){ [IO.File]::WriteAllText($p,$icon); "icon $d" }
}
$mono="$fenix\app\src\main\res\drawable\ic_launcher_monochrome.xml"
if(Test-Path $mono){ [IO.File]::WriteAllText($mono,$icon); 'icon monochrome' }
foreach($f in Get-ChildItem "$fenix\app\src" -Recurse -Filter colors.xml | Where-Object { $_.FullName -match 'res\\values\\colors.xml$' }){
  $t=[IO.File]::ReadAllText($f.FullName)
  if($t -match 'ic_launcher_background'){
    $t=$t -replace '(<color name="ic_launcher_background">)[^<]+(</color>)','${1}#FFFFFF${2}'
    [IO.File]::WriteAllText($f.FullName,$t); "icon bg $($f.FullName)"
  }
}
# --- settings defaults: light theme, https only ---
$st="$fenix\app\src\main\java\org\mozilla\fenix\utils\Settings.kt"
Patch $st 'appContext.getPreferenceKey(R.string.pref_key_light_theme),
            default = false,' 'appContext.getPreferenceKey(R.string.pref_key_light_theme),
            default = true,' 'light theme default'
Patch $st 'appContext.getPreferenceKey(R.string.pref_key_https_only),
            default = false,' 'appContext.getPreferenceKey(R.string.pref_key_https_only),
            default = true,' 'https only default'
'ALL PATCHES DONE'
