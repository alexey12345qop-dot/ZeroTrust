package com.zerotrust

// ============================================================
// 1. IMPORTS
// ============================================================

import android.Manifest
import android.app.role.RoleManager
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings

import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

import androidx.core.content.ContextCompat

import com.zerotrust.ui.theme.ZeroTrustTheme

import kotlin.math.*
import kotlin.random.Random


// ============================================================
// 2. MAIN ACTIVITY
// ============================================================

class MainActivity : ComponentActivity() {

    // --------------------------------------------------------
    // 2.1. SharedPreferences constants
    // --------------------------------------------------------

    companion object {
        const val PREFS_NAME = "blocker_settings"
        const val BLOCKER_ENABLED = "blocker_enabled"
        const val CONTACTS_PERMISSION_REQUESTED =
            "contacts_permission_requested"
    }


    // --------------------------------------------------------
    // 2.2. Application state
    // --------------------------------------------------------

    private var contactsGranted by mutableStateOf(false)
    private var screeningRoleGranted by mutableStateOf(false)
    private var blockerEnabled by mutableStateOf(false)


    // --------------------------------------------------------
    // 2.3. Contacts permission result handler
    // --------------------------------------------------------

    private val contactsPermissionLauncher =
        registerForActivityResult(
            ActivityResultContracts.RequestPermission()
        ) { granted ->

            getSharedPreferences(PREFS_NAME, MODE_PRIVATE)
                .edit()
                .putBoolean(CONTACTS_PERMISSION_REQUESTED, true)
                .apply()

            refreshStatus()

            if (granted) {
                requestScreeningRole()
            }
        }


    // --------------------------------------------------------
    // 2.4. Call screening role result handler
    // --------------------------------------------------------

    private val screeningRoleLauncher =
        registerForActivityResult(
            ActivityResultContracts.StartActivityForResult()
        ) {
            refreshStatus()
        }


    // --------------------------------------------------------
    // 2.5. App settings result handler
    // --------------------------------------------------------

    private val appSettingsLauncher =
        registerForActivityResult(
            ActivityResultContracts.StartActivityForResult()
        ) {
            refreshStatus()
        }


    // ========================================================
    // 3. ACTIVITY LIFECYCLE
    // ========================================================

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // System bars appearance
        window.statusBarColor = android.graphics.Color.BLACK
        window.navigationBarColor = android.graphics.Color.BLACK

        androidx.core.view.WindowInsetsControllerCompat(
            window,
            window.decorView
        ).isAppearanceLightStatusBars = false

        // Initial status check
        refreshStatus()

        // Compose UI
        setContent {
            ZeroTrustTheme {
                MainScreen(
                    enabled = blockerEnabled,
                    onToggle = { toggleBlocker() }
                )
            }
        }

        // Initial permission and role requests
        if (!contactsGranted) {
            requestContactsPermission()
        } else if (!screeningRoleGranted) {
            requestScreeningRole()
        }
    }


    override fun onResume() {
        super.onResume()
        refreshStatus()
    }


    // ========================================================
    // 4. PERMISSION AND ROLE STATUS
    // ========================================================

    private fun refreshStatus() {

        // Contacts permission
        contactsGranted =
            ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.READ_CONTACTS
            ) == PackageManager.PERMISSION_GRANTED

        // Call screening role
        screeningRoleGranted =
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val manager = getSystemService(RoleManager::class.java)

                manager.isRoleAvailable(RoleManager.ROLE_CALL_SCREENING) &&
                        manager.isRoleHeld(RoleManager.ROLE_CALL_SCREENING)
            } else {
                false
            }

        // Blocker can be enabled only when both requirements are met
        blockerEnabled =
            getSharedPreferences(PREFS_NAME, MODE_PRIVATE)
                .getBoolean(BLOCKER_ENABLED, false) &&
                    contactsGranted &&
                    screeningRoleGranted
    }


    // ========================================================
    // 5. PERMISSION REQUESTS
    // ========================================================

    // --------------------------------------------------------
    // 5.1. Open application settings
    // --------------------------------------------------------

    private fun openAppSettings() {
        val intent = Intent(
            Settings.ACTION_APPLICATION_DETAILS_SETTINGS
        ).apply {
            data = Uri.fromParts("package", packageName, null)
        }

        appSettingsLauncher.launch(intent)
    }


    // --------------------------------------------------------
    // 5.2. Request contacts permission
    // --------------------------------------------------------

    private fun requestContactsPermission() {
        if (contactsGranted) return

        val prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE)

        val wasRequested = prefs.getBoolean(
            CONTACTS_PERMISSION_REQUESTED,
            false
        )

        when {
            shouldShowRequestPermissionRationale(
                Manifest.permission.READ_CONTACTS
            ) -> {
                contactsPermissionLauncher.launch(
                    Manifest.permission.READ_CONTACTS
                )
            }

            !wasRequested -> {
                contactsPermissionLauncher.launch(
                    Manifest.permission.READ_CONTACTS
                )
            }

            else -> {
                // Android no longer shows the system permission dialog.
                // Open application settings instead.
                openAppSettings()
            }
        }
    }


    // --------------------------------------------------------
    // 5.3. Request call screening role
    // --------------------------------------------------------

    private fun requestScreeningRole() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val manager = getSystemService(RoleManager::class.java)

            if (manager.isRoleAvailable(RoleManager.ROLE_CALL_SCREENING) &&
                !manager.isRoleHeld(RoleManager.ROLE_CALL_SCREENING)
            ) {
                screeningRoleLauncher.launch(
                    manager.createRequestRoleIntent(
                        RoleManager.ROLE_CALL_SCREENING
                    )
                )
            }
        }
    }


    // ========================================================
    // 6. BLOCKER CONTROL
    // ========================================================

    private fun toggleBlocker() {

        // First: check contacts permission
        if (!contactsGranted) {
            requestContactsPermission()
            return
        }

        // Second: check call screening role
        if (!screeningRoleGranted) {
            requestScreeningRole()
            return
        }

        // Third: toggle blocker
        val newState = !blockerEnabled

        getSharedPreferences(PREFS_NAME, MODE_PRIVATE)
            .edit()
            .putBoolean(BLOCKER_ENABLED, newState)
            .apply()

        blockerEnabled = newState
    }
}


