package compose.project.tutorapp

interface Platform {
    val name: String
}

expect fun getPlatform(): Platform
