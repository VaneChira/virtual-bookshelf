(function ($) {

    "use strict";

    // The book page's reviews tab lists 5 reviews at a time (fragments/reviews.html).
    // "Show more reviews" fetches the next 5 and puts them where the button was; the "Sort"
    // menu fetches the first 5 in the chosen order and replaces the list. The page itself is
    // never reloaded, so the reviews tab stays open.
    //
    // The chosen order is also written into the address (?reviewSort=...): book-progress-ajax.js
    // reloads that address after a review is added or deleted, so the list keeps its order.

    var LIST = '#reviewList';

    function loadReviews(sort, page) {
        var url = $(LIST).attr('data-reviews-url') +
            '?sort=' + encodeURIComponent(sort) + '&page=' + encodeURIComponent(page);
        return fetch(url, {credentials: 'same-origin', cache: 'no-store'}).then(function (response) {
            // a redirect means the session ran out and this is the login page, not reviews
            if (!response.ok || response.redirected) {
                throw new Error('Could not load reviews: ' + response.status);
            }
            return response.text();
        });
    }

    $(document).on('click', '.vb-reviews-more', function () {
        var $button = $(this);
        if ($button.prop('disabled')) {
            return;
        }
        $button.prop('disabled', true).text('Loading…');

        loadReviews($(LIST).attr('data-sort'), $button.attr('data-next-page')).then(function (html) {
            $button.closest('.vb-reviews-more-row').replaceWith(html);
        }).catch(function () {
            $button.prop('disabled', false).text('Could not load more reviews. Try again');
        });
    });

    $(document).on('click', '.vb-review-sort-option', function (event) {
        event.preventDefault();
        var $option = $(this);
        var sort = $option.attr('data-sort');

        loadReviews(sort, 0).then(function (html) {
            $(LIST).html(html).attr('data-sort', sort);
            $('#reviewSortLabel').text($option.text());
            $('.vb-review-sort-option').removeClass('active');
            $option.addClass('active');

            var address = new URL(window.location.href);
            address.searchParams.set('reviewSort', sort);
            window.history.replaceState(null, '', address);
        }).catch(function () {
            // the link itself opens the page in that order
            window.location.href = $option.attr('href');
        });
    });

    // --- replies under a review (fragments/reviews.html, repliesSection)

    function toggleLabel($replies) {
        if ($replies.hasClass('open')) {
            return 'Hide replies';
        }
        var count = parseInt($replies.attr('data-count'), 10) || 0;
        if (count === 0) {
            return 'Reply';
        }
        return count === 1 ? 'Show 1 reply' : 'Show ' + count + ' replies';
    }

    $(document).on('click', '.vb-replies-toggle', function () {
        var $replies = $(this).closest('.vb-replies').toggleClass('open');
        $(this).text(toggleLabel($replies));
        // with nobody to read yet, the point of opening is to write the first reply
        if ($replies.hasClass('open') && $replies.attr('data-count') === '0') {
            $replies.find('.vb-reply-add-form textarea').trigger('focus');
        }
    });

    $(document).on('click', '.vb-reply-edit-toggle', function () {
        $(this).closest('.vb-reply').addClass('editing').find('.vb-reply-edit-form textarea').trigger('focus');
    });

    $(document).on('click', '.vb-reply-edit-cancel', function () {
        $(this).closest('.vb-reply').removeClass('editing');
    });

    // Posting, editing and deleting answer with the review's replies section as it is now
    // (ReviewReplyController); it replaces the old one. A refused reply answers with the reason
    // as plain text, shown under the form.
    $(document).on('submit', '.vb-reply-form', function (event) {
        event.preventDefault();
        var form = this;
        var $form = $(form);
        if ($form.data('submitting')) {
            return;
        }
        $form.data('submitting', true);
        var $buttons = $form.find('button').prop('disabled', true);
        // every reply form has its own spot for the reason a submit was refused
        var $error = $form.find('.vb-form-error').text('');

        function release() {
            $form.data('submitting', false);
            $buttons.prop('disabled', false);
        }

        fetch($form.attr('action'), {
            method: 'POST',
            body: new FormData(form),
            credentials: 'same-origin'
        }).then(function (response) {
            if (response.redirected) {
                // the session ran out; the login page is what came back
                window.location.reload();
                return;
            }
            if (!response.ok) {
                var isText = (response.headers.get('Content-Type') || '').indexOf('text/plain') === 0;
                return (isText ? response.text() : Promise.resolve('')).then(function (reason) {
                    $error.text(reason || 'That could not be saved. Please try again.');
                    release();
                });
            }
            return response.text().then(function (html) {
                $form.closest('.vb-replies').replaceWith(html);
            });
        }).catch(function () {
            $error.text('That could not be saved. Please try again.');
            release();
        });
    });

})(jQuery);
