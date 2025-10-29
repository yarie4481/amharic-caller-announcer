package com.example.caller_announcer

import android.Manifest
import android.content.ContentResolver
import android.content.Intent
import android.content.pm.PackageManager
import android.database.Cursor
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.ContactsContract
import android.speech.tts.TextToSpeech
import android.telephony.PhoneStateListener
import android.telephony.TelephonyManager
import android.util.Log
import androidx.annotation.RequiresApi
import androidx.core.app.ActivityCompat
import io.flutter.embedding.android.FlutterActivity
import io.flutter.embedding.engine.FlutterEngine
import io.flutter.plugin.common.MethodChannel
import java.util.*

class MainActivity : FlutterActivity() {
    private lateinit var tts: TextToSpeech
    private var telephonyManager: TelephonyManager? = null
    private var isTtsReady = false
    private val CHANNEL = "caller_announcer"
    private val TAG = "CallerAnnouncer"
    private val handler = Handler(Looper.getMainLooper())

    @RequiresApi(Build.VERSION_CODES.M)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        initTTS()
        requestPermissions()
    }

    override fun configureFlutterEngine(flutterEngine: FlutterEngine) {
        super.configureFlutterEngine(flutterEngine)

        MethodChannel(flutterEngine.dartExecutor.binaryMessenger, CHANNEL)
            .setMethodCallHandler { call, result ->
                when (call.method) {
                    "announceCaller" -> {
                        val number = call.argument<String>("number")
                        if (!number.isNullOrEmpty()) {
                            speakCaller(number)
                            result.success("Announced $number")
                        } else {
                            result.error("INVALID", "No number provided", null)
                        }
                    }
                    "checkTTS" -> {
                        result.success(isTtsReady)
                    }
                    else -> result.notImplemented()
                }
            }
    }

    private fun initTTS() {
        tts = TextToSpeech(this) { status ->
            if (status == TextToSpeech.SUCCESS) {
                // First try to set Amharic language
                var result = tts.setLanguage(Locale("am", "ET"))
                
                if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
                    Log.w(TAG, "Amharic not available, checking for Amharic TTS data...")
                    
                    // Try to install Amharic language data
                    val intent = Intent(TextToSpeech.Engine.ACTION_INSTALL_TTS_DATA)
                    intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK
                    startActivity(intent)
                    
                    // Fallback to English but keep trying Amharic
                    result = tts.setLanguage(Locale.US)
                    Log.w(TAG, "Using English as fallback")
                }
                
                if (result >= TextToSpeech.LANG_AVAILABLE) {
                    isTtsReady = true
                    tts.setPitch(1.0f)
                    tts.setSpeechRate(0.8f) // Slower rate for better understanding
                    Log.d(TAG, "TTS initialized successfully")
                    
                    // Test Amharic pronunciation
                    testAmharicPronunciation()
                } else {
                    Log.e(TAG, "TTS language not available")
                }
            } else {
                Log.e(TAG, "TTS initialization failed")
            }
        }
    }

    private fun testAmharicPronunciation() {
        handler.postDelayed({
            if (isTtsReady) {
                val testText = "የደወለው ቁጥር አንድ ሁለት ሶስት ነው"
                tts.speak(testText, TextToSpeech.QUEUE_FLUSH, null, null)
                Log.d(TAG, "Testing Amharic pronunciation: $testText")
            }
        }, 2000)
    }

    @RequiresApi(Build.VERSION_CODES.M)
    private fun requestPermissions() {
        val permissions = mutableListOf(
            Manifest.permission.READ_PHONE_STATE,
            Manifest.permission.READ_CONTACTS
        )

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            permissions.add(Manifest.permission.READ_CALL_LOG)
        }

        val notGranted = permissions.filter {
            ActivityCompat.checkSelfPermission(this, it) != PackageManager.PERMISSION_GRANTED
        }

        if (notGranted.isNotEmpty()) {
            ActivityCompat.requestPermissions(this, notGranted.toTypedArray(), 101)
            Log.d(TAG, "Requesting permissions: $notGranted")
        } else {
            Log.d(TAG, "All permissions granted")
            startCallListener()
        }
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        
        if (requestCode == 101) {
            val allGranted = grantResults.all { it == PackageManager.PERMISSION_GRANTED }
            
            if (allGranted) {
                Log.d(TAG, "All permissions granted")
                startCallListener()
            } else {
                Log.e(TAG, "Some permissions denied")
                speakCaller("የስልክ ፈቃድ አልተሰጠም")
            }
        }
    }

    private fun startCallListener() {
        try {
            telephonyManager = getSystemService(TELEPHONY_SERVICE) as TelephonyManager
            
            telephonyManager?.listen(object : PhoneStateListener() {
                override fun onCallStateChanged(state: Int, incomingNumber: String?) {
                    handleCallState(state, incomingNumber)
                }
            }, PhoneStateListener.LISTEN_CALL_STATE)
            
            Log.d(TAG, "Call listener started successfully")
        } catch (e: SecurityException) {
            Log.e(TAG, "Security exception: ${e.message}")
            speakCaller("የስልክ መዳሰሻ ፈቃድ አልተሰጠም")
        } catch (e: Exception) {
            Log.e(TAG, "Error starting call listener: ${e.message}")
        }
    }

    private fun handleCallState(state: Int, incomingNumber: String?) {
        Log.d(TAG, "Call state: $state, Number: $incomingNumber")
        
        when (state) {
            TelephonyManager.CALL_STATE_RINGING -> {
                Log.d(TAG, "Phone is ringing")
                
                if (!incomingNumber.isNullOrEmpty()) {
                    Log.d(TAG, "Incoming number: $incomingNumber")
                    val contactName = getContactName(incomingNumber)
                    Log.d(TAG, "Contact name: $contactName")
                    
                    if (contactName != null) {
                        // If we have contact name, speak it directly
                        speakWithDelay("የደወለው $contactName ነው", 0)
                    } else {
                        // If no contact name, speak the number with proper pronunciation
                        speakPhoneNumberWithDelay(incomingNumber)
                    }
                } else {
                    Log.d(TAG, "No incoming number detected")
                    speakWithDelay("የማይታወቅ ቁጥር", 0)
                }
            }
            TelephonyManager.CALL_STATE_OFFHOOK -> {
                Log.d(TAG, "Call answered")
            }
            TelephonyManager.CALL_STATE_IDLE -> {
                Log.d(TAG, "Call ended")
            }
        }
    }

    private fun speakPhoneNumberWithDelay(phoneNumber: String) {
        // First announce that a number is calling
        speakWithDelay("የደወለው ቁጥር", 0)
        
        // Format the number for Ethiopian numbers
        val formattedNumber = formatPhoneNumberForSpeech(phoneNumber)
        
        // Speak each digit with delay
        var delayMillis = 1500L // Start after the initial announcement
        
        for (digit in formattedNumber) {
            if (digit.isDigit() || digit == '+') {
                val digitText = convertDigitToAmharic(digit)
                speakWithDelay(digitText, delayMillis)
                delayMillis += 800L // 800ms delay between digits
            }
        }
        
        // Final word after all digits
        speakWithDelay("ነው", delayMillis + 500)
    }

    private fun convertDigitToAmharic(digit: Char): String {
        return when (digit) {
            '0' -> "ዜሮ"
            '1' -> "አንድ"
            '2' -> "ሁለት"
            '3' -> "ሶስት"
            '4' -> "አራት"
            '5' -> "አምስት"
            '6' -> "ስድስት"
            '7' -> "ሰባት"
            '8' -> "ስምንት"
            '9' -> "ዘጠኝ"
            '+' -> "ፕላስ"
            else -> digit.toString()
        }
    }

    private fun formatPhoneNumberForSpeech(phoneNumber: String): String {
        return try {
            var formatted = phoneNumber
            
            // Handle Ethiopian numbers: +251 XXX XXX XXX
            if (phoneNumber.startsWith("+251") && phoneNumber.length >= 12) {
                val rest = phoneNumber.substring(4) // Remove +251
                if (rest.length == 9) {
                    // Format as XXX XXX XXX
                    formatted = "+251 ${rest.substring(0, 3)} ${rest.substring(3, 6)} ${rest.substring(6)}"
                }
            }
            // Handle local Ethiopian numbers: 09 XX XX XX XX
            else if (phoneNumber.startsWith("09") && phoneNumber.length == 10) {
                formatted = "${phoneNumber.substring(0, 2)} ${phoneNumber.substring(2, 4)} ${phoneNumber.substring(4, 6)} ${phoneNumber.substring(6, 8)} ${phoneNumber.substring(8)}"
            }
            
            formatted
        } catch (e: Exception) {
            phoneNumber
        }
    }

    private fun speakWithDelay(text: String, delayMillis: Long) {
        handler.postDelayed({
            if (isTtsReady) {
                try {
                    tts.speak(text, TextToSpeech.QUEUE_ADD, null, null)
                    Log.d(TAG, "Speaking: $text after $delayMillis ms")
                } catch (e: Exception) {
                    Log.e(TAG, "Error speaking: ${e.message}")
                }
            }
        }, delayMillis)
    }

    private fun speakCaller(numberOrName: String) {
        if (!isTtsReady) {
            Log.e(TAG, "TTS not ready")
            return
        }

        if (numberOrName.matches(Regex("\\+?[0-9\\s]+"))) {
            // It's a phone number - use the new delayed pronunciation
            speakPhoneNumberWithDelay(numberOrName)
        } else {
            // It's a contact name
            speakWithDelay("የደወለው $numberOrName ነው", 0)
        }
    }

    private fun getContactName(phoneNumber: String): String? {
        return try {
            val resolver: ContentResolver = contentResolver
            val uri = ContactsContract.CommonDataKinds.Phone.CONTENT_URI
            val projection = arrayOf(
                ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME
            )

            val cleanNumber = phoneNumber.replace("[^0-9+]".toRegex(), "")

            val cursor: Cursor? = resolver.query(
                uri,
                projection,
                "${ContactsContract.CommonDataKinds.Phone.NUMBER} = ? OR ${ContactsContract.CommonDataKinds.Phone.NUMBER} LIKE ? OR ${ContactsContract.CommonDataKinds.Phone.NUMBER} LIKE ?",
                arrayOf(cleanNumber, "%$cleanNumber", cleanNumber.replace("+251", "0")),
                null
            )

            var name: String? = null
            cursor?.use {
                if (it.moveToFirst()) {
                    name = it.getString(it.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME))
                    Log.d(TAG, "Found contact: $name for number: $phoneNumber")
                }
            }
            name
        } catch (e: Exception) {
            Log.e(TAG, "Error getting contact name: ${e.message}")
            null
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        try {
            handler.removeCallbacksAndMessages(null)
            if (::tts.isInitialized) {
                tts.stop()
                tts.shutdown()
            }
            telephonyManager?.listen(null, PhoneStateListener.LISTEN_NONE)
            Log.d(TAG, "Call announcer stopped")
        } catch (e: Exception) {
            Log.e(TAG, "Error in onDestroy: ${e.message}")
        }
    }

    override fun onResume() {
        super.onResume()
        if (!::tts.isInitialized || !isTtsReady) {
            initTTS()
        }
    }
}