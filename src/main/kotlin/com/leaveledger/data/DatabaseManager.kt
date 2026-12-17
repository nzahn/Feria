package com.leaveledger.data

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.leaveledger.db.LeaveLedgerDatabase
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.Paths
import java.nio.file.StandardCopyOption
import java.sql.DriverManager
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

class DatabaseManager(initialPath: Path = defaultDatabasePath()) {
    @Volatile
    var dbPath: Path = initialPath
        private set

    private var driver: JdbcSqliteDriver? = null
    private var database: LeaveLedgerDatabase? = null

    private val lock = Any()

    fun open(path: Path = dbPath): LeaveLedgerDatabase = synchronized(lock) {
        if (database != null && dbPath == path) {
            return database!!
        }
        closeInternal()
        dbPath = path
        path.parent?.let { Files.createDirectories(it) }

        val jdbcUrl = "jdbc:sqlite:${path.toAbsolutePath()}"
        val newDriver = JdbcSqliteDriver(jdbcUrl)
        applyPragmas(newDriver)
        migrateIfNeeded(newDriver)

        val newDb = LeaveLedgerDatabase(newDriver)
        driver = newDriver
        database = newDb
        newDb
    }

    fun getDatabase(): LeaveLedgerDatabase = database ?: open(dbPath)

    private fun applyPragmas(sqliteDriver: JdbcSqliteDriver) {
        sqliteDriver.execute(null, "PRAGMA journal_mode = WAL;", 0)
        sqliteDriver.execute(null, "PRAGMA foreign_keys = ON;", 0)
        sqliteDriver.execute(null, "PRAGMA busy_timeout = 5000;", 0)
    }

    private fun migrateIfNeeded(sqliteDriver: JdbcSqliteDriver) {
        val currentVersion = sqliteDriver.executeQuery(
            identifier = null,
            sql = "PRAGMA user_version;",
            mapper = { cursor ->
                val v = if (cursor.next().value) cursor.getLong(0) ?: 0L else 0L
                app.cash.sqldelight.db.QueryResult.Value(v)
            },
            parameters = 0,
        ).value

        val schemaVersion = LeaveLedgerDatabase.Schema.version
        if (currentVersion == 0L) {
            LeaveLedgerDatabase.Schema.create(sqliteDriver)
            sqliteDriver.execute(null, "PRAGMA user_version = $schemaVersion;", 0)
        } else if (currentVersion < schemaVersion) {
            LeaveLedgerDatabase.Schema.migrate(sqliteDriver, currentVersion, schemaVersion)
            sqliteDriver.execute(null, "PRAGMA user_version = $schemaVersion;", 0)
        }
    }

    /**
     * Performs a safe hot backup using SQLite VACUUM INTO (WAL-safe).
     */
    fun backupTo(targetPath: Path): Path = synchronized(lock) {
        open(dbPath)
        targetPath.parent?.let { Files.createDirectories(it) }
        if (Files.exists(targetPath)) {
            Files.delete(targetPath)
        }
        val activeDriver = requireNotNull(driver)
        activeDriver.execute(
            identifier = null,
            sql = "VACUUM INTO ?;",
            parameters = 1,
            binders = {
                bindString(0, targetPath.toAbsolutePath().toString())
            },
        )
        targetPath
    }

    /**
     * Validates a candidate backup file, creates a timestamped safety backup of the current DB,
     * replaces the active DB, and reopens cleanly with PRAGMAs.
     */
    fun restoreFrom(backupFile: Path): Path = synchronized(lock) {
        require(Files.isRegularFile(backupFile)) { "Backup file does not exist: $backupFile" }
        validateBackupIntegrity(backupFile)

        // Create pre-restore safety backup if active DB exists
        val safetyBackupDir = dbPath.parent.resolve("backups")
        Files.createDirectories(safetyBackupDir)
        val ts = LocalDateTime.now().format(TIMESTAMP_FMT)
        val safetyPath = safetyBackupDir.resolve("pre-restore-$ts.db")
        if (Files.exists(dbPath)) {
            backupTo(safetyPath)
        }

        // Close active connection cleanly before replacing files
        closeInternal()

        // Remove stale WAL/SHM sidecar files
        deleteIfExists(Paths.get("${dbPath.toAbsolutePath()}-wal"))
        deleteIfExists(Paths.get("${dbPath.toAbsolutePath()}-shm"))

        Files.copy(backupFile, dbPath, StandardCopyOption.REPLACE_EXISTING)

        // Reopen cleanly
        open(dbPath)
        safetyPath
    }

