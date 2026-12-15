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

})(jQuery);
