package org.the3deer.android.viewer.ui.dialogs

import android.app.Dialog
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.BaseAdapter
import android.widget.Button
import android.widget.CheckBox
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ListView
import android.widget.TextView
import androidx.fragment.app.DialogFragment
import androidx.lifecycle.ViewModelProvider
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import org.the3deer.android.engine.ModelEngineViewModel
import org.the3deer.android.engine.model.Node
import org.the3deer.android.engine.model.Object3D
import org.the3deer.android.viewer.R
import java.util.IdentityHashMap

/** Non-destructive visibility controls for the active, already-imported scene. */
class ComponentVisibilityDialogFragment : DialogFragment() {
    private data class Component(val obj: Object3D, val name: String, val group: String)
    private data class Row(val label: String, val members: List<Component>, val group: Boolean)

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        val context = requireContext()
        val builder = MaterialAlertDialogBuilder(context)
            .setTitle(R.string.component_visibility)
            .setPositiveButton(android.R.string.ok, null)
        val viewModel = ViewModelProvider(requireActivity())[ModelEngineViewModel::class.java]
        val scene = viewModel.getActiveEngine()?.model?.activeScene
            ?: return builder.setMessage(R.string.component_none).create()

        fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()
        fun nodeLabel(node: Node): String =
            node.name?.takeIf { it.isNotBlank() } ?: node.id?.takeIf { it.isNotBlank() } ?: "Node"
        fun nodePath(node: Node?): List<String> {
            val result = mutableListOf<String>()
            val visited = IdentityHashMap<Node, Boolean>()
            var current = node
            while (current != null && visited.put(current, true) == null) {
                result.add(nodeLabel(current))
                current = current.parent
            }
            return result.asReversed()
        }

        val components = scene.objects.toList()
            .filter { !it.isDecorator && it.isRender }
            .mapIndexed { index, obj ->
                val node = obj.parentNode
                val path = nodePath(node)
                val objectName = obj.name?.takeIf { it.isNotBlank() && !it.startsWith("object_") }
                    ?: obj.id?.takeIf { it.isNotBlank() && !it.startsWith("object_") }
                val nodeName = path.lastOrNull()
                val name = when {
                    nodeName != null && objectName != null && nodeName != objectName -> "$nodeName · $objectName"
                    nodeName != null -> nodeName
                    objectName != null -> objectName
                    else -> "Component ${index + 1}"
                }
                val group = path.dropLast(1).joinToString(" / ").ifBlank {
                    getString(R.string.component_ungrouped)
                }
                Component(obj, name, group)
            }
        if (components.isEmpty()) return builder.setMessage(R.string.component_none).create()

        // Stable row order; object references rather than names are the selection identity.
        val groups = components.groupBy { it.group }.toSortedMap(String.CASE_INSENSITIVE_ORDER)
        val content = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(8), dp(20), dp(4))
        }
        val search = EditText(context).apply {
            hint = getString(R.string.component_search)
            isSingleLine = true
            inputType = android.text.InputType.TYPE_CLASS_TEXT
        }
        val summary = TextView(context).apply { setPadding(0, dp(6), 0, dp(4)) }
        val help = TextView(context).apply {
            setText(R.string.component_instructions)
            setPadding(0, 0, 0, dp(8))
        }
        val controls = LinearLayout(context).apply { orientation = LinearLayout.HORIZONTAL }
        val show = Button(context).apply { setText(R.string.component_show_all) }
        val hide = Button(context).apply { setText(R.string.component_hide_all) }
        controls.addView(show, LinearLayout.LayoutParams(0, -2, 1f))
        controls.addView(hide, LinearLayout.LayoutParams(0, -2, 1f))
        val list = ListView(context)
        val empty = TextView(context).apply {
            setText(R.string.component_no_match)
            gravity = Gravity.CENTER
            visibility = View.GONE
        }
        val listFrame = android.widget.FrameLayout(context)
        listFrame.addView(list, ViewGroup.LayoutParams(-1, -1))
        listFrame.addView(empty, ViewGroup.LayoutParams(-1, -1))
        list.emptyView = empty
        content.addView(search)
        content.addView(summary)
        content.addView(help)
        content.addView(controls)
        content.addView(listFrame, LinearLayout.LayoutParams(-1, dp(320)))

        var rows = emptyList<Row>()
        val adapter = object : BaseAdapter() {
            override fun getCount() = rows.size
            override fun getItem(position: Int) = rows[position]
            override fun getItemId(position: Int) = position.toLong()
            override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
                val row = getItem(position)
                val visible = row.members.count { it.obj.isVisible }
                val checked = row.members.count { it.obj.isComponentVisible }
                return CheckBox(context).apply {
                    isClickable = false
                    isFocusable = false
                    isChecked = checked == row.members.size
                    text = if (row.group) {
                        getString(R.string.component_group_count, row.label, visible, row.members.size)
                    } else if (checked > 0 && visible == 0) {
                        "${row.label} · ${getString(R.string.component_inherited_hidden)}"
                    } else row.label
                    if (row.group) setTypeface(typeface, android.graphics.Typeface.BOLD)
                    setPadding(dp(if (row.group) 4 else 24), dp(6), dp(4), dp(6))
                    minHeight = dp(44)
                }
            }
        }
        list.adapter = adapter

        fun refresh() {
            val q = search.text.toString().trim()
            rows = groups.flatMap { (group, members) ->
                val matching = members.filter {
                    q.isEmpty() || group.contains(q, ignoreCase = true) || it.name.contains(q, ignoreCase = true)
                }
                if (matching.isEmpty()) emptyList()
                else listOf(Row(group, members, true)) + matching.map { Row(it.name, listOf(it), false) }
            }
            summary.text = getString(R.string.component_count, components.count { it.obj.isVisible }, components.size)
            adapter.notifyDataSetChanged()
        }
        fun applyVisibility(members: List<Component>, visible: Boolean) {
            members.forEach { it.obj.setComponentVisible(visible) }
            // Do not emit a scene-change or selection event: that would recenter the camera.
            if (scene.selectedObject?.isVisible == false) scene.selectedObject = null
            refresh()
        }
        show.setOnClickListener { applyVisibility(components, true) }
        hide.setOnClickListener { applyVisibility(components, false) }
        list.setOnItemClickListener { _, _, position, _ ->
            val row = rows[position]
            applyVisibility(row.members, row.members.any { !it.obj.isComponentVisible })
        }
        list.setOnItemLongClickListener { _, _, position, _ ->
            val row = rows[position]
            val keep = IdentityHashMap<Object3D, Boolean>()
            row.members.forEach {
                var obj: Object3D? = it.obj
                while (obj != null && keep.put(obj, true) == null) {
                    obj = if (obj.isParentBound) obj.parent else null
                }
            }
            components.forEach { it.obj.setComponentVisible(keep.containsKey(it.obj)) }
            if (scene.selectedObject?.isVisible == false) scene.selectedObject = null
            refresh()
            true
        }
        search.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) { refresh() }
            override fun afterTextChanged(s: Editable?) {}
        })
        refresh()
        return builder.setView(content).create().also {
            it.window?.setSoftInputMode(android.view.WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN)
        }
    }
}
