package com.example.data.backup

import android.content.Context
import com.example.data.model.BackupFileKind
import com.example.data.model.LocalBackupFileInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

object BackupFileManager {

    private fun backupDir(context: Context): File {
        val dir = File(context.filesDir, "backups")
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    suspend fun listBackupFiles(context: Context): List<LocalBackupFileInfo> = withContext(Dispatchers.IO) {
        val dir = backupDir(context)
        dir.listFiles()?.filter { it.isFile && it.length() > 0L }?.map { file ->
            val name = file.name
            val kind = when {
                name == "auto_latest_backup.json" || name.startsWith("pre_restore_snapshot_") ->
                    BackupFileKind.SAFETY_SNAPSHOT
                name.startsWith("firoza_sync_package_") ->
                    BackupFileKind.SYNC_PACKAGE
                name.startsWith("firoza_secure_backup_") ->
                    BackupFileKind.ENCRYPTED_BACKUP
                name.endsWith(".db") ->
                    BackupFileKind.DATABASE_COPY
                name.endsWith(".csv") ->
                    BackupFileKind.CSV_EXPORT
                else ->
                    BackupFileKind.JSON_BACKUP
            }
            LocalBackupFileInfo(
                fileName = name,
                path = file.absolutePath,
                sizeBytes = file.length(),
                modifiedAtMillis = file.lastModified(),
                kind = kind
            )
        }?.sortedByDescending { it.modifiedAtMillis }.orEmpty()
    }

    suspend fun readFileText(path: String): String = withContext(Dispatchers.IO) {
        File(path).readText(Charsets.UTF_8)
    }

    suspend fun deleteFile(path: String): Boolean = withContext(Dispatchers.IO) {
        runCatching { File(path).delete() }.getOrDefault(false)
    }
}
