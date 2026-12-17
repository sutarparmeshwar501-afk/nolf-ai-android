package in.nolf.ai

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import java.util.Locale

class MainActivity : ComponentActivity() {

    private var speechRecognizer: SpeechRecognizer? = null
    private var listening by mutableStateOf(false)
    private var transcript by mutableStateOf("")
    private var status by mutableStateOf("Ready when you are")

    private val microphonePermission =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (granted) startVoiceRecognition()
            else status = "Microphone permission is required for voice input"
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            NolfHome(
                listening = listening,
                transcript = transcript,
                status = status,
                onMicClick = ::requestVoiceInput
            )
        }
    }

    private fun requestVoiceInput() {
        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            status = "Speech recognition is not available on this device"
            return
        }

        val granted = ContextCompat.checkSelfPermission(
            this, Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED

        if (granted) startVoiceRecognition()
        else microphonePermission.launch(Manifest.permission.RECORD_AUDIO)
    }

    private fun startVoiceRecognition() {
        speechRecognizer?.destroy()
        speechRecognizer = SpeechRecognizer.createSpeechRecognizer(this)

        speechRecognizer?.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {
                listening = true
                status = "Listening..."
            }

            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}

            override fun onEndOfSpeech() {
                listening = false
                status = "Processing..."
            }

            override fun onError(error: Int) {
                listening = false
                status = "Could not recognize speech. Try again."
            }

            override fun onResults(results: Bundle?) {
                listening = false
                val spoken = results
                    ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    ?.firstOrNull()
                    .orEmpty()

                transcript = spoken
                if (spoken.isNotBlank()) handleVoiceCommand(spoken)
                else status = "No speech detected"
            }

            override fun onPartialResults(partialResults: Bundle?) {}
            override fun onEvent(eventType: Int, params: Bundle?) {}
        })

        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(
                RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
            )
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "en-IN")
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
        }

        speechRecognizer?.startListening(intent)
    }

    private fun handleVoiceCommand(spoken: String) {
        val normalized = spoken.lowercase(Locale.ROOT).trim()
        val target = normalized
            .replace(Regex("\\b(open|launch|start|kholo|khol|chalao|chalu karo)\\b"), "")
            .replace(Regex("\\b(app|application)\\b"), "")
            .trim()

        val launcherIntent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }

        val apps = packageManager.queryIntentActivities(launcherIntent, 0)
        val match = apps.firstOrNull { info ->
            val label = info.loadLabel(packageManager).toString()
                .lowercase(Locale.ROOT)
            target.isNotBlank() && (
                label == target ||
                label.contains(target) ||
                target.contains(label)
            )
        }

        if (match != null) {
            val launch = packageManager.getLaunchIntentForPackage(
                match.activityInfo.packageName
            )
            if (launch != null) {
                status = "Opening ${match.loadLabel(packageManager)}"
                startActivity(launch)
                return
            }
        }

        status = "I heard you, but this action is not supported yet"
    }

    override fun onDestroy() {
        speechRecognizer?.destroy()
        speechRecognizer = null
        super.onDestroy()
    }
}

@Composable
private fun NolfHome(
    listening: Boolean,
    transcript: String,
    status: String,
    onMicClick: () -> Unit
) {
    MaterialTheme(
        colorScheme = lightColorScheme(
            primary = Color(0xFF171717),
            background = Color(0xFFF8F8F8),
            surface = Color.White
        )
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 24.dp, vertical = 28.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("NOLF", fontSize = 23.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.width(8.dp))
                    Text("AI", fontSize = 14.sp, color = Color.Gray)
                    Spacer(Modifier.weight(1f))
                    Text("VOICE AGENT", fontSize = 11.sp, color = Color.Gray)
                }

                Spacer(Modifier.weight(1f))

                Text(
                    "What can I help you with?",
                    fontSize = 25.sp,
                    fontWeight = FontWeight.SemiBold
                )

                Spacer(Modifier.height(12.dp))

                Text(
                    "Speak naturally. I'll understand your task.",
                    color = Color.Gray,
                    fontSize = 14.sp
                )

                Spacer(Modifier.height(44.dp))

                Surface(
                    modifier = Modifier.size(104.dp),
                    shape = CircleShape,
                    color = if (listening) Color(0xFFE8E8E8) else Color(0xFF171717),
                    onClick = onMicClick
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            if (listening) "■" else "●",
                            color = if (listening) Color.Black else Color.White,
                            fontSize = 30.sp
                        )
                    }
                }

                Spacer(Modifier.height(18.dp))

                Text(
                    if (listening) "Listening" else "Tap to speak",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium
                )

                Spacer(Modifier.height(32.dp))

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = Color.White
                ) {
                    Column(Modifier.padding(18.dp)) {
                        Text("STATUS", fontSize = 10.sp, color = Color.Gray)
                        Spacer(Modifier.height(8.dp))
                        Text(status, fontSize = 14.sp)

                        if (transcript.isNotBlank()) {
                            Spacer(Modifier.height(16.dp))
                            Text("HEARD", fontSize = 10.sp, color = Color.Gray)
                            Spacer(Modifier.height(6.dp))
                            Text(transcript, fontSize = 15.sp)
                        }
                    }
                }

                Spacer(Modifier.weight(1f))

                Text(
                    "Nolf AI • Early development build",
                    color = Color.Gray,
                    fontSize = 11.sp
                )
            }
        }
    }
}
