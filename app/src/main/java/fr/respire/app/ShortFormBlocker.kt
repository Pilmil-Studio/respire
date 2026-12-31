package fr.respire.app

import android.accessibilityservice.AccessibilityService
import android.graphics.Rect
import android.os.Build
import android.os.SystemClock
import android.view.accessibility.AccessibilityNodeInfo
import android.view.accessibility.AccessibilityWindowInfo

/**
 * Repère le lecteur plein écran des Reels (Instagram, Facebook), des Shorts (YouTube),
 * de TikTok et de Snapchat Spotlight à partir des identifiants techniques des vues (ou, pour
 * Facebook dont les identifiants sont masqués, de libellés d'accessibilité vérifiés, voir
 * [FacebookReels]), puis fait « retour ». Le reste de l'appli reste utilisable.
 *
 * Seuls ces identifiants et libellés sont consultés, uniquement dans ces applis, uniquement si
 * l'option correspondante est active. Rien n'est envoyé : le diagnostic reste local et ne
 * contient aucun texte saisi ni contenu de publication.
 *
 * Le blocage repose uniquement sur des listes fermées d'identifiants et marqueurs structurels
 * connus, jamais sur une exploration heuristique libre.
 */
object ShortFormBlocker {

    const val INSTAGRAM = "com.instagram.android"
    const val YOUTUBE = "com.google.android.youtube"
    const val FACEBOOK = "com.facebook.katana"
    const val FACEBOOK_LITE = "com.facebook.lite"
    const val TIKTOK = "com.zhiliaoapp.musically"
    const val TIKTOK_TRILL = "com.ss.android.ugc.trill"
    const val TIKTOK_LITE = "com.zhiliaoapp.musically.go"
    const val SNAPCHAT = "com.snapchat.android"

    val FACEBOOK_PACKAGES = setOf(FACEBOOK, FACEBOOK_LITE)
    val TIKTOK_PACKAGES = setOf(TIKTOK, TIKTOK_TRILL, TIKTOK_LITE)

    val PACKAGES = setOf(
        INSTAGRAM,
        YOUTUBE,
        FACEBOOK,
        FACEBOOK_LITE,
        TIKTOK,
        TIKTOK_TRILL,
        TIKTOK_LITE,
        SNAPCHAT,
    )

    // Ne jamais inclure reel_viewer_root : sur Instagram ce sont les Stories, pas les Reels.
    private val reelsIds = setOf(
        "clips_viewer_view_pager",
        "clips_video_container",
        "clips_viewer_container",
        "clips_viewer_fragment",
        "clips_viewer_root",
        "clips_swipe_refresh_container",
    )

    private val shortsIds = setOf(
        "reel_recycler",
        "reel_player_page_container",
        "reel_watch_fragment_root",
        "reel_watch_player",
        "shorts_player",
        "reel_player_overlay_container",
        "reel_vod_player_container",
    )

    /** Facebook masque ses identifiants de vues : la détection passe par [FacebookReels]. */
    private val facebookReelsIds = emptySet<String>()

    private val tiktokDirectIds = setOf(
        "vertical_view_pager",
        "feed_view_pager",
        "detail_view_pager",
        "tiktok_feed_pager",
    )

    private val tiktokPagerIds = setOf("view_pager", "player_view")

    private val tiktokFeedMarkers = setOf(
        "digg_layout",
        "like_layout",
        "comment_layout",
        "share_layout",
        "music_title",
    )

    private val tiktokNegativeIds = setOf(
        "chat_message_list",
        "im_input_edit_text",
        "record_button",
    )

    private val snapchatDirectIds = setOf(
        "spotlight_feed_container",
        "spotlight_opera_container",
        "spotlight_player_container",
        "spotlight_view_pager",
        "df_spotlight_container",
    )

    private const val SNAPCHAT_OPERA_PAGE = "opera_page_view"

    private val snapchatSpotlightMarkers = setOf(
        "spotlight_action_bar",
        "spotlight_feed_header",
    )

    private val snapchatNegativeIds = setOf(
        "chat_input_text_field",
        "chat_message_list",
        "conversation_container",
        "camera_capture_button",
    )

