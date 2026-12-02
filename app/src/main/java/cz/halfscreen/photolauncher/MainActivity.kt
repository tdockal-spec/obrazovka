package cz.halfscreen.photolauncher

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.rememberAsyncImagePainter

class MainActivity : ComponentActivity() {

    companion object {
        const val PREFS_NAME = "halfscreen_prefs"
        const val KEY_PHOTO_URI = "photo_uri"
        const val KEY_TARGET_PACKAGE = "target_package"
        const val DEFAULT_TARGET_PACKAGE = "com.spotify.music"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Volitelně: window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        val prefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        if (!prefs.contains(KEY_TARGET_PACKAGE)) {
            prefs.edit().putString(KEY_TARGET_PACKAGE, DEFAULT_TARGET_PACKAGE).apply()
        }

        setContent {
            MaterialTheme(colorScheme = lightColorScheme()) {
                HalfScreenPhotoRoot(
                    isInMultiWindow = isInMultiWindowMode,
                    onLaunchBottomApp = { pkg -> launchInBottomHalf(pkg) },
                    onOpenAccessibilitySettings = {
                        startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
                    }
                )
            }
        }

        // Automatické spuštění cílové aplikace do spodní poloviny po otevření
        if (savedInstanceState == null) {
            window.decorView.postDelayed({
                val target = prefs.getString(KEY_TARGET_PACKAGE, DEFAULT_TARGET_PACKAGE)
                    ?: DEFAULT_TARGET_PACKAGE
                launchInBottomHalf(target)
            }, 350L)
        }
    }

    /**
     * Spustí cílovou aplikaci ve spodní polovině displeje.
     * Pokud zařízení není v režimu rozdělené obrazovky, požádá AccessibilityService
     * o přepnutí do split-screenu (horní polovina zůstane tato fotka, spodní cílová aplikace).
     */
    private fun launchInBottomHalf(packageName: String) {
        val launchIntent = packageManager.getLaunchIntentForPackage(packageName)
        if (launchIntent == null) {
            Toast.makeText(
                this,
                "Aplikace $packageName není v telefonu nainstalována.",
                Toast.LENGTH_LONG
            ).show()
            return
        }

        if (isInMultiWindowMode) {
            // Jsme už v rozdělené obrazovce -> otevřeme aplikaci v sousedním (spodním) okně
            launchIntent.addFlags(
                Intent.FLAG_ACTIVITY_LAUNCH_ADJACENT or
                    Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_MULTIPLE_TASK
            )
            startActivity(launchIntent)
        } else {
            // Požádáme SplitScreenAccessibilityService o rozdělení displeje a spuštění do spodní půlky
            val service = SplitScreenAccessibilityService.instance
            if (service != null) {
                service.enterSplitAndLaunchBottom(packageName)
            } else {
                Toast.makeText(
                    this,
                    "Zapněte službu Usnadnění pro automatické rozdělení obrazovky.",
                    Toast.LENGTH_LONG
                ).show()
                startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
            }
        }
    }
}

@Composable
fun HalfScreenPhotoRoot(
    isInMultiWindow: Boolean,
    onLaunchBottomApp: (String) -> Unit,
    onOpenAccessibilitySettings: () -> Unit
) {
    val context = LocalContext.current
    val prefs = remember {
        context.getSharedPreferences(MainActivity.PREFS_NAME, Context.MODE_PRIVATE)
    }

    var photoUri by remember {
        mutableStateOf(prefs.getString(MainActivity.KEY_PHOTO_URI, null)?.let { Uri.parse(it) })
    }
    var targetPackage by remember {
        mutableStateOf(
            prefs.getString(MainActivity.KEY_TARGET_PACKAGE, MainActivity.DEFAULT_TARGET_PACKAGE)
                ?: MainActivity.DEFAULT_TARGET_PACKAGE
        )
    }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            try {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            } catch (_: SecurityException) {
            }
            photoUri = uri
            prefs.edit().putString(MainActivity.KEY_PHOTO_URI, uri.toString()).apply()
        }
    }

    // V režimu rozdělené obrazovky zabírá tato aktivita právě horní polovinu displeje
    // a zobrazuje pouze čistou fotografii na celou plochu horního okna.
    if (isInMultiWindow) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
        ) {
            if (photoUri != null) {
                Image(
                    painter = rememberAsyncImagePainter(model = photoUri),
                    contentDescription = "Vybraná fotografie v horní polovině displeje",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.00f))
                )
            } else {
                Text(
                    text = "Klepněte pro výběr fotky",
                    color = Color.White,
                    modifier = Modifier.align(Alignment.Center)
                )
            }

            FilledTonalButton(
                onClick = {
                    photoPicker.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                },
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(12.dp),
                shape = RoundedCornerShape(10.dp)
            ) {
                Text("Změnit fotku", fontSize = 12.sp)
            }
        }
        return
    }

    // Když aplikace běží na celou obrazovku (před rozdělením), zobrazí náhled 50/50 + ovládání
    Column(modifier = Modifier.fillMaxSize().background(Color(0xFFF8FAFC))) {
        // Horní polovina (50 %): Náhled fotky
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .background(Color(0xFF0F172A))
        ) {
            if (photoUri != null) {
                Image(
                    painter = rememberAsyncImagePainter(model = photoUri),
                    contentDescription = "Náhled fotky",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Column(
                    modifier = Modifier.align(Alignment.Center),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("Horní polovina displeje", color = Color.White, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(6.dp))
                    Text("Vyberte fotku z galerie", color = Color(0xFFCBD5E1), fontSize = 13.sp)
                }
            }
        }

        // Spodní polovina (50 %): Nastavení a spouštěč do spodního okna
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(20.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Spustit aplikaci do spodní poloviny",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF0F172A)
                )
                OutlinedTextField(
                    value = targetPackage,
                    onValueChange = {
                        targetPackage = it
                        prefs.edit().putString(MainActivity.KEY_TARGET_PACKAGE, it).apply()
                    },
                    label = { Text("Package Name cílové aplikace") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(
                        onClick = {
                            photoPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Vybrat fotku")
                    }
                    OutlinedButton(
                        onClick = onOpenAccessibilitySettings,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Usnadnění")
                    }
                }
            }

            Button(
                onClick = { onLaunchBottomApp(targetPackage.trim()) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF15803D)),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("Rozdělit displej a spustit aplikaci", fontWeight = FontWeight.SemiBold)
            }
        }
    }
}
