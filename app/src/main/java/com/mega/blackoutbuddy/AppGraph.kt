package com.mega.blackoutbuddy

import android.content.Context
import com.mega.blackoutbuddy.ai.AnthropicClient
import com.mega.blackoutbuddy.data.NetworkMonitor
import com.mega.blackoutbuddy.data.Repository
import com.mega.blackoutbuddy.data.SampleData

/** Manual singletons, no DI framework. */
object AppGraph {
    lateinit var repository: Repository
        private set
    lateinit var network: NetworkMonitor
        private set
    val ai: AnthropicClient by lazy { AnthropicClient(BuildConfig.ANTHROPIC_API_KEY, BuildConfig.ANTHROPIC_MODEL) }

    fun init(context: Context) {
        val app = context.applicationContext
        val ds = SampleData.load { name -> app.assets.open(name).bufferedReader().use { it.readText() } }
        repository = Repository(ds)
        network = NetworkMonitor(app)
    }
}
