package de.kruemelopment.org.memo_sql.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import de.kruemelopment.org.memo_sql.R
import de.kruemelopment.org.memo_sql.data.model.Memo
import de.kruemelopment.org.memo_sql.domain.BackupCodec
import java.io.File

object ShareHelper {
    fun copyToClipboard(context: Context, text: String) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText(context.getString(R.string.app_name), text))
    }

    fun shareAsText(context: Context, memo: Memo) {
        val sendText = buildString {
            appendLine(memo.title)
            appendLine()
            appendLine(memo.content)
            append("${context.getString(R.string.categorie)}: ${memo.category}")
        }
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, sendText)
        }
        context.startActivity(Intent.createChooser(intent, context.getString(R.string.sharevia)))
    }

    fun shareAsFile(context: Context, memo: Memo): Boolean {
        return runCatching {
            val encoded = BackupCodec.encodeSingleMemo(memo)
            val safeName = memo.title
                .replace(Regex("[^a-zA-Z0-9äöüÄÖÜß _-]"), "-")
                .trim()
                .ifEmpty { "memo" }
            val file = File(context.getExternalFilesDir(null), "$safeName.mem")
            file.writeText(encoded, Charsets.UTF_8)
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.provider",
                file
            )
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "application/mem"
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(intent, context.getString(R.string.sharevia)))
            true
        }.getOrDefault(false)
    }
}