    fun runAutoBackup(keepLast: Int): Path? = synchronized(lock) {
        if (!Files.exists(dbPath) || keepLast <= 0) return null
        val backupDir = dbPath.parent.resolve("backups")
        Files.createDirectories(backupDir)
        val ts = LocalDateTime.now().format(TIMESTAMP_FMT)
        val target = backupDir.resolve("auto-$ts.db")
        backupTo(target)

        // Prune old auto-backups
        val autoBackups = Files.list(backupDir).use { stream ->
            stream.filter { Files.isRegularFile(it) && it.fileName.toString().startsWith("auto-") && it.fileName.toString().endsWith(".db") }
                .sorted(Comparator.comparing<Path, String> { it.fileName.toString() }.reversed())
                .toList()
        }
        autoBackups.drop(keepLast).forEach { old -> deleteIfExists(old) }
        target
    }

    private fun validateBackupIntegrity(candidate: Path) {
        DriverManager.getConnection("jdbc:sqlite:${candidate.toAbsolutePath()}").use { conn ->
            conn.createStatement().use { stmt ->
                stmt.executeQuery("PRAGMA integrity_check;").use { rs ->
                    val result = if (rs.next()) rs.getString(1) else ""
                    require(result.equals("ok", ignoreCase = true)) {
                        "SQLite integrity check failed: $result"
                    }
                }
                stmt.executeQuery(
                    "SELECT COUNT(*) FROM sqlite_master WHERE type='table' AND name IN ('employees','absences','entitlements','holidays');",
                ).use { rs ->
                    val count = if (rs.next()) rs.getInt(1) else 0
                    require(count == 4) {
                        "Selected file is not a valid LeaveLedger database (missing core tables)."
                    }
                }
            }
        }
    }

    fun close() = synchronized(lock) {
        closeInternal()
    }

    private fun closeInternal() {
        try {
            driver?.execute(null, "PRAGMA wal_checkpoint(TRUNCATE);", 0)
        } catch (_: Exception) {
            // Best-effort checkpoint on close
        }
        try {
            driver?.close()
        } catch (_: Exception) {
            // Ignore close errors
        }
        driver = null
        database = null
    }

    private fun deleteIfExists(path: Path) {
        try {
            Files.deleteIfExists(path)
        } catch (_: Exception) {
        }
    }

    companion object {
        private val TIMESTAMP_FMT = DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss")

        fun defaultAppDataDir(): Path {
            val os = System.getProperty("os.name").orEmpty().lowercase()
            val home = System.getProperty("user.home")
            return when {
                os.contains("mac") -> Paths.get(home, "Library", "Application Support", "Feria")
                os.contains("win") -> {
                    val appData = System.getenv("APPDATA")
                    if (!appData.isNullOrBlank()) Paths.get(appData, "Feria")
                    else Paths.get(home, "AppData", "Roaming", "Feria")
                }
                else -> Paths.get(home, ".local", "share", "Feria")
            }
        }

        private fun legacyAppDataDir(): Path {
            val os = System.getProperty("os.name").orEmpty().lowercase()
            val home = System.getProperty("user.home")
            return when {
                os.contains("mac") -> Paths.get(home, "Library", "Application Support", "LeaveLedger")
                os.contains("win") -> {
                    val appData = System.getenv("APPDATA")
                    if (!appData.isNullOrBlank()) Paths.get(appData, "LeaveLedger")
                    else Paths.get(home, "AppData", "Roaming", "LeaveLedger")
                }
                else -> Paths.get(home, ".local", "share", "LeaveLedger")
            }
        }

        fun defaultDatabasePath(): Path {
            val target = defaultAppDataDir().resolve("feria.db")
            // One-time seamless migration from LeaveLedger/leaveledger.db if present
            if (!Files.exists(target)) {
                val legacy = legacyAppDataDir().resolve("leaveledger.db")
                if (Files.isRegularFile(legacy)) {
                    try {
                        Files.createDirectories(target.parent)
                        Files.copy(legacy, target, StandardCopyOption.COPY_ATTRIBUTES)
                    } catch (_: Exception) {
                    }
                }
            }
            return target
        }

        fun isCloudSyncedPath(path: Path): Boolean {
            val normalized = path.toAbsolutePath().toString().lowercase()
            val cloudMarkers = listOf(
                "mobile documents",
                "icloud",
                "onedrive",
                "dropbox",
                "google drive",
                "googledrive",
                "nextcloud",
                "owncloud",
                "box sync",
                "\\\\",
                "/volumes/",
            )
            return cloudMarkers.any { normalized.contains(it) }
        }
    }
}
