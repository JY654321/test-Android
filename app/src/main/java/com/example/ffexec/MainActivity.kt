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
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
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
        val exe = File(context.applicationInfo.nativeLibraryDir, "libffmpeg_exec.so")

        val info = "exe exists=${exe.exists()} canExec=${exe.canExecute()} path=${exe.absolutePath}"
        sb.appendLine(info)
        Log.d("FF", info)

        if (!exe.exists()) {
            return sb.toString()
        }

        val process = ProcessBuilder(exe.absolutePath, "-version")
            .redirectErrorStream(true)
            .start()

        val output = process.inputStream.bufferedReader().use { it.readText() }
        val exit = process.waitFor()

        sb.appendLine("exit=$exit")
        sb.appendLine(output.take(3000))

        Log.d("FF", "exit=$exit")
        Log.d("FF_OUT", output)
    } catch (e: Exception) {
        val err = "ERROR: ${e.message}"
        sb.appendLine(err)
        Log.e("FF", err, e)
    }
    return sb.toString()
}
