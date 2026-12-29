package com.waghitech.bloodfile.provider

import com.waghitech.bloodfile.vault.ROOT_ENTRY_ID

object DocumentIds {
    const val ROOT_DOCUMENT_ID = ROOT_ENTRY_ID.toString()

    fun encode(entryId: Long): String = entryId.toString()

    fun decode(documentId: String): Long? = documentId.toLongOrNull()
}