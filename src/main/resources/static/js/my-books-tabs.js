/*
 * My Books page: lets a link open a specific tab, e.g. /mybooks#readingbooks or /mybooks#readbooks
 * (used by the home page's "Bookshelves" counts). Bootstrap tabs ignore the URL on their own,
 * so without this every link landed on "All books".
 *
 * It also writes the open tab back into the URL, so refreshing the page or sharing the link keeps
 * the same tab. replaceState is used so switching tabs does not add browser history entries.
 */
(function ($) {

    "use strict";

    var tabs = $('#advancedTab a[data-toggle="tab"]');

    function tabFor(hash) {
        return hash ? tabs.filter('[href="' + hash + '"]') : $();
    }

    var requested = tabFor(window.location.hash);
    if (requested.length) {
        requested.tab('show');
    }

    tabs.on('shown.bs.tab', function (event) {
        var hash = $(event.target).attr('href');
        if (window.history && window.history.replaceState) {
            window.history.replaceState(null, '', hash);
        }
    });

})(jQuery);
