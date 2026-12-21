package fr.respire.app

/**
 * Filtre pur des transitions de premier plan pour [PauseService].
 * Utilise une horloge monotone (elapsedRealtime) pour l'anti-rebond et ne met à jour
 * [currentPackage] que lorsque la transition est acceptée (évite d'ignorer la cible
 * après un rejet par anti-rebond lors d'un aller-retour rapide A -> B -> A).
 */
internal class ForegroundGate(
    private val debounceMs: Long = DEFAULT_DEBOUNCE_MS,
) {
    var currentPackage: String? = null
        private set

    private var screenSuspended = false
    private val lastTrigger = HashMap<String, Long>()

    fun onScreenOff() {
        screenSuspended = true
    }

    fun shouldScheduleScreenResume(canCount: Boolean): Boolean =
        screenSuspended && canCount

    fun shouldProcessWindow(pkg: String): Boolean =
        pkg != currentPackage || screenSuspended

    fun isNewPackage(pkg: String): Boolean =
        pkg != currentPackage

    fun clearScreenSuspended() {
        screenSuspended = false
    }

    fun acceptForeground(pkg: String) {
        currentPackage = pkg
    }

    fun tryTrigger(pkg: String, elapsedMs: Long): Boolean {
        val previous = lastTrigger[pkg]
        if (previous != null && elapsedMs - previous < debounceMs) {
            currentPackage = null
            return false
        }
        lastTrigger[pkg] = elapsedMs
        currentPackage = pkg
        return true
    }

    companion object {
        const val DEFAULT_DEBOUNCE_MS = 1500L
    }
}
