package org.example.group_management

interface Platform {
    val name: String
}

expect fun getPlatform(): Platform