package ws.tilda.sentryprotocol.noyollotl.data

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class ExportImportTest {

    @get:Rule
    val tmp = TemporaryFolder()

    @Test
    fun roundTrip() = runTest {
        val src = File(tmp.root, "src").apply { mkdirs() }
        val repo = ChecklistRepository(src)
        val list = repo.create("groceries")
        repo.addItem(list.id, "milk")
        repo.addItem(list.id, "eggs")

        val snapshot = SettingsSnapshot(
            activeMode = "CHECKLIST",
            overlayEnabled = true,
            requireBiometricOnExit = true,
            backgroundUri = "content://foo/bar",
            backgroundDim = 0.5f,
            backgroundBlur = 0.25f,
            lastChecklistId = list.id,
        )

        val text = ExportImport.buildExport(snapshot, src)

        val dst = File(tmp.root, "dst").apply { mkdirs() }
        val imported = ExportImport.parseImport(text, dst)
        assertEquals(snapshot, imported)

        val lists = ChecklistRepository(dst).lists().first()
        assertEquals(1, lists.size)
        assertEquals("groceries", lists.first().title)
        assertEquals(listOf("milk", "eggs"), ChecklistRepository(dst).items(lists.first().id).first().map { it.text })
    }

    @Test
    fun rejectsUnknownSchema() {
        val dst = File(tmp.root, "dst").apply { mkdirs() }
        assertNull(ExportImport.parseImport("""{"schema":2,"settings":{},"checklists":[]}""", dst))
    }

    @Test
    fun rejectsCorruptJson() {
        val dst = File(tmp.root, "dst").apply { mkdirs() }
        assertNull(ExportImport.parseImport("{not json", dst))
    }
}
