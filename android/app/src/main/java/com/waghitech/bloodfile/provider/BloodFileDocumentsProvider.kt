package com.waghitech.bloodfile.provider

import android.database.Cursor
import android.database.MatrixCursor
import android.os.CancellationSignal
import android.os.Handler
import android.os.HandlerThread
import android.os.ParcelFileDescriptor
import android.provider.DocumentsContract
import android.provider.DocumentsProvider
import android.os.ProxyFileDescriptorCallback
import android.os.storage.StorageManager
import com.waghitech.bloodfile.vault.MimeTypes
import com.waghitech.bloodfile.vault.ROOT_ENTRY_ID
import com.waghitech.bloodfile.vault.VaultEntry
import com.waghitech.bloodfile.vault.VaultRepository

class BloodFileDocumentsProvider : DocumentsProvider() {
    private var proxyThread: HandlerThread? = null
    private var proxyHandler: Handler? = null

    override fun onCreate(): Boolean {
        proxyThread = HandlerThread("BloodFileProxy").also { it.start() }
        proxyHandler = Handler(proxyThread!!.looper)
        return true
    }

    override fun shutdown() {
        proxyThread?.quitSafely()
        proxyThread = null
        proxyHandler = null
        super.shutdown()
    }

    private fun appContext() = requireNotNull(context) { "Provider not attached" }

    override fun queryRoots(projection: Array<out String>?): Cursor {
        val rootId = "bloodfile_vault"
        val cursor = MatrixCursor(resolveProjection(projection, DEFAULT_ROOT_PROJECTION))
        cursor.newRow().apply {
            add(DocumentsContract.Root.COLUMN_ROOT_ID, rootId)
            add(DocumentsContract.Root.COLUMN_DOCUMENT_ID, DocumentIds.ROOT_DOCUMENT_ID)
            add(DocumentsContract.Root.COLUMN_TITLE, "BloodFile Vault")
            add(DocumentsContract.Root.COLUMN_FLAGS, DocumentsContract.Root.FLAG_SUPPORTS_CREATE)
            add(DocumentsContract.Root.COLUMN_ICON, android.R.drawable.ic_menu_save)
        }
        return cursor
    }

    override fun queryDocument(documentId: String, projection: Array<out String>?): Cursor {
        val entryId = DocumentIds.decode(documentId) ?: return emptyDocumentCursor(projection)
        if (entryId == ROOT_ENTRY_ID) return rootDocumentCursor(projection)
        val ctx = appContext()
        val st = VaultRepository.stat(ctx, entryId) ?: return emptyDocumentCursor(projection)
        val name = VaultRepository.listChildren(ctx, st.parentId).find { it.id == entryId }?.name
            ?: findNameRecursive(ctx, entryId)
            ?: "entry-$entryId"
        return entryCursor(projection, entryId, name, st.isDir, st.originalSize, st.mtimeSecs)
    }

    private fun findNameRecursive(ctx: android.content.Context, entryId: Long): String? {
        fun walk(parent: Long): String? {
            for (e in VaultRepository.listChildren(ctx, parent)) {
                if (e.id == entryId) return e.name
                if (e.isDir) walk(e.id)?.let { return it }
            }
            return null
        }
        return walk(ROOT_ENTRY_ID)
    }

    override fun queryChildDocuments(
        parentDocumentId: String,
        projection: Array<out String>?,
        sortOrder: String?,
    ): Cursor {
        val ctx = appContext()
        val parentId = DocumentIds.decode(parentDocumentId) ?: ROOT_ENTRY_ID
        val cursor = MatrixCursor(resolveProjection(projection, DEFAULT_DOCUMENT_PROJECTION))
        for (e in VaultRepository.listChildren(ctx, parentId)) {
            addEntryRow(cursor, e)
        }
        return cursor
    }

    override fun querySearchDocuments(
        rootId: String,
        query: String,
        projection: Array<out String>?,
    ): Cursor {
        val cursor = MatrixCursor(resolveProjection(projection, DEFAULT_DOCUMENT_PROJECTION))
        val ctx = appContext()
        for (e in VaultRepository.search(ctx, ROOT_ENTRY_ID, query)) {
            addEntryRow(cursor, e)
        }
        return cursor
    }

    override fun createDocument(parentDocumentId: String, mimeType: String, displayName: String): String {
        val ctx = appContext()
        val parentId = DocumentIds.decode(parentDocumentId) ?: ROOT_ENTRY_ID
        val id = if (mimeType == DocumentsContract.Document.MIME_TYPE_DIR) {
            VaultRepository.mkdir(ctx, parentId, displayName)
        } else {
            VaultRepository.createFile(ctx, parentId, displayName)
        }
        return DocumentIds.encode(id)
    }

    override fun deleteDocument(documentId: String) {
        val entryId = DocumentIds.decode(documentId) ?: return
        if (entryId == ROOT_ENTRY_ID) return
        VaultRepository.delete(appContext(), entryId)
    }

    override fun renameDocument(documentId: String, displayName: String): String {
        val entryId = DocumentIds.decode(documentId) ?: return documentId
        VaultRepository.rename(appContext(), entryId, displayName)
        return documentId
    }

    override fun getDocumentType(documentId: String): String {
        val entryId = DocumentIds.decode(documentId) ?: return DocumentsContract.Document.MIME_TYPE_DIR
        if (entryId == ROOT_ENTRY_ID) return DocumentsContract.Document.MIME_TYPE_DIR
        val ctx = appContext()
        val st = VaultRepository.stat(ctx, entryId) ?: return DocumentsContract.Document.MIME_TYPE_DIR
        if (st.isDir) return DocumentsContract.Document.MIME_TYPE_DIR
        val name = findNameRecursive(ctx, entryId) ?: return "application/octet-stream"
        return MimeTypes.forFileName(name)
    }

