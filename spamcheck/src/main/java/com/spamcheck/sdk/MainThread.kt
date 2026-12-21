package com.spamcheck.sdk

import android.os.Handler
import android.os.Looper
import java.util.concurrent.Executor

internal object MainThread : Executor {

    private val handler by lazy { Handler(Looper.getMainLooper()) }

    override fun execute(command: Runnable) {
        if (Looper.myLooper() == Looper.getMainLooper()) command.run() else handler.post(command)
    }
}
