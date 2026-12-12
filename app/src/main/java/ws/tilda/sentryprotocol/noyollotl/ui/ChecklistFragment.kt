package ws.tilda.sentryprotocol.noyollotl.ui

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.CheckBox
import android.widget.EditText
import android.widget.LinearLayout
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import ws.tilda.sentryprotocol.noyollotl.R
import ws.tilda.sentryprotocol.noyollotl.YollotlApp
import ws.tilda.sentryprotocol.noyollotl.data.Checklist
import ws.tilda.sentryprotocol.noyollotl.data.ChecklistRepository
import ws.tilda.sentryprotocol.noyollotl.data.Item
import ws.tilda.sentryprotocol.noyollotl.data.SettingsRepository
import ws.tilda.sentryprotocol.noyollotl.databinding.FragmentChecklistBinding
import java.io.File

class ChecklistFragment : Fragment() {

    // Singletons

    private val settings: SettingsRepository by lazy { (requireActivity().application as YollotlApp).settingsRepository }

    private val repository: ChecklistRepository by lazy {
        ChecklistRepository(File(requireContext().filesDir, "checklists").apply { mkdirs() })
    }

    private var binding: FragmentChecklistBinding? = null

    private val selected = MutableStateFlow<String?>(null)

    private var lists: List<Checklist> = emptyList()

    private var preferredId: String? = null

    // Lifecycle

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View {
        val b = FragmentChecklistBinding.inflate(inflater, container, false)
        binding = b

        b.newList.text = getString(R.string.cl_new)
        b.renameList.text = getString(R.string.cl_rename)
        b.deleteList.text = getString(R.string.cl_delete)
        b.addItem.text = getString(R.string.cl_add)
        b.itemInput.hint = getString(R.string.cl_item_hint)

        b.newList.setOnClickListener {
            promptTitle(null) { title -> enqueue { repository.create(title) } }
        }
        b.renameList.setOnClickListener {
            val id = selected.value ?: return@setOnClickListener
            promptTitle(lists.firstOrNull { it.id == id }?.title ?: "") { title -> enqueue { repository.rename(id, title) } }
        }
        b.deleteList.setOnClickListener {
            val id = selected.value ?: return@setOnClickListener
            enqueue { repository.delete(id) }
        }
        b.addItem.setOnClickListener {
            val id = selected.value ?: return@setOnClickListener
            val text = b.itemInput.text.toString().trim()
            if (text.isEmpty()) return@setOnClickListener
            b.itemInput.text.clear()
            enqueue { repository.addItem(id, text) }
        }

        lifecycleScope.launch {
            val id = settings.lastChecklistId()
            preferredId = id
            val match = lists.firstOrNull { it.id == id }
            if (match != null) {
                selected.value = id
                binding?.listTitle?.text = match.title
            }
        }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                repository.lists().collect { renderLists(it) }
            }
        }

        observeItems()

        return b.root
    }

    override fun onDestroyView() {
        super.onDestroyView()
        binding = null
    }

    // Observers

    @OptIn(ExperimentalCoroutinesApi::class)
    private fun observeItems() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                selected.flatMapLatest { id ->
                    if (id == null) flowOf(emptyList()) else repository.items(id)
                }.collect { renderItems(it) }
            }
        }
    }

    // Render

    private fun renderLists(value: List<Checklist>) {
        val b = binding ?: return
        lists = value
        b.listButtons.removeAllViews()
        if (value.isEmpty()) {
            selected.value = null
            b.listTitle.text = getString(R.string.cl_no_lists)
            return
        }
        val keep = value.firstOrNull { it.id == selected.value }
            ?: value.firstOrNull { it.id == preferredId }
            ?: value.first()
        if (selected.value != keep.id) {
            selected.value = keep.id
            enqueue { settings.setLastChecklistId(keep.id) }
        }
        b.listTitle.text = keep.title
        value.forEach { list ->
            val button = Button(requireContext()).apply {
                text = list.title
                isAllCaps = false
                setOnClickListener {
                    selected.value = list.id
                    enqueue { settings.setLastChecklistId(list.id) }
                }
            }
            b.listButtons.addView(button)
        }
    }

    private fun renderItems(items: List<Item>) {
        val b = binding ?: return
        b.itemsContainer.removeAllViews()
        b.progress.text = getString(R.string.cl_progress, items.count { it.checked }, items.size)
        items.forEach { item ->
            val row = LinearLayout(requireContext()).apply { orientation = LinearLayout.HORIZONTAL }
            val check = CheckBox(requireContext()).apply {
                text = item.text
                isChecked = item.checked
                setOnCheckedChangeListener { _, _ ->
                    enqueue { repository.toggleItem(item.checklistId, item.id) }
                }
            }
            row.addView(check, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))

            row.addView(smallButton(getString(R.string.cl_move_up)) {
                val idx = items.indexOfFirst { it.id == item.id }
                if (idx > 0) enqueue { repository.reorder(item.checklistId, idx, idx - 1) }
            })
            row.addView(smallButton(getString(R.string.cl_move_down)) {
                val idx = items.indexOfFirst { it.id == item.id }
                if (idx in 0 until items.size - 1) enqueue { repository.reorder(item.checklistId, idx, idx + 1) }
            })
            row.addView(smallButton(getString(R.string.cl_delete_item)) {
                enqueue { repository.deleteItem(item.checklistId, item.id) }
            })

            b.itemsContainer.addView(row)
        }
    }

    // Tools

    private fun smallButton(label: String, onClick: () -> Unit): Button =
        Button(requireContext()).apply {
            text = label
            isAllCaps = false
            setOnClickListener { onClick() }
        }

    private fun promptTitle(initial: String?, commit: (String) -> Unit) {
        val input = EditText(requireContext()).apply {
            setText(initial ?: "")
            setSelection(text.length)
        }
        AlertDialog.Builder(requireContext())
            .setTitle(if (initial == null) R.string.cl_new_list else R.string.cl_rename_list)
            .setView(input)
            .setPositiveButton(R.string.ok) { _, _ ->
                val title = input.text.toString().trim()
                if (title.isNotEmpty()) commit(title)
            }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }

    private fun enqueue(block: suspend () -> Unit) {
        viewLifecycleOwner.lifecycleScope.launch { block() }
    }
}
