/*
 * Light / dark ("Dusk Reader") colour switch in the navbar.
 *
 * The choice is stored in localStorage under "vb-theme" and applied as
 * <html data-theme="dusk">; css/theme.css swaps its colour variables for that
 * attribute. A tiny inline script at the top of fragments/header.html applies the
 * saved choice before the page paints, so this file only handles the button.
 */
(function () {
    var STORAGE_KEY = 'vb-theme';
    var DARK = 'dusk';
    var root = document.documentElement;
    var button = document.getElementById('themeToggle');
    if (!button) return;

    function isDark() {
        return root.getAttribute('data-theme') === DARK;
    }

    // keep the icon and the screen-reader label in step with the current theme
    function updateButton() {
        var dark = isDark();
        var label = dark ? 'Switch to light mode' : 'Switch to dark mode';
        button.setAttribute('aria-label', label);
        button.setAttribute('title', label);
        button.querySelector('.fa').className = 'fa ' + (dark ? 'fa-sun-o' : 'fa-moon-o');
    }

    button.addEventListener('click', function () {
        if (isDark()) {
            root.removeAttribute('data-theme');
        } else {
            root.setAttribute('data-theme', DARK);
        }
        try {
            localStorage.setItem(STORAGE_KEY, isDark() ? DARK : 'light');
        } catch (e) {
            // private browsing can block storage: the switch still works for this page
        }
        updateButton();
    });

    updateButton();
})();
