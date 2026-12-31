package fr.respire.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Jeux de fixtures d'arbres d'accessibilité ([NodeSnapshot]) couvrant les cas positifs
 * et les faux-positifs évités sur Instagram, YouTube, Facebook, TikTok et Snapchat.
 */
class ShortFormFixturesTest {

    private val screen = NodeBounds(0, 0, 1080, 2400)
    private val full = NodeBounds(0, 0, 1080, 2400)
    private val shelf = NodeBounds(0, 800, 1080, 1640) // 35 % de la hauteur
    private val smallCard = NodeBounds(300, 1000, 800, 1400)
    private val bottomInput = NodeBounds(40, 2120, 1040, 2320)
    private val topSearch = NodeBounds(40, 120, 1040, 260)

    private fun root(vararg children: NodeSnapshot) = NodeSnapshot(
        viewId = "android:id/content",
        bounds = screen,
        children = children.toList(),
    )

    private fun node(
        id: String? = null,
        cls: String? = null,
        desc: String? = null,
        bounds: NodeBounds = full,
        visible: Boolean = true,
        editable: Boolean = false,
        selected: Boolean = false,
        children: List<NodeSnapshot> = emptyList(),
    ) = NodeSnapshot(
        viewId = id,
        className = cls,
        contentDescription = desc,
        visible = visible,
        editable = editable,
        selected = selected,
        bounds = bounds,
        children = children,
    )

    // ---- Instagram Reels ---------------------------------------------------

    @Test
    fun instagram_fullScreenReels_isBlocked() {
        val tree = root(node(id = "${ShortFormBlocker.INSTAGRAM}:id/clips_viewer_view_pager"))
        val result = ShortFormBlocker.scanSnapshots(listOf(tree), ShortFormBlocker.INSTAGRAM)
        assertTrue(result.blocked)
        assertTrue(result.reason.contains("clips_viewer_view_pager"))
    }

    @Test
    fun instagram_newReelsContainerId_isBlocked() {
        val tree = root(node(id = "${ShortFormBlocker.INSTAGRAM}:id/clips_swipe_refresh_container"))
        val result = ShortFormBlocker.scanSnapshots(listOf(tree), ShortFormBlocker.INSTAGRAM)
        assertTrue(result.blocked)
    }

    @Test
    fun instagram_exploreThumbnailUnder70Percent_isAllowed() {
        val tree = root(node(id = "${ShortFormBlocker.INSTAGRAM}:id/clips_video_container", bounds = shelf))
        assertFalse(ShortFormBlocker.scanSnapshots(listOf(tree), ShortFormBlocker.INSTAGRAM).blocked)
    }

    @Test
    fun instagram_reelFromDirectMessage_isAllowed() {
        val tree = root(
            node(id = "${ShortFormBlocker.INSTAGRAM}:id/clips_viewer_container"),
            node(id = "${ShortFormBlocker.INSTAGRAM}:id/sender_username_or_fullname", bounds = topSearch),
            node(id = "${ShortFormBlocker.INSTAGRAM}:id/reply_bar_edittext", bounds = bottomInput),
        )
        assertFalse(ShortFormBlocker.scanSnapshots(listOf(tree), ShortFormBlocker.INSTAGRAM).blocked)
    }

    @Test
    fun instagram_directThreadComposer_isAllowed() {
        val tree = root(
            node(id = "${ShortFormBlocker.INSTAGRAM}:id/clips_viewer_container"),
            node(id = "${ShortFormBlocker.INSTAGRAM}:id/direct_thread_content", bounds = full),
        )
        assertFalse(ShortFormBlocker.scanSnapshots(listOf(tree), ShortFormBlocker.INSTAGRAM).blocked)
    }

    @Test
    fun instagram_storiesViewerRoot_isAllowed() {
        val tree = root(node(id = "${ShortFormBlocker.INSTAGRAM}:id/reel_viewer_root"))
        assertFalse(ShortFormBlocker.scanSnapshots(listOf(tree), ShortFormBlocker.INSTAGRAM).blocked)
    }

    // ---- YouTube Shorts ----------------------------------------------------

