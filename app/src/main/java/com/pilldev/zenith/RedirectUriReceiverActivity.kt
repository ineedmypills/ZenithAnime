package com.pilldev.zenith

import android.app.Activity
import android.content.Intent
import android.os.Bundle

public class RedirectUriReceiverActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val authIntent = intent
        if (authIntent != null && authIntent.data != null) {
            val mainIntent =
                Intent(this, MainActivity::class.java).apply {
                    action = Intent.ACTION_VIEW
                    data = authIntent.data
                    addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                }
            startActivity(mainIntent)
        }
        finish()
    }
}