    /** Reel ouvert depuis une conversation Instagram : on le laisse passer. */
    private val dmIds = listOf("sender_username_or_fullname", "reply_bar_edittext")
    private val instagramDmThreadIds = setOf("direct_thread_content", "row_thread_composer_edittext")

    /** Présents quand on regarde un direct ou une vidéo classique YouTube : jamais de blocage. */
    private val youtubeNegativeIds = setOf(
        "immersive_live_player",
        "live_chat_content",
        "live_chat_text_field_bar",
        "watch_player_overlay",
        "movie_and_show_upsell",
    )

    /** Le lecteur doit couvrir au moins 70 % de la hauteur (évite les vignettes de l'accueil). */
    private const val MIN_COVER = 0.7f
    private const val INPUT_ZONE_FROM = 0.6f
    private const val MAX_NODES = 1500
    private const val WIDE_COVER = 40
    private const val MAX_DESCRIPTIONS = 40
    private const val MAX_DESC_LEN = 60
    private const val EDIT_TEXT_CLASS = "android.widget.EditText"

    data class Result(
        val blocked: Boolean,
        val windows: Int,
        val method: String,
        val nodes: Int,
        val durationMs: Long,
        /** Identifiants intéressants vus, avec leur couverture en % : « reel_recycler 98% ». */
        val seen: List<String>,
        val reason: String,
        /** Nœuds qui portent un identifiant (exploration seulement). */
        val withId: Int = 0,
        /** Facebook, exploration seulement : libellés d'éléments d'interface vus, tronqués. */
        val descriptions: List<String> = emptyList(),
    )

    fun knownIds(pkg: String): Set<String> = when {
        pkg == INSTAGRAM -> reelsIds
        pkg == YOUTUBE -> shortsIds
        pkg in FACEBOOK_PACKAGES -> facebookReelsIds
        pkg in TIKTOK_PACKAGES -> tiktokDirectIds
        pkg == SNAPCHAT -> snapchatDirectIds
        else -> emptySet()
    }

    /** Fenêtres de l'appli visée ; à défaut, la fenêtre active. */
    fun roots(
        service: AccessibilityService,
        pkg: String,
        onTreeError: () -> Unit = {},
    ): List<AccessibilityNodeInfo> {
        val fromWindows = try {
            service.windows
                .filter { it.type == AccessibilityWindowInfo.TYPE_APPLICATION }
                .mapNotNull { it.root }
                .filter { it.packageName?.toString() == pkg }
        } catch (e: RuntimeException) {
            onTreeError()
            emptyList()
        }
        if (fromWindows.isNotEmpty()) return fromWindows
        val active = service.rootInActiveWindow ?: return emptyList()
        return if (active.packageName?.toString() == pkg) listOf(active) else emptyList()
    }

    internal fun coversEnough(visible: Boolean, nodeHeight: Int, rootHeight: Int): Boolean =
        visible && nodeHeight >= rootHeight.coerceAtLeast(1) * MIN_COVER

    /** Recherche rapide par identifiants connus. Renvoie l'identifiant trouvé, ou null. */
    fun quickMatch(roots: List<AccessibilityNodeInfo>, pkg: String): String? {
        if (pkg in FACEBOOK_PACKAGES) return facebookMatch(roots)
        val rect = Rect()
        for (root in roots) {
            val height = rootHeight(root)
            for (id in knownIds(pkg)) {
                val nodes = root.findAccessibilityNodeInfosByViewId("$pkg:id/$id") ?: continue
                val hit = nodes.any { n ->
                    n.isVisibleToUser && run {
                        n.getBoundsInScreen(rect)
                        coversEnough(true, rect.height(), height)
                    }
                }
                recycleNodes(nodes, root)
                if (hit) return id
            }
        }
        if (pkg in TIKTOK_PACKAGES || pkg == SNAPCHAT) {
            val snapshots = roots.map { ShortFormNodes.fromAndroid(it, MAX_NODES) }
            return matchSnapshots(snapshots, pkg)
        }
        return null
    }

