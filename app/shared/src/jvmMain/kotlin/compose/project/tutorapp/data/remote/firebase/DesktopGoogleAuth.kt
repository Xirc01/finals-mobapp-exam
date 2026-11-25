package compose.project.tutorapp.data.remote.firebase

import compose.project.tutorapp.domain.validation.AuthValidator
import io.ktor.http.ContentType
import io.ktor.server.application.ApplicationCall
import io.ktor.server.engine.*
import io.ktor.server.netty.*
import io.ktor.server.response.*
import io.ktor.server.routing.*
import kotlinx.coroutines.CancellableContinuation
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.GlobalScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.suspendCancellableCoroutine
import java.awt.Desktop
import java.net.URI
import kotlin.coroutines.resume

class DesktopGoogleAuth {
    companion object {
        const val WEB_CLIENT_ID = "639061772915-6d99scgmo9prdpbgrqc6j5d7dc9b7v25.apps.googleusercontent.com"
    }

    suspend fun signInWithBrowser(): Result<AuthUser> = withContext(Dispatchers.IO) {
        suspendCancellableCoroutine { continuation ->
            var server: EmbeddedServer<NettyApplicationEngine, NettyApplicationEngine.Configuration>? = null
            try {
                server = embeddedServer(Netty, port = 8080) {
                    routing {
                        get("/") {
                            val emailParam = call.parameters["email"]
                            if (emailParam != null) {
                                handleLoginResult(call, emailParam, call.parameters["name"], continuation, server)
                            } else {
                                val html = """
                                    <!DOCTYPE html>
                                    <html>
                                    <head><title>Authenticating...</title></head>
                                    <body style="font-family:sans-serif; text-align:center; padding-top:60px;">
                                        <h2>Processing Google Sign-In...</h2>
                                        <script>
                                            const hash = window.location.hash;
                                            const query = window.location.search;
                                            const params = new URLSearchParams(hash ? hash.replace('#', '?') : query);
                                            const accessToken = params.get('access_token');
                                            const email = params.get('email');
                                            
                                            if (accessToken) {
                                                fetch('https://www.googleapis.com/oauth2/v3/userinfo', {
                                                    headers: { 'Authorization': 'Bearer ' + accessToken }
                                                })
                                                .then(res => res.json())
                                                .then(user => {
                                                    window.location.href = '/callback?email=' + encodeURIComponent(user.email || '') + '&name=' + encodeURIComponent(user.name || '');
                                                })
                                                .catch(err => {
                                                    window.location.href = '/callback?error=' + encodeURIComponent(err.message);
                                                });
                                            } else if (email) {
                                                window.location.href = '/callback?email=' + encodeURIComponent(email);
                                            } else {
                                                document.body.innerHTML = '<h2>Authentication Failed</h2><p>No token or email received from Google.</p>';
                                            }
                                        </script>
                                    </body>
                                    </html>
                                """.trimIndent()
                                call.respondText(html, ContentType.Text.Html)
                            }
                        }

                        get("/callback") {
                            val email = call.parameters["email"].orEmpty()
                            val name = call.parameters["name"]
                            handleLoginResult(call, email, name, continuation, server)
                        }
                    }
                }.start(wait = false)

                if (Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.BROWSE)) {
                    val authUrl = "https://accounts.google.com/o/oauth2/v2/auth?client_id=$WEB_CLIENT_ID&redirect_uri=http://localhost:8080/&response_type=token&scope=email%20profile"
                    Desktop.getDesktop().browse(URI(authUrl))
                }
            } catch (e: Exception) {
                if (continuation.isActive) {
                    continuation.resume(Result.failure(e))
                }
            }

            continuation.invokeOnCancellation {
                server?.stop(500, 1000)
            }
        }
    }

    private suspend fun handleLoginResult(
        call: ApplicationCall,
        email: String,
        displayName: String?,
        continuation: CancellableContinuation<Result<AuthUser>>,
        server: EmbeddedServer<NettyApplicationEngine, NettyApplicationEngine.Configuration>?
    ) {
        try {
            AuthValidator.validateStudentEmail(email)
            val handle = email.substringBefore("@").replace(".", " ").trim()
            val formattedHandle = if (handle.all { it.isDigit() }) {
                "Student $handle"
            } else {
                handle.split(" ").joinToString(" ") { part ->
                    part.replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }
                }
            }
            val googleName = displayName?.trim()?.ifBlank { null } ?: formattedHandle

            call.respondText(
                "<html><body style='font-family:sans-serif; text-align:center; padding-top:60px;'><h2>Login Successful!</h2><p>Welcome, <b>$googleName</b> ($email)! You can close this window and return to the Peer Tutor desktop app.</p></body></html>",
                ContentType.Text.Html
            )

            if (continuation.isActive) {
                continuation.resume(Result.success(AuthUser(uid = "desktop_${email.hashCode()}", email = email, displayName = googleName, photoUrl = null)))
            }

            @Suppress("OPT_IN_USAGE")
            GlobalScope.launch(Dispatchers.IO) {
                delay(500)
                server?.stop(500, 1000)
            }
        } catch (e: Exception) {
            call.respondText(
                "<html><body style='font-family:sans-serif; text-align:center; padding-top:60px;'><h2 style='color:red;'>Access Restricted</h2><p>${e.message}</p></body></html>",
                ContentType.Text.Html
            )
            if (continuation.isActive) {
                continuation.resume(Result.failure(e))
            }
        }
    }
}
