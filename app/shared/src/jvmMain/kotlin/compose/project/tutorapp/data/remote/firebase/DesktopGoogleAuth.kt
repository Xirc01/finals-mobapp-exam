package compose.project.tutorapp.data.remote.firebase

import compose.project.tutorapp.domain.validation.AuthValidator
import io.ktor.http.ContentType
import io.ktor.server.engine.*
import io.ktor.server.netty.*
import io.ktor.server.response.*
import io.ktor.server.routing.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.GlobalScope
import kotlinx.coroutines.CancellableContinuation
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.awt.Desktop
import java.net.HttpURLConnection
import java.net.URI
import java.net.URL
import kotlin.coroutines.resume

class DesktopGoogleAuth {
    companion object {
        const val WEB_CLIENT_ID = "798758410530-upeho7etak6dshcta06fato09d513u8t.apps.googleusercontent.com"
    }

    suspend fun signInWithBrowser(): Result<AuthUser> = withContext(Dispatchers.IO) {
        suspendCancellableCoroutine { continuation ->
            var server: EmbeddedServer<NettyApplicationEngine, NettyApplicationEngine.Configuration>? = null
            try {
                server = embeddedServer(Netty, port = 8080) {
                    routing {
                        get("/") {
                            val callbackEmail = call.parameters["email"] ?: call.parameters["user"]
                            if (callbackEmail != null) {
                                finishLogin(callbackEmail, continuation)
                                call.respondText(loginSuccessHtml(), ContentType.Text.Html)
                                return@get
                            }

                            val html = """
                                <html>
                                <body style='font-family:sans-serif;text-align:center;padding-top:60px'>
                                <h2>Login Complete</h2><p>Returning to Peer Tutor...</p>
                                <script>
                                  const params = new URLSearchParams(window.location.hash.substring(1));
                                  const token = params.get("access_token");
                                  if (token) {
                                    window.location.replace("/complete?access_token=" + encodeURIComponent(token));
                                  } else {
                                    document.body.innerHTML = "<h2>Login Error</h2><p>No access token was returned.</p>";
                                  }
                                </script>
                                </body>
                                </html>
                            """.trimIndent()
                            call.respondText(html, ContentType.Text.Html)
                        }

                        get("/complete") {
                            val accessToken = call.parameters["access_token"]
                            if (accessToken.isNullOrBlank()) {
                                call.respondText(loginErrorHtml("No access token was returned."), ContentType.Text.Html)
                                if (continuation.isActive) continuation.resume(Result.failure(Exception("No access token was returned.")))
                                return@get
                            }

                            val email = getDesktopGoogleEmail(accessToken)
                            if (email.isNullOrBlank()) {
                                call.respondText(loginErrorHtml("Unable to read the Google account email."), ContentType.Text.Html)
                                if (continuation.isActive) continuation.resume(Result.failure(Exception("Unable to read the Google account email.")))
                                return@get
                            }

                            try {
                                finishLogin(email, continuation)
                                call.respondText(loginSuccessHtml(), ContentType.Text.Html)
                            } catch (e: Exception) {
                                call.respondText(loginErrorHtml(e.message ?: "Google Sign-In failed."), ContentType.Text.Html)
                                if (continuation.isActive) continuation.resume(Result.failure(e))
                            }
                        }
                    }
                }.start(wait = false)

                if (Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.BROWSE)) {
                    val authUrl = "https://accounts.google.com/o/oauth2/v2/auth" +
                        "?client_id=$WEB_CLIENT_ID" +
                        "&redirect_uri=http://localhost:8080/" +
                        "&response_type=token" +
                        "&scope=email%20profile" +
                        "&prompt=select_account"
                    Desktop.getDesktop().browse(URI(authUrl))
                }
            } catch (e: Exception) {
                if (continuation.isActive) continuation.resume(Result.failure(e))
            }

            continuation.invokeOnCancellation {
                server?.stop(500, 1000)
            }
        }
    }

    private fun finishLogin(email: String, continuation: CancellableContinuation<Result<AuthUser>>) {
        AuthValidator.validateStudentEmail(email)
        val name = email.substringBefore("@").replace(".", " ")
        if (continuation.isActive) {
            continuation.resume(Result.success(
                AuthUser(
                    uid = "desktop_${email.hashCode()}",
                    email = email,
                    displayName = name,
                    photoUrl = null
                )
            ))
        }
        @Suppress("OPT_IN_USAGE")
        GlobalScope.launch(Dispatchers.IO) {
            delay(500)
        }
    }

    private fun getDesktopGoogleEmail(accessToken: String): String? {
        val connection = URL("https://www.googleapis.com/oauth2/v2/userinfo").openConnection() as HttpURLConnection
        return try {
            connection.requestMethod = "GET"
            connection.setRequestProperty("Authorization", "Bearer $accessToken")
            connection.connectTimeout = 10_000
            connection.readTimeout = 10_000
            if (connection.responseCode != HttpURLConnection.HTTP_OK) return null
            val response = connection.inputStream.bufferedReader().use { it.readText() }
            Regex("\"email\"\\s*:\\s*\"([^\"]+)\"").find(response)?.groupValues?.get(1)
        } catch (_: Exception) {
            null
        } finally {
            connection.disconnect()
        }
    }

    private fun loginSuccessHtml() =
        "<html><body style='font-family:sans-serif;text-align:center;padding-top:60px'><h2>Login Successful!</h2><p>You can close this window and return to Peer Tutor.</p></body></html>"

    private fun loginErrorHtml(message: String) =
        "<html><body style='font-family:sans-serif;text-align:center;padding-top:60px'><h2 style='color:red'>Access Restricted</h2><p>$message</p></body></html>"
}