    override fun openDocument(
        documentId: String,
        mode: String,
        signal: CancellationSignal?,
    ): ParcelFileDescriptor? {
        val entryId = DocumentIds.decode(documentId) ?: return null
        if (entryId == ROOT_ENTRY_ID) return null
        val ctx = appContext()
        val st = VaultRepository.stat(ctx, entryId) ?: return null
        if (st.isDir) return null
        val storage = ctx.getSystemService(StorageManager::class.java)
        return storage.openProxyFileDescriptor(
            ParcelFileDescriptor.parseMode(mode),
            VaultProxyCallback(entryId),
            proxyHandler,
        )
    }

    private inner class VaultProxyCallback(private val entryId: Long) :
        ProxyFileDescriptorCallback() {

        override fun onGetSize(): Long =
            VaultRepository.stat(appContext(), entryId)?.originalSize ?: 0L

        override fun onRead(offset: Long, size: Int, data: ByteArray): Int =
            VaultRepository.read(appContext(), entryId, offset, data)

        override fun onWrite(offset: Long, size: Int, data: ByteArray): Int {
            val slice = if (size == data.size) data else data.copyOf(size)
            return VaultRepository.write(appContext(), entryId, offset, slice, slice.size)
        }

        override fun onFsync() {
            VaultRepository.flush(appContext())
        }

        override fun onRelease() {
            VaultRepository.flush(appContext())
        }
    }

    private fun addEntryRow(cursor: MatrixCursor, e: VaultEntry) {
        cursor.newRow().apply {
            add(DocumentsContract.Document.COLUMN_DOCUMENT_ID, DocumentIds.encode(e.id))
            add(DocumentsContract.Document.COLUMN_DISPLAY_NAME, e.name)
            add(
                DocumentsContract.Document.COLUMN_FLAGS,
                DocumentsContract.Document.FLAG_SUPPORTS_WRITE or
                    DocumentsContract.Document.FLAG_SUPPORTS_DELETE or
                    DocumentsContract.Document.FLAG_SUPPORTS_RENAME,
            )
            add(
                DocumentsContract.Document.COLUMN_MIME_TYPE,
                if (e.isDir) DocumentsContract.Document.MIME_TYPE_DIR else MimeTypes.forFileName(e.name),
            )
            add(DocumentsContract.Document.COLUMN_SIZE, e.originalSize)
            add(DocumentsContract.Document.COLUMN_LAST_MODIFIED, e.mtimeSecs * 1000)
        }
    }

    private fun rootDocumentCursor(projection: Array<out String>?): Cursor {
        val cursor = MatrixCursor(resolveProjection(projection, DEFAULT_DOCUMENT_PROJECTION))
        cursor.newRow().apply {
            add(DocumentsContract.Document.COLUMN_DOCUMENT_ID, DocumentIds.ROOT_DOCUMENT_ID)
            add(DocumentsContract.Document.COLUMN_DISPLAY_NAME, "Vault")
            add(DocumentsContract.Document.COLUMN_MIME_TYPE, DocumentsContract.Document.MIME_TYPE_DIR)
            add(DocumentsContract.Document.COLUMN_SIZE, 0)
            add(DocumentsContract.Document.COLUMN_LAST_MODIFIED, System.currentTimeMillis())
        }
        return cursor
    }

    private fun entryCursor(
        projection: Array<out String>?,
        entryId: Long,
        name: String,
        isDir: Boolean,
        size: Long,
        mtimeSecs: Long,
    ): Cursor {
        val cursor = MatrixCursor(resolveProjection(projection, DEFAULT_DOCUMENT_PROJECTION))
        cursor.newRow().apply {
            add(DocumentsContract.Document.COLUMN_DOCUMENT_ID, DocumentIds.encode(entryId))
            add(DocumentsContract.Document.COLUMN_DISPLAY_NAME, name)
            add(
                DocumentsContract.Document.COLUMN_MIME_TYPE,
                if (isDir) DocumentsContract.Document.MIME_TYPE_DIR else MimeTypes.forFileName(name),
            )
            add(DocumentsContract.Document.COLUMN_SIZE, size)
            add(DocumentsContract.Document.COLUMN_LAST_MODIFIED, mtimeSecs * 1000)
        }
        return cursor
    }

    private fun emptyDocumentCursor(projection: Array<out String>?): Cursor =
        MatrixCursor(resolveProjection(projection, DEFAULT_DOCUMENT_PROJECTION))

    private fun resolveProjection(requested: Array<out String>?, fallback: Array<String>): Array<String> =
        if (requested.isNullOrEmpty()) fallback else requested as Array<String>

    companion object {
        private val DEFAULT_ROOT_PROJECTION = arrayOf(
            DocumentsContract.Root.COLUMN_ROOT_ID,
            DocumentsContract.Root.COLUMN_DOCUMENT_ID,
            DocumentsContract.Root.COLUMN_TITLE,
            DocumentsContract.Root.COLUMN_FLAGS,
            DocumentsContract.Root.COLUMN_ICON,
        )
        private val DEFAULT_DOCUMENT_PROJECTION = arrayOf(
            DocumentsContract.Document.COLUMN_DOCUMENT_ID,
            DocumentsContract.Document.COLUMN_DISPLAY_NAME,
            DocumentsContract.Document.COLUMN_MIME_TYPE,
            DocumentsContract.Document.COLUMN_SIZE,
            DocumentsContract.Document.COLUMN_LAST_MODIFIED,
            DocumentsContract.Document.COLUMN_FLAGS,
        )
    }
}