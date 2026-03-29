package com.example.aishieldforher

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import okhttp3.*
import org.json.JSONObject
import java.io.IOException
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody
import android.telephony.SmsManager
import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.ActivityCompat




class MainActivity : ComponentActivity() {

    val client = OkHttpClient()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        ActivityCompat.requestPermissions(
            this,
            arrayOf(Manifest.permission.SEND_SMS),
            1
        )
        setContent {
            AIShieldApp()
        }

    }

    fun sendTextToServer(text: String, callback: (Double) -> Unit) {
        val json = JSONObject()
        json.put("text", text)

        val mediaType = "application/json".toMediaType()
        val body = json.toString().toRequestBody(mediaType)

        val request = Request.Builder()
            .url("http://192.168.0.112:5000/predict")
            .post(body)
            .build()

        client.newCall(request).enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) {
                println("ERROR: " + e.message)
                e.printStackTrace()
            }

            override fun onResponse(call: Call, response: Response) {
                val responseData = response.body?.string() ?: ""
                try {
                    val jsonObject = JSONObject(responseData)
                    val threatScore = jsonObject.getDouble("threat_score")
                    callback(threatScore)
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }
        })
    }

    fun sendSMS(message: String) {
        val phoneNumber = "6281631076"   // emergency number
        try {
            val smsManager: SmsManager = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                // Modern way for Android 12 (API 31) and above
                this.getSystemService(SmsManager::class.java)
            } else {
                // Legacy way for older versions
                @Suppress("DEPRECATION")
                SmsManager.getDefault()
            }
            smsManager.sendTextMessage(phoneNumber, null, message, null, null)
        } catch (e: Exception) {
            e.printStackTrace()
            // You might want to show a Toast here if it fails
        }
    }

    @Composable
    fun AIShieldApp() {
        var status by remember { mutableStateOf("SAFE") }
        var threatScore by remember { mutableStateOf(0.0) }

        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {

            Text(text = "Status: $status", fontSize = 28.sp)
            Text(text = "Threat Score: $threatScore")

            Spacer(modifier = Modifier.height(20.dp))

            Button(onClick = {
                sendTextToServer("hello") { score ->
                    runOnUiThread {
                        threatScore = score
                        if (score > 0.6)
                        {status = "DANGER"
                            sendSMS("Emergency! I am in danger. Please help.")
                            }
                        else
                            status = "SAFE"
                    }
                }
            }) {
                Text("Check Threat")
            }

            if (status == "DANGER") {
                Spacer(modifier = Modifier.height(20.dp))
                Text(
                    "⚠ EMERGENCY ALERT ⚠",
                    fontSize = 24.sp,
                    color = androidx.compose.ui.graphics.Color.Red
                )
            }
        }
    }
    }