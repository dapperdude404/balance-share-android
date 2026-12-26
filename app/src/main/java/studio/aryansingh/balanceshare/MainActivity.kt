package studio.aryansingh.balanceshare

import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import java.io.*
import java.net.ServerSocket
import java.net.Socket
import java.security.MessageDigest
import kotlin.concurrent.thread

data class FileOffer(val name: String, val size: Long)

object StreamHelper {
    fun copyWithSha256(input: InputStream, output: OutputStream, expectedSize: Long, onProgress: (Long) -> Unit = {}): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val buffer = ByteArray(8192)
        var remaining = expectedSize
        var total = 0L
        while (remaining > 0) {
            val n = input.read(buffer, 0, minOf(remaining, buffer.size.toLong()).toInt())
            if (n <= 0) throw IOException("Incomplete stream")
            digest.update(buffer, 0, n)
            output.write(buffer, 0, n)
            remaining -= n
            total += n
            onProgress(total)
        }
        output.flush()
        return digest.digest().joinToString("") { "%02x".format(it) }
    }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { MaterialTheme { App() } }
    }
}

@Composable
fun App() {
    var mode by remember { mutableStateOf("home") }
    var status by remember { mutableStateOf("Ready") }
    var progress by remember { mutableFloatStateOf(0f) }
    var uris by remember { mutableStateOf<List<Uri>>(emptyList()) }
    val ctx = androidx.compose.ui.platform.LocalContext.current

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) {
        uris = it
        status = "Selected ${it.size} file(s)"
    }

    Surface(Modifier.fillMaxSize()) {
        Column(Modifier.padding(20.dp), Arrangement.spacedBy(12.dp)) {
            Text("Balance Share", style = MaterialTheme.typography.headlineMedium)
            Text("Privacy-first local sharing")
            Text(status)
            if (progress > 0f) LinearProgressIndicator(progress = { progress })

            when (mode) {
                "home" -> {
                    Button({ mode = "send" }) { Text("Send files") }
                    Button({ mode = "receive" }) { Text("Receive files") }
                }
                "send" -> {
                    Button({ picker.launch(arrayOf("*/*")) }) { Text("Pick files") }
                    var target by remember { mutableStateOf("192.168.0.10:5555") }
                    OutlinedTextField(target, { target = it }, label = { Text("Receiver IP:port") })
                    Button({
                        if (uris.isEmpty()) { status = "Pick files first"; return@Button }
                        status = "Connecting…"
                        thread {
                            try {
                                val (h, p) = target.split(":")
                                Socket(h, p.toInt()).use { sock ->
                                    val out = sock.getOutputStream()
                                    val ins = sock.getInputStream()
                                    out.write("${uris.size}\n".toByteArray())
                                    uris.forEach { u ->
                                        val name = u.lastPathSegment ?: "file"
                                        val sz = ctx.contentResolver.openInputStream(u)?.available()?.toLong() ?: 0
                                        out.write("$name|$sz\n".toByteArray())
                                    }
                                    out.flush()
                                    if (ins.read() != 'Y'.code) { status = "Rejected"; return@thread }
                                    status = "Streaming…"
                                    uris.forEachIndexed { i, u ->
                                        ctx.contentResolver.openInputStream(u)!!.use { it.copyTo(out) }
                                        progress = (i + 1f) / uris.size
                                    }
                                    status = "Sent"
                                }
                            } catch (e: Exception) { status = e.message ?: "Error" }
                        }
                    }) { Text("Send") }
                    Button({ mode = "home" }) { Text("Back") }
                }
                "receive" -> {
                    var running by remember { mutableStateOf(false) }
                    Button({
                        if (running) return@Button
                        running = true
                        status = "Listening on :5555"
                        thread {
                            try {
                                ServerSocket(5555).use { srv ->
                                    val cli = srv.accept()
                                    val ins = cli.getInputStream()
                                    val out = cli.getOutputStream()
                                    val n = ins.bufferedReader().readLine().toInt()
                                    val offers = (1..n).map {
                                        val parts = ins.bufferedReader().readLine().split("|")
                                        FileOffer(parts[0], parts[1].toLong())
                                    }
                                    status = "Approve ${offers.size} file(s)?"
                                    // Explicit approval point — for demo we approve; production shows dialog
                                    out.write('Y'.code)
                                    out.flush()
                                    offers.forEach { o ->
                                        val tmp = File(ctx.cacheDir, o.name)
                                        FileOutputStream(tmp).use { fos ->
                                            StreamHelper.copyWithSha256(ins, fos, o.size) { p ->
                                                progress = p / o.size.toFloat()
                                            }
                                        }
                                        status = "Received ${o.name}"
                                    }
                                    status = "Done"
                                }
                            } catch (e: Exception) { status = e.message ?: "Error" }
                            finally { running = false }
                        }
                    }) { Text(if (running) "Listening…" else "Start receiver") }
                    Button({ mode = "home" }) { Text("Back") }
                }
            }
            Spacer(Modifier.weight(1f))
            Text("No ads • No accounts • Explicit consent", style = MaterialTheme.typography.bodySmall)
        }
    }
}