    /** Analyse pure d'instantanés d'arbre (testable sur la JVM sans appareil ni émulateur). */
    fun scanSnapshots(
        roots: List<NodeSnapshot>,
        pkg: String,
        explore: Boolean = false,
        durationMs: Long = 0L,
    ): Result {
        if (roots.isEmpty()) {
            return evaluateScan(0, null, null, dm = false, negative = false, durationMs = 0)
        }
        val match = matchSnapshots(roots, pkg)
        val full = if (match == null && explore) fullScanSnapshots(roots, pkg) else null
        val dm = match != null && isDirectMessageSnapshots(roots, pkg)
        val negative = match != null && hasNegativeSnapshots(roots, pkg)
        return evaluateScan(
            windows = roots.size,
            match = match,
            full = full,
            dm = dm,
            negative = negative,
            durationMs = durationMs,
        )
    }

    internal fun matchSnapshots(roots: List<NodeSnapshot>, pkg: String): String? = when {
        pkg == INSTAGRAM -> matchCoveringId(roots, reelsIds)
        pkg == YOUTUBE -> matchCoveringId(roots, shortsIds)
        pkg in FACEBOOK_PACKAGES -> matchFacebookSnapshots(roots)
        pkg in TIKTOK_PACKAGES -> matchTikTokSnapshots(roots)
        pkg == SNAPCHAT -> matchSnapchatSnapshots(roots)
        else -> null
    }

    private fun matchCoveringId(roots: List<NodeSnapshot>, targetIds: Set<String>): String? {
        for (root in roots) {
            val rootH = root.bounds.height.coerceAtLeast(1)
            for (node in flatten(root)) {
                val id = node.shortId ?: continue
                if (id in targetIds && coversEnough(node.visible, node.bounds.height, rootH)) {
                    return id
                }
            }
        }
        return null
    }

    private fun matchTikTokSnapshots(roots: List<NodeSnapshot>): String? {
        matchCoveringId(roots, tiktokDirectIds)?.let { return it }
        for (root in roots) {
            val rootH = root.bounds.height.coerceAtLeast(1)
            val all = flatten(root)
            val pager = all.firstOrNull { node ->
                node.shortId in tiktokPagerIds && coversEnough(node.visible, node.bounds.height, rootH)
            } ?: continue
            val hasFeedMarker = all.any { it.visible && it.shortId in tiktokFeedMarkers }
            if (hasFeedMarker) return "${pager.shortId}+feed"
        }
        return null
    }

    private fun matchSnapchatSnapshots(roots: List<NodeSnapshot>): String? {
        matchCoveringId(roots, snapchatDirectIds)?.let { return it }
        for (root in roots) {
            val rootH = root.bounds.height.coerceAtLeast(1)
            val all = flatten(root)
            val hasOperaPage = all.any { node ->
                node.shortId == SNAPCHAT_OPERA_PAGE && coversEnough(node.visible, node.bounds.height, rootH)
            }
            if (!hasOperaPage) continue
            val spotlightActive = all.any { node ->
                node.visible && (
                    node.shortId in snapchatSpotlightMarkers ||
                        (node.shortId == "ngs_spotlight_icon" && node.selected) ||
                        (node.selected && node.contentDescription == "Spotlight")
                    )
            }
            if (spotlightActive) return "$SNAPCHAT_OPERA_PAGE+spotlight"
        }
        return null
    }

    private fun matchFacebookSnapshots(roots: List<NodeSnapshot>): String? {
        for (root in roots) {
            val screen = root.bounds.toFacebookBox()
            val candidates = ArrayList<FacebookReels.FbNode>()
            val inputs = ArrayList<FacebookReels.Box>()

            fun walk(node: NodeSnapshot, ancestorHeights: List<Int>) {
                val h = node.bounds.height
                val cover = (ancestorHeights.takeLast(3) + h).maxOrNull() ?: h
                if (FacebookReels.mainLabel(node.contentDescription) != null) {
                    candidates.add(
                        FacebookReels.FbNode(
                            description = node.contentDescription,
                            visible = node.visible,
                            bounds = node.bounds.toFacebookBox(),
                            coverHeight = cover,
                        ),
                    )
                }
                if (node.visible && node.className == EDIT_TEXT_CLASS) {
                    inputs.add(node.bounds.toFacebookBox())
                }
                val nextAncestors = (ancestorHeights + h).takeLast(3)
                for (child in node.children) walk(child, nextAncestors)
            }

            walk(root, emptyList())
            if (candidates.isEmpty()) continue
            val hit = FacebookReels.detect(candidates, screen) { inputs }
            if (hit != null) return "desc:$hit"
        }
        return null
    }