    @Test
    fun youtube_fullScreenShorts_isBlocked() {
        val tree = root(node(id = "${ShortFormBlocker.YOUTUBE}:id/reel_player_overlay_container"))
        val result = ShortFormBlocker.scanSnapshots(listOf(tree), ShortFormBlocker.YOUTUBE)
        assertTrue(result.blocked)
    }

    @Test
    fun youtube_homeShortsShelf_isAllowed() {
        val tree = root(node(id = "${ShortFormBlocker.YOUTUBE}:id/reel_recycler", bounds = shelf))
        assertFalse(ShortFormBlocker.scanSnapshots(listOf(tree), ShortFormBlocker.YOUTUBE).blocked)
    }

    @Test
    fun youtube_liveStreamOrClassicVideo_isAllowed() {
        val liveTree = root(
            node(id = "${ShortFormBlocker.YOUTUBE}:id/reel_recycler"),
            node(id = "${ShortFormBlocker.YOUTUBE}:id/live_chat_content", bounds = shelf),
        )
        val classicTree = root(
            node(id = "${ShortFormBlocker.YOUTUBE}:id/reel_watch_player"),
            node(id = "${ShortFormBlocker.YOUTUBE}:id/watch_player_overlay", bounds = full),
        )
        assertFalse(ShortFormBlocker.scanSnapshots(listOf(liveTree), ShortFormBlocker.YOUTUBE).blocked)
        assertFalse(ShortFormBlocker.scanSnapshots(listOf(classicTree), ShortFormBlocker.YOUTUBE).blocked)
    }

    @Test
    fun youtube_invisibleShortsNode_isAllowed() {
        val tree = root(node(id = "${ShortFormBlocker.YOUTUBE}:id/shorts_player", visible = false))
        assertFalse(ShortFormBlocker.scanSnapshots(listOf(tree), ShortFormBlocker.YOUTUBE).blocked)
    }

    // ---- Facebook Reels ----------------------------------------------------

    @Test
    fun facebook_reelsTabDetails_isBlocked() {
        val tree = root(node(desc = "Reels tab details", bounds = smallCard))
        val result = ShortFormBlocker.scanSnapshots(listOf(tree), ShortFormBlocker.FACEBOOK)
        assertTrue(result.blocked)
        assertEquals("lecteur détecté via desc:Reels tab details", result.reason)
    }

    @Test
    fun facebook_reelDetailsWithFullAncestor_isBlocked() {
        val tree = root(
            node(
                bounds = full,
                children = listOf(node(desc = "Reel details", bounds = smallCard)),
            ),
        )
        assertTrue(ShortFormBlocker.scanSnapshots(listOf(tree), ShortFormBlocker.FACEBOOK).blocked)
    }

    @Test
    fun facebook_smallCardWithoutLargeAncestor_isAllowed() {
        val tree = root(
            node(
                bounds = smallCard,
                children = listOf(node(desc = "Reel details", bounds = smallCard)),
            ),
        )
        assertFalse(ShortFormBlocker.scanSnapshots(listOf(tree), ShortFormBlocker.FACEBOOK).blocked)
    }

    @Test
    fun facebook_commentInputAtBottom_isAllowed() {
        val tree = root(
            node(desc = "Reels tab details", bounds = full),
            node(cls = "android.widget.EditText", bounds = bottomInput, editable = true),
        )
        assertFalse(ShortFormBlocker.scanSnapshots(listOf(tree), ShortFormBlocker.FACEBOOK).blocked)
    }

    @Test
    fun facebook_unknownLanguageLabel_isAllowed() {
        val tree = root(node(desc = "Détails du Reel", bounds = full))
        assertFalse(ShortFormBlocker.scanSnapshots(listOf(tree), ShortFormBlocker.FACEBOOK).blocked)
    }

    // ---- TikTok ------------------------------------------------------------

    @Test
    fun tiktok_forYouVerticalFeed_isBlocked() {
        val tree = root(node(id = "${ShortFormBlocker.TIKTOK}:id/vertical_view_pager"))
        assertTrue(ShortFormBlocker.scanSnapshots(listOf(tree), ShortFormBlocker.TIKTOK).blocked)
    }

