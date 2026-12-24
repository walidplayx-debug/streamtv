package com.streamtv.data

data class EpgProgram(
    val channelId: String, val title: String,
    val startEpochMillis: Long, val endEpochMillis: Long
)