    private fun isDirectMessageSnapshots(roots: List<NodeSnapshot>, pkg: String): Boolean {
        if (pkg != INSTAGRAM) return false
        val visibleIds = roots.flatMap { flatten(it) }
            .filter { it.visible }
            .mapNotNull { it.shortId }
            .toSet()
        return dmIds.all { it in visibleIds } || instagramDmThreadIds.any { it in visibleIds }
    }

    private fun hasNegativeSnapshots(roots: List<NodeSnapshot>, pkg: String): Boolean {
        val visibleNodes = roots.flatMap { flatten(it) }.filter { it.visible }
        val visibleIds = visibleNodes.mapNotNull { it.shortId }.toSet()
        return when {
            pkg == YOUTUBE -> youtubeNegativeIds.any { it in visibleIds }
            pkg in TIKTOK_PACKAGES ->
                tiktokNegativeIds.any { it in visibleIds } ||
                    hasBottomInput(roots)
            pkg == SNAPCHAT ->
                snapchatNegativeIds.any { it in visibleIds } ||
                    visibleNodes.any { it.shortId == "ngs_camera_icon" && it.selected } ||
                    hasBottomInput(roots)
            else -> false
        }
    }

    private fun hasBottomInput(roots: List<NodeSnapshot>): Boolean = roots.any { root ->
        val zoneTop = root.bounds.top + root.bounds.height * INPUT_ZONE_FROM
        flatten(root).any { node ->
            node.visible &&
                (node.className == EDIT_TEXT_CLASS || node.editable) &&
                (node.bounds.top + node.bounds.bottom) / 2f >= zoneTop
        }
    }

    private fun fullScanSnapshots(roots: List<NodeSnapshot>, pkg: String): FullScan {
        val fallback = when {
            pkg == INSTAGRAM -> "clips_viewer"
            pkg in TIKTOK_PACKAGES -> "view_pager"
            pkg == SNAPCHAT -> "spotlight"
            else -> "reel"
        }
        val wide = pkg in FACEBOOK_PACKAGES
        val seen = LinkedHashMap<String, Int>()
        var match: String? = null
        var count = 0
        var withId = 0
        val descriptions = LinkedHashSet<String>()
        for (root in roots) {
            val height = root.bounds.height.coerceAtLeast(1)
            val screen = root.bounds.toFacebookBox()
            for (node in flatten(root)) {
                if (count >= MAX_NODES) break
                count++
                if (wide && descriptions.size < MAX_DESCRIPTIONS) {
                    noteSnapshotDescription(node, screen, descriptions)
                }
                val id = node.shortId
                if (id != null && node.visible) {
                    withId++
                    val lower = id.lowercase()
                    val cover = node.bounds.height * 100 / height
                    val named = "reel" in lower || "short" in lower || "clips" in lower ||
                        "spotlight" in lower || "view_pager" in lower || (wide && "video" in lower)
                    if (named || (wide && cover >= WIDE_COVER)) {
                        if ((seen[id] ?: -1) < cover) seen[id] = cover
                        if (match == null && cover >= MIN_COVER * 100 && fallback in lower) match = id
                    }
                }
            }
        }
        val top = seen.entries.sortedByDescending { it.value }.take(25)
        return FullScan(match, top.map { "${it.key} ${it.value}%" }, count, withId, descriptions.toList())
    }

    private fun noteSnapshotDescription(
        node: NodeSnapshot,
        screen: FacebookReels.Box,
        out: MutableSet<String>,
    ) {
        if (!node.visible || node.editable || node.className == EDIT_TEXT_CLASS) return
        val d = node.contentDescription?.trim()?.takeIf { it.isNotEmpty() } ?: return
        val b = node.bounds.toFacebookBox()
        val centred = b.contains((screen.left + screen.right) / 2, (screen.top + screen.bottom) / 2)
        val large = b.height * 100 >= screen.height * WIDE_COVER || b.width * 2 >= screen.width
        if (centred || large) out.add(d.replace('\n', ' ').take(MAX_DESC_LEN))
    }

