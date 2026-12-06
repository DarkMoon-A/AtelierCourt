package com.atelier.court.domain

import java.io.InputStream
import java.io.OutputStream

enum class BackupFormat { JSON, CSV }

interface TrainingBackup {
    suspend fun export(format: BackupFormat, output: OutputStream)
    suspend fun restore(format: BackupFormat, input: InputStream)
}
