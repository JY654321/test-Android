package com.example.ffexec

import android.content.Context
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                SmokeTestScreen()
            }
        }
    }
}

@Composable
fun SmokeTestScreen() {
    var logText by remember { mutableStateOf("点按钮开始测试") }
    var running by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    Column(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("FFmpeg .so smoke test", style = MaterialTheme.typography.titleMedium)
        Button(
            enabled = !running,
            onClick = {
                running = true
                logText = "运行中..."
                scope.launch {
                    val result = withContext(Dispatchers.IO) {
                        runSmokeTest(context.applicationContext)
                    }
                    logText = result
                    running = false
                }
            }
        ) {
            Text(if (running) "运行中" else "运行 -version 测试")
        }
        Text(logText, style = MaterialTheme.typography.bodySmall)
    }
}

private fun runSmokeTest(context: Context): String {
    val sb = StringBuilder()
    try {
        val src = File(context.applicationInfo.nativeLibraryDir, "libffmpeg_exec.so")
        val srcInfo = "src exists=${src.exists()} canExec=${src.canExecute()} path=${src.absolutePath}"
        sb.appendLine(srcInfo)
        Log.d("FF", srcInfo)

        if (!src.exists()) {
            return sb.toString()
        }

        val dst = File(context.filesDir, "ffmpeg_exec")
        if (!dst.exists() || dst.length() != src.length()) {
            src.inputStream().use { input ->
                dst.outputStream().use { output ->
                    input.copyTo(output)
                }
            }
        }
        dst.setExecutable(true)
        val dstInfo = "dst exists=${dst.exists()} canExec=${dst.canExecute()} path=${dst.absolutePath}"
        sb.appendLine(dstInfo)
        Log.d("FF", dstInfo)

        val process = ProcessBuilder(dst.absolutePath, "-version")
            .redirectErrorStream(true)
            .start()

        val output = process.inputStream.bufferedReader().use { it.readText() }
        val exit = process.waitFor()

        sb.appendLine("exit=$exit")
        sb.appendLine(output.take(2000))
        Log.d("FF_OUT", output)
        Log.d("FF", "exit=$exit")
    } catch (e: Exception) {
        sb.appendLine("ERROR: ${e.message}")
        Log.e("FF", "ERROR", e)
    }
    return sb.toString()
}