// ============================================================
// 7. MAIN SCREEN
// ============================================================

@Composable
private fun MainScreen(
    enabled: Boolean,
    onToggle: () -> Unit
) {

    // ========================================================
    // 7.1. SPIRAL ROTATION ANIMATION
    // ========================================================

    // Current rotation angle
    val rotationState = remember {
        mutableFloatStateOf(0f)
    }

    // Smooth rotation speed change
    val angularSpeed by animateFloatAsState(
        targetValue = if (enabled) 20f else 0f,
        animationSpec = tween(
            durationMillis = 1200,
            easing = LinearEasing
        ),
        label = "rotationSpeed"
    )

    // Update rotation angle according to current speed
    LaunchedEffect(Unit) {
        var previousFrameNanos = 0L

        while (true) {
            withFrameNanos { frameTimeNanos ->

                if (previousFrameNanos != 0L) {
                    val deltaSeconds =
                        (frameTimeNanos - previousFrameNanos) /
                                1_000_000_000f

                    rotationState.floatValue =
                        (rotationState.floatValue +
                                angularSpeed * deltaSeconds) % 360f
                }

                previousFrameNanos = frameTimeNanos
            }
        }
    }

    val rotation = rotationState.floatValue


    // ========================================================
    // 7.2. RANDOM DIGITS
    // ========================================================

    val randomDigits = remember {
        buildString {
            repeat(1000) {
                append(Random.nextInt(0, 10))
            }
        }
    }


    // ========================================================
    // 7.3. MAIN SCREEN CONTAINER
    // ========================================================

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {


        // ====================================================
        // 8. SPIRAL DRAWING
        // ====================================================

        Canvas(
            modifier = Modifier.fillMaxSize()
        ) {
            drawIntoCanvas { canvas ->

                val nativeCanvas = canvas.nativeCanvas


                // ------------------------------------------------
                // 8.1. Canvas dimensions and center
                // ------------------------------------------------

                val centerX = size.width / 2f
                val centerY = size.height / 2f

                val maxDimension = max(size.width, size.height)
                val minDimension = min(size.width, size.height)


                // ------------------------------------------------
                // 8.2. Drawing parameters
                // ------------------------------------------------

                val fadeDistance = 180.dp.toPx()
                val baseAlpha = 220

                val paint = android.graphics.Paint(
                    android.graphics.Paint.ANTI_ALIAS_FLAG or
                            android.graphics.Paint.SUBPIXEL_TEXT_FLAG
                ).apply {
                    color = android.graphics.Color.rgb(205, 205, 205)
                    alpha = baseAlpha
                    textSize = minDimension * 0.033f
                    isAntiAlias = true
                    isSubpixelText = true
                    textAlign = android.graphics.Paint.Align.CENTER

                    typeface = android.graphics.Typeface.create(
                        android.graphics.Typeface.SERIF,
                        android.graphics.Typeface.NORMAL
                    )
                }


                // ------------------------------------------------
                // 8.3. Select digits for the spiral
                // ------------------------------------------------

                val digits = if (enabled) {
                    "314159265358979323846264338327950288419716939937510" +
                            "58209749445923078164062862089986280348253421170679" +
                            "82148086513282306647093844609550582231725359408128"
                } else {
                    "315" + randomDigits.drop(3)
                }


                // ------------------------------------------------
                // 8.4. Spiral geometry
                // ------------------------------------------------

                val radii = (0..29).map { index ->
                    minDimension * (0.16f + index * 0.045f)
                }

                val rotationRadians = rotation * PI.toFloat() / 180f


                // ------------------------------------------------
                // 8.5. Apply overall spiral rotation
                // ------------------------------------------------

                nativeCanvas.save()

                nativeCanvas.rotate(
                    rotation,
                    centerX,
                    centerY
                )

                var digitIndex = 0


                // =================================================
                // 9. DRAW SPIRAL RINGS
                // =================================================

                radii.forEachIndexed { ringIndex, radius ->

                    // Number of characters on the current ring
                    val circumference =
                        2f * PI.toFloat() * radius

                    val count = (
                            circumference / (paint.textSize * 0.78f)
                            ).toInt().coerceAtLeast(1)

                    // Offset between spiral rings
                    val spiralOffset = ringIndex * 0.24f


                    // ------------------------------------------------
                    // 9.1. Draw characters along the ring
                    // ------------------------------------------------

                    for (i in 0 until count) {

                        // Character angle
                        val angle =
                            (2f * PI.toFloat() * i / count) -
                                    PI.toFloat() / 2f +
                                    spiralOffset

                        // Character position
                        val x = centerX + radius * cos(angle)
                        val y = centerY + radius * sin(angle)


                        // ------------------------------------------------
                        // 9.2. Select character
                        // ------------------------------------------------

                        val character = when (digitIndex) {
                            0 -> "-"
                            1 -> " "
                            2 -> digits[0].toString()
                            3 -> "."
                            else -> {
                                val digitPosition =
                                    (digitIndex - 3) % digits.length

                                digits[digitPosition].toString()
                            }
                        }


                        // ------------------------------------------------
                        // 9.3. Character orientation
                        // ------------------------------------------------

                        val tangent =
                            angle * 180f / PI.toFloat() + 90f


                        // ------------------------------------------------
                        // 9.4. Calculate vertical fade
                        // ------------------------------------------------

                        val screenY =
                            centerY +
                                    (x - centerX) * sin(rotationRadians) +
                                    (y - centerY) * cos(rotationRadians)

                        val verticalAlpha = when {
                            screenY < fadeDistance -> {
                                (screenY / fadeDistance)
                                    .coerceIn(0f, 1f)
                                    .pow(2.5f)
                            }

                            screenY > size.height - fadeDistance -> {
                                ((size.height - screenY) / fadeDistance)
                                    .coerceIn(0f, 1f)
                                    .pow(2.5f)
                            }

                            else -> 1f
                        }

                        paint.alpha = (
                                baseAlpha * verticalAlpha
                                ).roundToInt().coerceIn(0, 255)


                        // ------------------------------------------------
                        // 9.5. Rotate and draw character
                        // ------------------------------------------------

                        nativeCanvas.save()

                        nativeCanvas.rotate(
                            tangent,
                            x,
                            y
                        )

                        val characterX = if (digitIndex == 0) {
                            x + paint.textSize * 0.99f
                        } else {
                            x
                        }

                        nativeCanvas.drawText(
                            character,
                            characterX,
                            y,
                            paint
                        )

                        nativeCanvas.restore()

                        digitIndex++
                    }
                }


                // ------------------------------------------------
                // 9.6. Restore canvas state
                // ------------------------------------------------

                nativeCanvas.restore()
                paint.alpha = baseAlpha
            }
        }


        // ========================================================
        // 10. STATIC INFINITY SYMBOL
        // ========================================================

        Text(
            text = "∞",
            color = Color(0xFFE50914),
            fontSize = 27.sp,
            fontWeight = FontWeight.Light,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 35.dp)
                .graphicsLayer {
                    scaleX = 1.8f
                }
        )


        // ========================================================
        // 11. π BUTTON
        // ========================================================

        // Only this symbol toggles the blocker
        Text(
            text = "π",
            color = Color(0xFFE50914),
            fontSize = 39.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier
                .align(Alignment.Center)
                .clickable {
                    onToggle()
                }
        )
    }
}

