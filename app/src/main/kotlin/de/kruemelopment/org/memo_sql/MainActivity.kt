package de.kruemelopment.org.memo_sql

import android.content.Intent
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.material3.windowsizeclass.ExperimentalMaterial3WindowSizeClassApi
import androidx.compose.material3.windowsizeclass.calculateWindowSizeClass
import androidx.fragment.app.FragmentActivity
import de.kruemelopment.org.memo_sql.ui.MemoApp
import de.kruemelopment.org.memo_sql.ui.viewmodel.MainViewModel

class MainActivity : FragmentActivity() {
    private val viewModel: MainViewModel by viewModels()

    @OptIn(ExperimentalMaterial3WindowSizeClassApi::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        if (savedInstanceState == null) {
            handleIncomingIntent(intent)
        }

        setContent {
            val windowSizeClass = calculateWindowSizeClass(this)
            MemoApp(
                viewModel = viewModel,
                windowSizeClass = windowSizeClass
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIncomingIntent(intent)
    }

    override fun onResume() {
        super.onResume()
        viewModel.refreshData()
    }

    override fun onStop() {
        super.onStop()
        if (!isChangingConfigurations) {
            viewModel.onAppBackgrounded()
        }
    }

    private fun handleIncomingIntent(intent: Intent?) {
        if (intent == null) return
        val focusedId = intent.getStringExtra("Hallo")?.toLongOrNull()
        if (focusedId != null) {
            viewModel.setFocusedMemoId(focusedId)
        }

        when (intent.action) {
            Intent.ACTION_SEND -> {
                if (intent.type != null) {
                    val sharedText = intent.getStringExtra(Intent.EXTRA_TEXT)
                    if (!sharedText.isNullOrEmpty()) {
                        viewModel.setPendingSharedText(sharedText)
                    }
                }
            }
            Intent.ACTION_VIEW -> {
                val uri = intent.data
                if (uri != null) {
                    viewModel.handleIncomingFileUri(uri)
                }
            }
        }
    }
}
