package com.wingmark.core.birdnet

/** Platform hook: true when the device has a validated internet connection. */
fun interface NetworkStatusProvider {
    fun isOnline(): Boolean
}
