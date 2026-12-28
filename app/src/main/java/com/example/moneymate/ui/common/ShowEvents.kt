package com.example.moneymate.ui.common

import android.view.View
import androidx.activity.ComponentActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.example.moneymate.R
import com.google.android.material.snackbar.Snackbar
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.launch

/** Menampilkan pesan dari [events] di atas view yang diberikan [anchor]. */
fun ComponentActivity.showEventsFrom(events: UiEvents, root: View, anchor: () -> View) {
    lifecycleScope.launch {
        repeatOnLifecycle(Lifecycle.State.STARTED) {
            events.current.filterNotNull().collect { event ->
                val undo = event.undo
                val length = if (undo == null) Snackbar.LENGTH_SHORT else Snackbar.LENGTH_LONG
                val snackbar = Snackbar.make(root, event.text, length)
                if (undo != null) snackbar.setAction(R.string.undo) { undo() }
                snackbar.setAnchorView(anchor()).show()
                events.shown(event)
            }
        }
    }
}
