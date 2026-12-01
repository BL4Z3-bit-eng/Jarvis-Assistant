package com.example.jarvisassistant

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.provider.Settings
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import java.util.Locale

class MainActivity : AppCompatActivity(), TextToSpeech.OnInitListener {

    private lateinit var speechRecognizer: SpeechRecognizer
    private lateinit var tts: TextToSpeech
    private lateinit var statusText: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        statusText = findViewById(R.id.statusText)
        val btnListen: Button = findViewById(R.id.btnListen)
        val btnEnableService: Button = findViewById(R.id.btnEnableService)

        tts = TextToSpeech(this, this)
        checkAudioPermission()
        setupSpeechRecognizer()

        // Accessibility Service চালু করার বাটন
        btnEnableService.setOnClickListener {
            startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
            Toast.makeText(this, "তালিকা থেকে JARVIS AI চালু করুন", Toast.LENGTH_LONG).show()
        }

        // ভয়েস কমান্ড শোনার বাটন
        btnListen.setOnClickListener {
            startListening()
        }
    }

    private fun setupSpeechRecognizer() {
        speechRecognizer = SpeechRecognizer.createSpeechRecognizer(this)
        speechRecognizer.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {
                statusText.text = "জার্ভিস শুনছে..."
            }

            override fun onResults(results: Bundle?) {
                val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                if (!matches.isNullOrEmpty()) {
                    val command = matches[0].lowercase(Locale.getDefault())
                    statusText.text = "আপনি বলেছেন: $command"
                    processVoiceCommand(command)
                }
            }

            override fun onError(error: Int) {
                statusText.text = "আবার চেষ্টা করুন..."
            }

            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() {}
            override fun onPartialResults(partialResults: Bundle?) {}
            override fun onEvent(eventType: Int, params: Bundle?) {}
        })
    }

    private fun processVoiceCommand(command: String) {
        // উদাহরণ কমান্ড: "jarvis open instagram and message to debtanu hi"
        if (command.contains("instagram") && command.contains("message to")) {
            try {
                // কমান্ড থেকে নাম এবং মেসেজ আলাদা করা
                val afterMessageTo = command.substringAfter("message to").trim()
                val words = afterMessageTo.split(" ")
                
                val recipient = words[0] // যেমন: "debtanu"
                val message = words.drop(1).joinToString(" ") // যেমন: "hi"

                speak("ঠিক আছে, ইনস্টাগ্রাম খুলে $recipient-কে $message পাঠাচ্ছি।")

                // অটোমেশন সার্ভিসে ডেটা পাঠানো
                JarvisAccessibilityService.targetApp = "instagram"
                JarvisAccessibilityService.targetPerson = recipient
                JarvisAccessibilityService.messageToSend = message
                JarvisAccessibilityService.isTaskPending = true

                // ইনস্টাগ্রাম অ্যাপ ওপেন করা
                val launchIntent = packageManager.getLaunchIntentForPackage("com.instagram.android")
                if (launchIntent != null) {
                    startActivity(launchIntent)
                } else {
                    speak("আপনার ফোনে ইনস্টাগ্রাম ইনস্টল করা নেই।")
                }

            } catch (e: Exception) {
                speak("কমান্ডটি বুঝতে পারিনি, অনুগ্রহ করে আবার বলুন।")
            }
        } else if (command.contains("open")) {
            // সাধারণ যেকোনো অ্যাপ ওপেন করার কমান্ড
            val appName = command.substringAfter("open").trim()
            speak("$appName ওপেন করা হচ্ছে")
            openAppByName(appName)
        }
    }

    private fun openAppByName(appName: String) {
        val pm = packageManager
        val packages = pm.getInstalledApplications(PackageManager.GET_META_DATA)
        for (packageInfo in packages) {
            val label = pm.getApplicationLabel(packageInfo).toString().lowercase()
            if (label.contains(appName)) {
                val intent = pm.getLaunchIntentForPackage(packageInfo.packageName)
                if (intent != null) {
                    startActivity(intent)
                    return
                }
            }
        }
        speak("$appName অ্যাপটি খুঁজে পাওয়া যায়নি।")
    }

    private fun startListening() {
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "en-IN") // ইংরেজি ও ভারতীয় উচ্চারণের জন্য
        }
        speechRecognizer.startListening(intent)
    }

    private fun speak(text: String) {
        tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, null)
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            tts.language = Locale("bn", "IN") // বাংলা ভয়েস রিপ্লাইয়ের জন্য
        }
    }

    private fun checkAudioPermission() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.RECORD_AUDIO), 1)
        }
    }
}
