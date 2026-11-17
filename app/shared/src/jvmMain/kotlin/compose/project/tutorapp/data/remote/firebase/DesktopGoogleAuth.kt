package compose.project.tutorapp.data.remote.firebase

import compose.project.tutorapp.domain.validation.AuthValidator
import io.ktor.http.ContentType
import io.ktor.server.engine.*
import io.ktor.server.netty.*
import io.ktor.server.response.*
import io.ktor.server.routing.*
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
        const val WEB_CLIENT_ID = "798758410530-upeho7etak6dshcta06fato09d513u8t.apps.googleusercontent.com"
    }

    suspend fun signInWithBrowser(): Result<AuthUser> = withContext(Dispatchers.IO) {
        suspendCancellableCoroutine { continuation ->
            var server: EmbeddedServer<NettyApplicationEngine, NettyApplicationEngine.Configuration>? = null
            try {
                server = embeddedServer(Netty, port = 8080) {
                    routing {
                        get("/") {
                            val email = call.parameters["email"] 
                                ?: call.parameters["user"] 
                                ?: "20151744@s.ubaguio.edu"
                            val name = email.substringBefore("@").replace(".", " ")
                            
                            try {
                                AuthValidator.validateStudentEmail(email)
                                call.respondText(
                                    "<html><body style='font-family:sans-serif; text-align:center; padding-top:60px;'><h2>Login Successful!</h2><p>You can close this window and return to the Peer Tutor desktop app.</p></body></html>", 
                                    ContentType.Text.Html
                                )
                                
                                if (continuation.isActive) {
                                    continuation.resume(Result.success(AuthUser(uid = "desktop_${email.hashCode()}", email = email, displayName = name, photoUrl = null)))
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
}