    @Test
    fun tiktok_genericPagerWithFeedOverlay_isBlocked() {
        val tree = root(
            node(id = "${ShortFormBlocker.TIKTOK_TRILL}:id/view_pager"),
            node(id = "${ShortFormBlocker.TIKTOK_TRILL}:id/digg_layout", bounds = smallCard),
        )
        val result = ShortFormBlocker.scanSnapshots(listOf(tree), ShortFormBlocker.TIKTOK_TRILL)
        assertTrue(result.blocked)
        assertTrue(result.reason.contains("view_pager+feed"))
    }

    @Test
    fun tiktok_directMessageOrCamera_isAllowed() {
        val dmTree = root(
            node(id = "${ShortFormBlocker.TIKTOK}:id/feed_view_pager"),
            node(id = "${ShortFormBlocker.TIKTOK}:id/im_input_edit_text", bounds = bottomInput),
        )
        val cameraTree = root(
            node(id = "${ShortFormBlocker.TIKTOK}:id/vertical_view_pager"),
            node(id = "${ShortFormBlocker.TIKTOK}:id/record_button", bounds = bottomInput),
        )
        assertFalse(ShortFormBlocker.scanSnapshots(listOf(dmTree), ShortFormBlocker.TIKTOK).blocked)
        assertFalse(ShortFormBlocker.scanSnapshots(listOf(cameraTree), ShortFormBlocker.TIKTOK).blocked)
    }

    @Test
    fun tiktok_profileGridWithoutFullScreenPlayer_isAllowed() {
        val tree = root(
            node(id = "${ShortFormBlocker.TIKTOK}:id/view_pager", bounds = shelf),
            node(id = "${ShortFormBlocker.TIKTOK}:id/like_layout", bounds = smallCard),
        )
        assertFalse(ShortFormBlocker.scanSnapshots(listOf(tree), ShortFormBlocker.TIKTOK).blocked)
    }

    // ---- Snapchat Spotlight ------------------------------------------------

    @Test
    fun snapchat_spotlightContainer_isBlocked() {
        val tree = root(node(id = "${ShortFormBlocker.SNAPCHAT}:id/spotlight_feed_container"))
        assertTrue(ShortFormBlocker.scanSnapshots(listOf(tree), ShortFormBlocker.SNAPCHAT).blocked)
    }

    @Test
    fun snapchat_operaPageWithSelectedSpotlightTab_isBlocked() {
        val tree = root(
            node(id = "${ShortFormBlocker.SNAPCHAT}:id/opera_page_view"),
            node(
                id = "${ShortFormBlocker.SNAPCHAT}:id/ngs_spotlight_icon",
                bounds = bottomInput,
                selected = true,
            ),
        )
        val result = ShortFormBlocker.scanSnapshots(listOf(tree), ShortFormBlocker.SNAPCHAT)
        assertTrue(result.blocked)
        assertTrue(result.reason.contains("opera_page_view+spotlight"))
    }

    @Test
    fun snapchat_friendStoriesWithoutSpotlightMarker_isAllowed() {
        val tree = root(
            node(id = "${ShortFormBlocker.SNAPCHAT}:id/opera_page_view"),
            node(
                id = "${ShortFormBlocker.SNAPCHAT}:id/ngs_spotlight_icon",
                bounds = bottomInput,
                selected = false,
            ),
        )
        assertFalse(ShortFormBlocker.scanSnapshots(listOf(tree), ShortFormBlocker.SNAPCHAT).blocked)
    }

    @Test
    fun snapchat_chatOrCamera_isAllowed() {
        val chatTree = root(
            node(id = "${ShortFormBlocker.SNAPCHAT}:id/spotlight_opera_container"),
            node(id = "${ShortFormBlocker.SNAPCHAT}:id/chat_input_text_field", bounds = bottomInput),
        )
        val cameraTree = root(
            node(id = "${ShortFormBlocker.SNAPCHAT}:id/opera_page_view"),
            node(id = "${ShortFormBlocker.SNAPCHAT}:id/ngs_spotlight_icon", selected = true),
            node(id = "${ShortFormBlocker.SNAPCHAT}:id/camera_capture_button", bounds = bottomInput),
        )
        assertFalse(ShortFormBlocker.scanSnapshots(listOf(chatTree), ShortFormBlocker.SNAPCHAT).blocked)
        assertFalse(ShortFormBlocker.scanSnapshots(listOf(cameraTree), ShortFormBlocker.SNAPCHAT).blocked)
    }
}
