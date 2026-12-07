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
# HomeActivity: page buttons + update check after setContentView; volume keys in dispatchKeyEvent
$ha="$fenix\app\src\main\java\org\mozilla\fenix\HomeActivity.kt"
Patch $ha '        setContentView(binding.root)' '        setContentView(binding.root)
        // Zayi Browser e-ink page buttons and quiet update check.
        ZayiEink.installPageButtons(this)
        ZayiUpdate.checkAtLaunch(this, lifecycleScope)' 'home eink hook'
Patch $ha '    override fun dispatchKeyEvent(event: KeyEvent): Boolean {' '    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        // Zayi Browser: volume keys turn the page on e-ink.
        if (ZayiEink.handleVolumeKey(this, event)) {
            return true
        }' 'volume paging'
# GeckoEngineView: grayscale layer paint on the web view
$gv="$root\android-components\components\browser\engine-gecko\src\main\java\mozilla\components\browser\engine\gecko\GeckoEngineView.kt"
Patch $gv 'import android.graphics.Color' 'import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import android.view.View' 'grayscale imports'
Patch $gv '    init {
        addView(geckoView)' '    init {
        // Zayi Browser: grayscale web pages for e-ink. Saturation 0.
        val grayPaint =
            Paint().apply {
                colorFilter = ColorMatrixColorFilter(ColorMatrix().apply { setSaturation(0f) })
            }
        geckoView.setLayerType(View.LAYER_TYPE_HARDWARE, grayPaint)
        addView(geckoView)' 'grayscale layer'
# Manifest: update file provider
$mf="$fenix\app\src\main\AndroidManifest.xml"
$provider=@'
        <!-- Zayi Browser: serves the downloaded update APK to the installer. -->
        <provider
            android:name="androidx.core.content.FileProvider"
            android:authorities="${applicationId}.zayi.fileprovider"
            android:exported="false"
            android:grantUriPermissions="true">
            <meta-data
                android:name="android.support.FILE_PROVIDER_PATHS"
                android:resource="@xml/zayi_file_paths" />
        </provider>
    </application>
'@
Patch $mf '    </application>' $provider 'update provider'
'PATCHES2 DONE'
