package com.securesyncvault.utils

import dev.turingcomplete.kotlinonetimepassword.GoogleAuthenticator
import dev.turingcomplete.kotlinonetimepassword.RandomSecretGenerator

class Probe {
    fun test() {
        val gen = RandomSecretGenerator()
        val secret = gen.createRandomSecret(20)
        val auth = GoogleAuthenticator(secret)
        val code = auth.generate()
    }
}
