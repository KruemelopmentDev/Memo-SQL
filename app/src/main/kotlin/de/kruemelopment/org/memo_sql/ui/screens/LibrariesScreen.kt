package de.kruemelopment.org.memo_sql.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import de.kruemelopment.org.memo_sql.R

private data class OpenSourceLibrary(
    val name: String,
    val author: String,
    val license: String,
    val version: String,
    val url: String
)

private val openSourceLibraries = listOf(
    OpenSourceLibrary(
        "AndroidX Activity Compose",
        "Google / AOSP",
        "Apache 2.0",
        "1.13.0",
        "https://developer.android.com/jetpack/androidx/releases/activity"
    ),
    OpenSourceLibrary(
        "AndroidX AppCompat",
        "Google / AOSP",
        "Apache 2.0",
        "1.8.0",
        "https://developer.android.com/jetpack/androidx/releases/appcompat"
    ),
    OpenSourceLibrary(
        "AndroidX Biometric",
        "Google / AOSP",
        "Apache 2.0",
        "1.4.0",
        "https://developer.android.com/jetpack/androidx/releases/biometric"
    ),
    OpenSourceLibrary(
        "AndroidX Core KTX",
        "Google / AOSP",
        "Apache 2.0",
        "1.19.1",
        "https://developer.android.com/jetpack/androidx/releases/core"
    ),
    OpenSourceLibrary(
        "AndroidX Lifecycle",
        "Google / AOSP",
        "Apache 2.0",
        "2.11.1",
        "https://developer.android.com/jetpack/androidx/releases/lifecycle"
    ),
    OpenSourceLibrary(
        "Jetpack Compose (BOM)",
        "Google / AOSP",
        "Apache 2.0",
        "2026.12.00",
        "https://developer.android.com/jetpack/compose"
    ),
    OpenSourceLibrary(
        "Jetpack Glance",
        "Google / AOSP",
        "Apache 2.0",
        "1.2.0",
        "https://developer.android.com/jetpack/androidx/releases/glance"
    ),
    OpenSourceLibrary(
        "Jetpack Navigation Compose",
        "Google / AOSP",
        "Apache 2.0",
        "2.10.2",
        "https://developer.android.com/jetpack/androidx/releases/navigation"
    ),
    OpenSourceLibrary(
        "Kotlinx Coroutines",
        "JetBrains",
        "Apache 2.0",
        "1.11.0",
        "https://github.com/Kotlin/kotlinx.coroutines"
    )
).sortedBy { it.name.lowercase() }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LibrariesScreen(onBack: () -> Unit) {
    val context = LocalContext.current

    Column(modifier = Modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text(stringResource(R.string.libraries)) },
            navigationIcon = {
                IconButton(onClick = onBack) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                        contentDescription = stringResource(R.string.back)
                    )
                }
            }
        )

        LazyColumn(modifier = Modifier.fillMaxSize()) {
            items(openSourceLibraries, key = { it.name }) { lib ->
                ListItem(
                    headlineContent = { Text(lib.name) },
                    supportingContent = { Text("${lib.author} · ${lib.license} · v${lib.version}") },
                    trailingContent = {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.OpenInNew,
                            contentDescription = null
                        )
                    },
                    modifier = Modifier.clickable {
                        runCatching {
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(lib.url)))
                        }
                    }
                )
                HorizontalDivider()
            }
        }
    }
}
