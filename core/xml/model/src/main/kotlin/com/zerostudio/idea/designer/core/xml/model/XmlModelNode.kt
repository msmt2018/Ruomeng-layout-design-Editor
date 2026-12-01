package com.zerostudio.idea.designer.core.xml.model

data class XmlModelNode(
    val stableId: String,
    val elementName: String,
    val attributes: List<XmlModelAttribute>,
    val children: List<XmlModelNode>,
    val sourceStart: Int = 0,
    val sourceEndExclusive: Int = 0
)

data class XmlModelAttribute(
    val qualifiedName: String,
    val value: String,
    val sourceStart: Int,
    val sourceEndExclusive: Int
)
