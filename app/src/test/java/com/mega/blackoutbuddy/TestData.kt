package com.mega.blackoutbuddy

import com.mega.blackoutbuddy.data.Dataset
import com.mega.blackoutbuddy.data.SampleData
import java.io.File

object TestData {
    private val dir: File = listOf("src/main/assets", "app/src/main/assets")
        .map { File(it) }
        .first { File(it, "zones.csv").exists() }

    fun load(): Dataset = SampleData.load { name -> File(dir, name).readText() }
}
