package hu.toliver.matutine.ui.theme

/** Web: the `prefers-reduced-motion: reduce` media query. False outside a browser. */
actual fun prefersReducedMotion(): Boolean = browserPrefersReducedMotion()

private fun browserPrefersReducedMotion(): Boolean = js(
    "typeof window !== 'undefined' && typeof window.matchMedia === 'function' && " +
        "window.matchMedia('(prefers-reduced-motion: reduce)').matches",
)
