package ws.tilda.sentryprotocol.noyollotl.data

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class ChecklistRepositoryTest {

    @get:Rule
    val tmp = TemporaryFolder()

    private fun repo(): ChecklistRepository =
        ChecklistRepository(File(tmp.root, "checklists").apply { mkdirs() })

    @Test
    fun createRenameDelete() = runTest {
        val r = repo()
        val created = r.create("groceries")
        assertEquals("groceries", created.title)
        assertEquals(listOf(created.id), r.lists().first().map { it.id })

        r.rename(created.id, "errands")
        assertEquals("errands", r.lists().first().first { it.id == created.id }.title)

        r.delete(created.id)
        assertTrue(r.lists().first().isEmpty())
    }

    @Test
    fun itemsToggleReorderDelete() = runTest {
        val r = repo()
        val list = r.create("pack")
        val a = r.addItem(list.id, "first")
        val b = r.addItem(list.id, "second")
        val c = r.addItem(list.id, "third")
        assertEquals(listOf("first", "second", "third"), r.items(list.id).first().map { it.text })

        r.toggleItem(list.id, a.id)
        assertTrue(r.items(list.id).first().first { it.id == a.id }.checked)

        r.reorder(list.id, 2, 0)
        assertEquals(listOf("third", "first", "second"), r.items(list.id).first().map { it.text })
        assertEquals(listOf(0, 1, 2), r.items(list.id).first().map { it.order })

        r.deleteItem(list.id, b.id)
        assertEquals(listOf("third", "first"), r.items(list.id).first().map { it.text })
    }

    @Test
    fun strayTmpIsIgnored() = runTest {
        val r = repo()
        File(tmp.root, "checklists/stray.tmp").writeText("not json")
        val created = r.create("ok")
        assertEquals(listOf(created.id), r.lists().first().map { it.id })
    }
}
