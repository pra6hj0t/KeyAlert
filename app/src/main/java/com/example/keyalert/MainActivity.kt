package com.example.keyalert

import android.Manifest
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import com.example.keyalert.ui.theme.KeyAlertTheme

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {

        super.onCreate(savedInstanceState)

        requestPermissions()

        // DND Access
        val notificationManager =
            getSystemService(Context.NOTIFICATION_SERVICE)
                    as NotificationManager

        if (
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.M &&
            !notificationManager.isNotificationPolicyAccessGranted
        ) {

            val intent =
                Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS)

            startActivity(intent)
        }

        enableEdgeToEdge()

        setContent {

            KeyAlertTheme {

                SentinelApp()
            }
        }
    }

    private fun requestPermissions() {

        val permissions = mutableListOf(
            Manifest.permission.RECEIVE_SMS,
            Manifest.permission.READ_SMS,
            Manifest.permission.CAMERA,
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.ACCESS_COARSE_LOCATION,
            Manifest.permission.SEND_SMS
        )

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {

            permissions.add(
                Manifest.permission.POST_NOTIFICATIONS
            )
        }

        val missingPermissions = permissions.filter {

            ContextCompat.checkSelfPermission(
                this,
                it
            ) != PackageManager.PERMISSION_GRANTED
        }

        if (missingPermissions.isNotEmpty()) {

            ActivityCompat.requestPermissions(
                this,
                missingPermissions.toTypedArray(),
                100
            )
        }
    }
}

@Composable
fun SentinelApp() {

    val context = LocalContext.current

    var protectionEnabled by remember {
        mutableStateOf(true)
    }

    var statusText by remember {
        mutableStateOf("Protection Active")
    }

    // Glow Animation
    val infiniteTransition =
        rememberInfiniteTransition(label = "")

    val glow by infiniteTransition.animateFloat(
        initialValue = 0.6f,
        targetValue = 1f,

        animationSpec = infiniteRepeatable(
            animation = tween(1000),
            repeatMode = RepeatMode.Reverse
        ),

        label = ""
    )

    Box(
        modifier = Modifier
            .fillMaxSize()

            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF0F172A),
                        Color(0xFF1E293B),
                        Color(0xFF111827)
                    )
                )
            )
    ) {

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),

            verticalArrangement = Arrangement.Center,

            horizontalAlignment = Alignment.CenterHorizontally
        ) {

            // 🛡 Animated Shield
            Text(
                text = "🛡",

                fontSize = 90.sp,

                modifier = Modifier.alpha(glow)
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Title
            Text(
                text = "SENTINEL",

                color = Color.White,

                fontSize = 34.sp,

                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(8.dp))

            // Subtitle
            Text(
                text = "Mobile Anti-Theft Security",

                color = Color.LightGray,

                fontSize = 16.sp
            )

            Spacer(modifier = Modifier.height(30.dp))

            // Status Card
            Card(
                modifier = Modifier.fillMaxWidth(),

                colors = CardDefaults.cardColors(
                    containerColor = Color(0xFF1E293B)
                )
            ) {

                Column(
                    modifier = Modifier.padding(20.dp),

                    horizontalAlignment =
                        Alignment.CenterHorizontally
                ) {

                    Text(
                        text =
                            if (protectionEnabled)
                                "🟢 $statusText"
                            else
                                "🔴 Protection Disabled",

                        color = Color.White,

                        fontSize = 20.sp,

                        fontWeight = FontWeight.Bold
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    Text(
                        text =
                            "Waiting for Secret SMS Command",

                        color = Color.LightGray
                    )
                }
            }

            Spacer(modifier = Modifier.height(30.dp))

            // 🔴 TEST BUTTON
            Button(

                onClick = {

                    protectionEnabled = true

                    statusText = "Testing Alarm..."

                    val intent =
                        Intent(
                            context,
                            AlarmService::class.java
                        ).apply {

                            action = "START_ALARM"
                        }

                    if (
                        Build.VERSION.SDK_INT >=
                        Build.VERSION_CODES.O
                    ) {

                        context.startForegroundService(intent)

                    } else {

                        context.startService(intent)
                    }
                },

                modifier = Modifier
                    .fillMaxWidth()
                    .height(55.dp),

                shape = RoundedCornerShape(14.dp),

                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFFDC2626)
                )
            ) {

                Text(
                    text = "TEST SIREN",

                    fontSize = 18.sp
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // 🔵 STOP BUTTON
            Button(

                onClick = {

                    protectionEnabled = false

                    statusText = "Protection Disabled"

                    val intent =
                        Intent(
                            context,
                            AlarmService::class.java
                        ).apply {

                            action = "STOP_ALARM"
                        }

                    context.startService(intent)
                },

                modifier = Modifier
                    .fillMaxWidth()
                    .height(55.dp),

                shape = RoundedCornerShape(14.dp),

                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFF2563EB)
                )
            ) {

                Text(
                    text = "STOP ALARM",

                    fontSize = 18.sp
                )
            }

            Spacer(modifier = Modifier.height(30.dp))

            // Secret Commands Card
//            Card(
//                modifier = Modifier.fillMaxWidth(),
//
//                colors = CardDefaults.cardColors(
//                    containerColor = Color(0xFF1E293B)
//                )
//            ) {
//
//                Column(
//                    modifier = Modifier.padding(20.dp)
//                ) {
//
//                    Text(
//                        text = "Secret Commands",
//
//                        color = Color.White,
//
//                        fontWeight = FontWeight.Bold,
//
//                        fontSize = 20.sp
//                    )
//
//                    Spacer(modifier = Modifier.height(14.dp))
//
//                    Text(
//                        text = "LOST123  →  Start Alarm",
//
//                        color = Color.LightGray
//                    )
//
//                    Spacer(modifier = Modifier.height(8.dp))
//
//                    Text(
//                        text = "STOP123  →  Stop Alarm",
//
//                        color = Color.LightGray
//                    )
//                }
//            }

            Spacer(modifier = Modifier.height(30.dp))

            // Footer
            Text(
                text = "Developed by Prabhjot Singh",

                color = Color.Gray,

                fontSize = 13.sp
            )
        }
    }
}