package org.qxqx.qxdroid

data class ShvConnectionParams(
    val host: String,
    val port: String,
    val user: String,
    val password: String,
    val apiToken: String,
    val preset: ShvConnectionPreset? = null,
) {
    /**
     * Parameters actually used to connect.
     * For presets with fixed connection, host, port, user and password are taken from the preset.
     */
    fun effective(): ShvConnectionParams {
        val p = preset
        if (p == null || !p.hasFixedConnection) return this
        return copy(
            host = p.host,
            port = p.port,
            user = p.fixedUser.orEmpty(),
            password = p.fixedPassword.orEmpty(),
        )
    }
}

/**
 * Predefined broker endpoints.
 * A preset with [fixedUser] has fixed host, port, user and password which are not exposed to the user,
 * other presets only fill in host and port.
 */
enum class ShvConnectionPreset(
    val label: String,
    val host: String,
    val port: String,
    val fixedUser: String? = null,
    val fixedPassword: String? = null,
) {
    QXQX_CLOUD(
        label = "qxqx.org",
        host = "qxqx.org",
        port = "3755",
        fixedUser = "qxanonymous",
        fixedPassword = BuildConfig.QXQX_PASSWORD,
    ),
    LOCAL_EMULATOR("Emulator host", "10.0.2.2", "3755");

    val hasFixedConnection: Boolean get() = fixedUser != null
}
