package fr.respire.app

import android.graphics.Rect
import android.os.Build
import android.view.accessibility.AccessibilityNodeInfo

/**
 * Rectangle d'écran en pixels (même convention que [Rect] : right et bottom exclus).
 */
data class NodeBounds(
    val left: Int,
    val top: Int,
    val right: Int,
    val bottom: Int,
) {
    val width: Int get() = (right - left).coerceAtLeast(0)
    val height: Int get() = (bottom - top).coerceAtLeast(0)

    fun contains(x: Int, y: Int): Boolean = x in left until right && y in top until bottom

    fun toFacebookBox(): FacebookReels.Box = FacebookReels.Box(left, top, right, bottom)
}

/**
 * Instantané pur d'un nœud d'accessibilité, indépendant d'Android pour les tests unitaires.
 * Aucun texte saisi ni contenu de publication n'est copié dans cet objet.
 */
data class NodeSnapshot(
    val viewId: String? = null,
    val className: String? = null,
    val contentDescription: String? = null,
    val visible: Boolean = true,
    val editable: Boolean = false,
    val selected: Boolean = false,
    val bounds: NodeBounds = NodeBounds(0, 0, 0, 0),
    val children: List<NodeSnapshot> = emptyList(),
) {
    val shortId: String? get() = viewId?.substringAfter(":id/")
}

/**
 * Conversion bornée et sans fuite mémoire d'un arbre [AccessibilityNodeInfo] vers [NodeSnapshot].
 */
object ShortFormNodes {

    private const val DEFAULT_MAX_NODES = 1500

    fun fromAndroid(
        root: AccessibilityNodeInfo,
        maxNodes: Int = DEFAULT_MAX_NODES,
        diagnosticFacebook: Boolean = false,
    ): NodeSnapshot {
        var visited = 0

        fun capture(node: AccessibilityNodeInfo, depth: Int): NodeSnapshot {
            visited++
            val rect = Rect()
            node.getBoundsInScreen(rect)
            val children = if (visited < maxNodes && depth < 64 && node.childCount > 0) {
                val list = ArrayList<NodeSnapshot>(minOf(node.childCount, maxNodes - visited))
                for (i in 0 until node.childCount) {
                    if (visited >= maxNodes) break
                    val child = node.getChild(i) ?: continue
                    try {
                        list.add(capture(child, depth + 1))
                    } finally {
                        recycleIfNeeded(child)
                    }
                }
                list
            } else {
                emptyList()
            }
            return NodeSnapshot(
                viewId = node.viewIdResourceName,
                className = node.className?.toString(),
                contentDescription = if (diagnosticFacebook && node.isVisibleToUser && !node.isEditable) {
                    node.contentDescription?.toString()
                } else {
                    null
                },
                visible = node.isVisibleToUser,
                editable = node.isEditable,
                selected = node.isSelected,
                bounds = NodeBounds(rect.left, rect.top, rect.right, rect.bottom),
                children = children,
            )
        }

        return capture(root, 0)
    }

    @Suppress("DEPRECATION")
    private fun recycleIfNeeded(node: AccessibilityNodeInfo) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            node.recycle()
        }
    }
}
