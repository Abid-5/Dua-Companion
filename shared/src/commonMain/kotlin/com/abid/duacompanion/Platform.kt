package com.abid.duacompanion

interface Platform {
    val name: String
}

expect fun getPlatform(): Platform