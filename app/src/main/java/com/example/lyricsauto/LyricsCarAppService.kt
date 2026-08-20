package com.example.lyricsauto

import androidx.car.app.CarAppService
import androidx.car.app.Session
import androidx.car.app.validation.HostValidator

class LyricsCarAppService : CarAppService() {

    override fun createHostValidator(): HostValidator {
        // Allows any host during development. For a production build, replace with
        // HostValidator.Builder(applicationContext).addAllowedHosts(R.array.hosts_allowlist_sample).build()
        return HostValidator.ALLOW_ALL_HOSTS_VALIDATOR
    }

    override fun onCreateSession(): Session {
        return LyricsSession()
    }
}
