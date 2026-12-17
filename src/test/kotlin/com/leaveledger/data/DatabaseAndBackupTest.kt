package com.leaveledger.data

import com.leaveledger.domain.Absence
import com.leaveledger.domain.AbsenceStatus
import com.leaveledger.domain.AbsenceType
import com.leaveledger.domain.Employee
import com.leaveledger.domain.Entitlement
import kotlinx.coroutines.test.runTest
import java.nio.file.Files
import java.nio.file.Paths
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class DatabaseAndBackupTest {

    @Test
    fun `persists entities, performs VACUUM INTO hot backup, and restores cleanly`() = runTest {
        val tempDir = Files.createTempDirectory("leaveledger-test")
        try {
            val dbPath = tempDir.resolve("test.db")
            val manager = DatabaseManager(dbPath)
            manager.open()
            val repo = LeaveLedgerRepository(manager)

            val empId = repo.saveEmployee(
                Employee(firstName = "Max", lastName = "Mustermann", department = "IT", hireDate = "2025-01-01"),
            )
            repo.upsertEntitlement(Entitlement(employeeId = empId, year = 2026, baseDaysTenths = 300))
            repo.saveAbsence(
                Absence(employeeId = empId, type = AbsenceType.VACATION, status = AbsenceStatus.APPROVED, startDate = "2026-06-08", endDate = "2026-06-12"),
            )

            assertEquals(1, repo.getAllEmployees().size)
            assertEquals(1, repo.getAllAbsences().size)

            // Hot backup via VACUUM INTO
            val backupPath = tempDir.resolve("backup.db")
            manager.backupTo(backupPath)
            assertTrue(Files.isRegularFile(backupPath))
            assertTrue(Files.size(backupPath) > 0)

            // Mutate live DB after backup
            repo.saveEmployee(Employee(firstName = "Extra", lastName = "Person", hireDate = "2026-01-01"))
            assertEquals(2, repo.getAllEmployees().size)

            // Restore from backup -> should revert to 1 employee and create pre-restore safety backup
            val safetyPath = manager.restoreFrom(backupPath)
            assertTrue(Files.isRegularFile(safetyPath))
            assertEquals(1, repo.getAllEmployees().size)
            assertEquals("Max Mustermann", repo.getAllEmployees().first().fullName)

            manager.close()
        } finally {
            tempDir.toFile().deleteRecursively()
        }
    }

    @Test
    fun `detects cloud synced paths`() {
        assertTrue(DatabaseManager.isCloudSyncedPath(Paths.get("/Users/alice/Library/Mobile Documents/com~apple~CloudDocs/leave.db")))
        assertTrue(DatabaseManager.isCloudSyncedPath(Paths.get("/Users/alice/OneDrive/HR/leave.db")))
        assertTrue(DatabaseManager.isCloudSyncedPath(Paths.get("/Users/alice/Dropbox/leave.db")))
        assertFalse(DatabaseManager.isCloudSyncedPath(Paths.get("/Users/alice/Library/Application Support/LeaveLedger/leaveledger.db")))
    }
}
