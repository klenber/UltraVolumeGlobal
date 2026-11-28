package com.ultravolume.global

enum class AudioProfile(val label: String) {
    BALANCED("Equilibrado"),
    MUSIC("Música"),
    MOVIE("Películas"),
    GAMING("Gaming"),
    SPEECH("Voces"),
    HEADPHONES("Auriculares"),
    SPEAKER("Altavoz"),
    BLUETOOTH("Bluetooth");

    companion object {
        fun forRoute(routeType: String?): AudioProfile = when (routeType) {
            "Bluetooth A2DP", "Bluetooth manos libres" -> BLUETOOTH
            "Auriculares con cable", "Manos libres con cable", "USB audio" -> HEADPHONES
            "Altavoz integrado" -> SPEAKER
            else -> BALANCED
        }
    }
}