    private fun flatten(root: NodeSnapshot): List<NodeSnapshot> {
        val out = ArrayList<NodeSnapshot>()
        val queue = ArrayDeque<NodeSnapshot>()
        queue.add(root)
        while (queue.isNotEmpty() && out.size < MAX_NODES) {
            val current = queue.removeFirst()
            out.add(current)
            for (child in current.children) queue.add(child)
        }
        return out
    }

    /**
     * Facebook : cherche les libellés connus (la recherche par texte d'Android couvre aussi la
     * description d'accessibilité), puis laisse [FacebookReels.detect] trancher sur le libellé exact,
     * la position et la couverture. Renvoie « desc:libellé », ou null.
     */
    private fun facebookMatch(roots: List<AccessibilityNodeInfo>): String? {
        for (root in roots) {
            val screen = boxOf(root)
            val candidates = ArrayList<FacebookReels.FbNode>()
            for (label in FacebookReels.allLabels) {
                val found = root.findAccessibilityNodeInfosByText(label) ?: continue
                for (n in found) {
                    if (FacebookReels.mainLabel(n.contentDescription?.toString()) == null) continue
                    candidates.add(
                        FacebookReels.FbNode(
                            description = n.contentDescription?.toString(),
                            visible = n.isVisibleToUser,
                            bounds = boxOf(n),
                            coverHeight = coverHeight(n),
                        ),
                    )
                }
                recycleNodes(found, root)
            }
            if (candidates.isEmpty()) continue
            val hit = FacebookReels.detect(candidates, screen) { visibleInputs(root) }
            if (hit != null) return "desc:$hit"
        }
        return null
    }

    private fun boxOf(n: AccessibilityNodeInfo): FacebookReels.Box {
        val r = Rect()
        n.getBoundsInScreen(r)
        return FacebookReels.Box(r.left, r.top, r.right, r.bottom)
    }

    /** Plus grande hauteur parmi le nœud et ses trois ancêtres les plus proches. */
    private fun coverHeight(n: AccessibilityNodeInfo): Int {
        var best = boxOf(n).height
        var cur: AccessibilityNodeInfo? = n.parent
        var depth = 0
        while (cur != null && depth < 3) {
            best = maxOf(best, boxOf(cur).height)
            val next = cur.parent
            recycleNode(cur)
            cur = next
            depth++
        }
        cur?.let { recycleNode(it) }
        return best
    }

    /** Champs de saisie visibles (EditText) : seulement leurs bornes, jamais leur contenu. */
    private fun visibleInputs(root: AccessibilityNodeInfo): List<FacebookReels.Box> {
        val out = ArrayList<FacebookReels.Box>()
        var count = 0
        val queue = ArrayDeque<AccessibilityNodeInfo>()
        queue.add(root)
        try {
            while (queue.isNotEmpty() && count < MAX_NODES) {
                val node = queue.removeFirst()
                try {
                    count++
                    if (node.isVisibleToUser && node.className?.toString() == EDIT_TEXT_CLASS) {
                        out.add(boxOf(node))
                    }
                    for (i in 0 until node.childCount) node.getChild(i)?.let { queue.add(it) }
                } finally {
                    if (node !== root) recycleNode(node)
                }
            }
        } finally {
            while (queue.isNotEmpty()) {
                val remaining = queue.removeFirst()
                if (remaining !== root) recycleNode(remaining)
            }
        }
        return out
    }

    fun hasNegative(roots: List<AccessibilityNodeInfo>, pkg: String): Boolean {
        if (pkg == YOUTUBE) {
            return youtubeNegativeIds.any { id ->
                roots.any { root ->
                    val nodes = root.findAccessibilityNodeInfosByViewId("$pkg:id/$id") ?: return@any false
                    val hit = nodes.any { it.isVisibleToUser }
                    recycleNodes(nodes, root)
                    hit
                }
            }
        }
        if (pkg in TIKTOK_PACKAGES || pkg == SNAPCHAT) {
            return hasNegativeSnapshots(roots.map { ShortFormNodes.fromAndroid(it, MAX_NODES) }, pkg)
        }
        return false
    }

