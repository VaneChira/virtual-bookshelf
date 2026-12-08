(function ($) {

    "use strict";

    // These forms used to reload the whole page after posting. The reload reset the
    // Bootstrap tabs to the default pane and dropped the scroll position, so a review
    // written from inside #reviews vanished from view behind the "Author's bio" tab.
    // Instead, post the form, fetch the current page again in the background and swap
    // in only the parts a submit can change. The tab and scroll position are never lost
    // because the page itself is never left.

    // What a submit can change, and where it lives on the page. Each is replaced as a
    // whole except #reviews, whose contents are swapped so the pane keeps the
    // active/show classes the user's current tab gave it.
    var BOOK_SECTION = 'section.mb-5';
    var REVIEWS_TAB = '#reviews-tab';
    var REVIEWS_PANE = '#reviews';

    function fetchCurrentPage() {
        return fetch(window.location.href, {
            credentials: 'same-origin',
            cache: 'no-store'
        }).then(function (response) {
            if (!response.ok) {
                throw new Error('Could not reload the page content: ' + response.status);
            }
            return response.text();
        }).then(function (html) {
            return new DOMParser().parseFromString(html, 'text/html');
        });
    }

    function swapContent(freshDoc) {
        var $freshSection = $(freshDoc).find(BOOK_SECTION).first();
        var $freshTab = $(freshDoc).find(REVIEWS_TAB);
        var $freshPane = $(freshDoc).find(REVIEWS_PANE);

        var $section = $(BOOK_SECTION).first();
        var $tab = $(REVIEWS_TAB);
        var $pane = $(REVIEWS_PANE);

        // Not the page we expected, e.g. the session ran out and the fetch landed on the
        // login page: let a real reload sort it out rather than half-update this one.
        if (!$freshSection.length || !$freshTab.length || !$freshPane.length ||
            !$section.length || !$tab.length || !$pane.length) {
            return false;
        }

        // Replacing these nodes takes away whatever the browser was using to keep the
        // view steady (scroll anchoring), and it then jumps the page up. Hold the scroll
        // position across the swap ourselves.
        var scrollY = window.scrollY || window.pageYOffset || 0;

        $section.replaceWith($freshSection);
        $tab.text($freshTab.text());
        $pane.empty().append($freshPane.contents());

        // the "See more" toggle measures the description, so it has to be set up again
        // on the new section
        if (typeof window.initBookDescriptionToggle === 'function') {
            window.initBookDescriptionToggle($freshSection);
        }

        window.scrollTo(0, scrollY);
        return true;
    }

    // Where a form shows why its submit was refused (only the page-number form has one).
    var FORM_ERROR = '.vb-form-error';

    // The server's reason comes as plain text (BookDetailsViewController#pageNotAccepted);
    // anything else, such as an error page, gets a general message instead.
    function showError(form, response) {
        var $error = $(form).find(FORM_ERROR);
        if (!$error.length) {
            return;
        }
        var isText = (response.headers.get('Content-Type') || '').indexOf('text/plain') === 0;
        return (isText ? response.text() : Promise.resolve('')).then(function (reason) {
            $error.text(reason || 'That could not be saved. Please try again.');
        });
    }

    // an earlier reason no longer applies once the value is being changed
    $(document).on('input', '.ajax-stay-form', function () {
        $(this).find(FORM_ERROR).text('');
    });

    $(document).on('submit', '.ajax-stay-form', function (event) {
        event.preventDefault();

        var form = this;
        if ($(form).data('submitting')) {
            return;
        }
        $(form).data('submitting', true);

        var $buttons = $(form).find('button, input[type="submit"]').prop('disabled', true);
        function release() {
            $(form).data('submitting', false);
            $buttons.prop('disabled', false);
        }

        $(form).find(FORM_ERROR).text('');

        fetch($(form).attr('action'), {
            method: 'POST',
            body: new FormData(form),
            credentials: 'same-origin'
        }).then(function (response) {
            if (!response.ok && !response.redirected) {
                // the change was refused: leave the page as it is and say why
                release();
                return showError(form, response);
            }
            return fetchCurrentPage().then(function (freshDoc) {
                if (!swapContent(freshDoc)) {
                    window.location.reload();
                    return;
                }
                // on success the form has usually been replaced, so this only matters
                // when it lives outside the swapped parts
                release();
            });
        }).catch(function () {
            window.location.reload();
        });
    });

})(jQuery);
