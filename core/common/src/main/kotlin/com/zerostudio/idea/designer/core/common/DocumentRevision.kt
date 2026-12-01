package com.zerostudio.idea.designer.core.common

@JvmInline
value class DocumentRevision(val value: Long) {
    init {
        require(value >= 0L) { "Document revision cannot be negative." }
    }

    fun next(): DocumentRevision = DocumentRevision(value + 1L)
}