    fun isDirectMessage(roots: List<AccessibilityNodeInfo>, pkg: String): Boolean {
        if (pkg != INSTAGRAM) return false
        val hasClassicDm = dmIds.all { id ->
            roots.any { root ->
                val nodes = root.findAccessibilityNodeInfosByViewId("$pkg:id/$id") ?: return@any false
                val hit = nodes.any { it.isVisibleToUser }
                recycleNodes(nodes, root)
                hit
            }
        }
        if (hasClassicDm) return true
        return instagramDmThreadIds.any { id ->
            roots.any { root ->
                val nodes = root.findAccessibilityNodeInfosByViewId("$pkg:id/$id") ?: return@any false
                val hit = nodes.any { it.isVisibleToUser }
                recycleNodes(nodes, root)
                hit
            }
        }
    }

    /** Exploration complète de l'arbre (lente). Sert uniquement au diagnostic. */
    data class FullScan(
        val match: String?,
        val seen: List<String>,
        val nodes: Int,
        val withId: Int,
        val descriptions: List<String> = emptyList(),
    )

    fun fullScan(roots: List<AccessibilityNodeInfo>, pkg: String): FullScan =
        fullScanSnapshots(roots.map { ShortFormNodes.fromAndroid(it, MAX_NODES) }, pkg)

    @Suppress("DEPRECATION")
    private fun recycleNode(node: AccessibilityNodeInfo) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            node.recycle()
        }
    }

    private fun recycleNodes(nodes: List<AccessibilityNodeInfo>, root: AccessibilityNodeInfo) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            for (n in nodes) {
                if (n !== root) {
                    @Suppress("DEPRECATION")
                    n.recycle()
                }
            }
        }
    }

    /** Décision pure d'analyse à partir des résultats d'extraction d'arbre. */
    internal fun evaluateScan(
        windows: Int,
        match: String?,
        full: FullScan?,
        dm: Boolean,
        negative: Boolean,
        durationMs: Long,
    ): Result {
        if (windows <= 0) {
            return Result(false, 0, "-", 0, 0, emptyList(), "aucune fenêtre lisible")
        }
        val method = if (full != null) "exploration" else "rapide"
        val seen = full?.seen ?: emptyList()
        val nodes = full?.nodes ?: 0
        val withId = full?.withId ?: 0
        val descriptions = full?.descriptions ?: emptyList()
        val candidate = full?.match
        val reason = when {
            match == null && candidate != null -> "lecteur non trouvé (candidat non utilisé : $candidate)"
            match == null -> "lecteur non trouvé"
            dm -> "Reel ouvert depuis un message, laissé passer"
            negative -> "direct, vidéo classique, message ou caméra, laissé passer"
            else -> "lecteur détecté via $match"
        }
        return Result(
            blocked = match != null && !dm && !negative,
            windows = windows,
            method = method,
            nodes = nodes,
            durationMs = durationMs,
            seen = seen,
            reason = reason,
            withId = withId,
            descriptions = descriptions,
        )
    }

    /** Analyse complète utilisée par le service : rapide d'abord, exploration si demandé. */
    fun scan(roots: List<AccessibilityNodeInfo>, pkg: String, explore: Boolean): Result {
        val start = SystemClock.uptimeMillis()
        if (roots.isEmpty()) {
            return evaluateScan(0, null, null, dm = false, negative = false, durationMs = 0)
        }
        val match = quickMatch(roots, pkg)
        val full = if (match == null && explore) fullScan(roots, pkg) else null
        val dm = match != null && isDirectMessage(roots, pkg)
        val negative = match != null && hasNegative(roots, pkg)
        return evaluateScan(
            windows = roots.size,
            match = match,
            full = full,
            dm = dm,
            negative = negative,
            durationMs = SystemClock.uptimeMillis() - start,
        )
    }

    private fun rootHeight(root: AccessibilityNodeInfo): Int {
        val r = Rect()
        root.getBoundsInScreen(r)
        return r.height().coerceAtLeast(1)
    }

    fun goBack(service: AccessibilityService) {
        service.performGlobalAction(AccessibilityService.GLOBAL_ACTION_BACK)
    }
}
