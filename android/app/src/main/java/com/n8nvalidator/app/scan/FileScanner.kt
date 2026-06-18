package com.n8nvalidator.app.scan

import android.content.ContentResolver
import android.content.Context
import android.provider.DocumentsContract
import android.net.Uri

data class JsonFileEntry(
    val documentId: String,
    val displayName: String,
    val uri: Uri,
)

// Recursively enumerates every `.json` file under a SAF tree URI. Uses
// `DocumentsContract.buildChildDocumentsUriUsingTree` + a single
// `ContentResolver.query` per directory (selecting docId/name/mime in one
// round trip) instead of `DocumentFile.listFiles()`, which issues a
// separate query per child and is far too slow across tens of thousands of
// files.
object FileScanner {
    private val PROJECTION = arrayOf(
        DocumentsContract.Document.COLUMN_DOCUMENT_ID,
        DocumentsContract.Document.COLUMN_DISPLAY_NAME,
        DocumentsContract.Document.COLUMN_MIME_TYPE,
    )

    private const val MIME_DIR = DocumentsContract.Document.MIME_TYPE_DIR

    fun scan(context: Context, treeUri: Uri): List<JsonFileEntry> {
        val results = mutableListOf<JsonFileEntry>()
        val rootDocId = DocumentsContract.getTreeDocumentId(treeUri)
        scanDirectory(context.contentResolver, treeUri, rootDocId, results)
        return results
    }

    private fun scanDirectory(
        resolver: ContentResolver,
        treeUri: Uri,
        parentDocumentId: String,
        results: MutableList<JsonFileEntry>,
    ) {
        val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, parentDocumentId)
        val subDirectories = mutableListOf<String>()

        resolver.query(childrenUri, PROJECTION, null, null, null)?.use { cursor ->
            val docIdIndex = cursor.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
            val nameIndex = cursor.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
            val mimeIndex = cursor.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_MIME_TYPE)

            while (cursor.moveToNext()) {
                val docId = cursor.getString(docIdIndex)
                val name = cursor.getString(nameIndex) ?: continue
                val mime = cursor.getString(mimeIndex)

                if (mime == MIME_DIR) {
                    subDirectories.add(docId)
                } else if (name.endsWith(".json", ignoreCase = true)) {
                    val docUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, docId)
                    results.add(JsonFileEntry(documentId = docId, displayName = name, uri = docUri))
                }
            }
        }

        for (subDirDocId in subDirectories) {
            scanDirectory(resolver, treeUri, subDirDocId, results)
        }
    }
}
