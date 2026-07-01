package com.example.keyalert

import android.annotation.SuppressLint
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.location.Location
import android.os.Build
import android.provider.Telephony
import android.telephony.SmsManager
import com.google.android.gms.location.LocationServices

class SmsReceiver : BroadcastReceiver() {

    private val trustedNumber = "+917814570407"

    private val startCommand = "LOST"

    private val stopCommand = "STOP"

    private val locationCommand = "LOCATION"

    override fun onReceive(
        context: Context,
        intent: Intent
    ) {

        if (
            intent.action ==
            Telephony.Sms.Intents.SMS_RECEIVED_ACTION
        ) {

            val messages =
                Telephony.Sms.Intents
                    .getMessagesFromIntent(intent)

            for (sms in messages) {

                val messageBody =
                    sms.messageBody ?: ""

                val sender =
                    sms.originatingAddress ?: ""

                // START ALARM
                if (
                    sender.contains(trustedNumber) &&
                    messageBody.equals(
                        startCommand,
                        ignoreCase = true
                    )
                ) {

                    val serviceIntent =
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

                        context.startForegroundService(
                            serviceIntent
                        )

                    } else {

                        context.startService(
                            serviceIntent
                        )
                    }
                }

                // STOP ALARM
                else if (
                    sender.contains(trustedNumber) &&
                    messageBody.equals(
                        stopCommand,
                        ignoreCase = true
                    )
                ) {

                    val serviceIntent =
                        Intent(
                            context,
                            AlarmService::class.java
                        ).apply {

                            action = "STOP_ALARM"
                        }

                    context.startService(serviceIntent)
                }

                // LOCATION FEATURE
                else if (
                    sender.contains(trustedNumber) &&
                    messageBody.equals(
                        locationCommand,
                        ignoreCase = true
                    )
                ) {

                    sendLocation(
                        context,
                        sender
                    )
                }
            }
        }
    }

    @SuppressLint("MissingPermission")
    private fun sendLocation(
        context: Context,
        sender: String
    ) {

        val fusedLocationClient =
            LocationServices
                .getFusedLocationProviderClient(context)

        fusedLocationClient
            .lastLocation
            .addOnSuccessListener { location: Location? ->

                if (location != null) {

                    val latitude =
                        location.latitude

                    val longitude =
                        location.longitude

                    val mapsLink =
                        "https://maps.google.com/?q=$latitude,$longitude"

                    val message =
                        "📍 Device Location:\n$mapsLink"

                    SmsManager
                        .getDefault()
                        .sendTextMessage(
                            sender,
                            null,
                            message,
                            null,
                            null
                        )
                }
            }
    }
}