(function ($) {

    "use strict";

    var $input = $('#keyword');
    var $dropdown = $('#searchSuggestions');
    var debounceTimer;
    // set in fragments/header.html: the edit form for admins, the book page for readers
    var bookUrl = $dropdown.data('book-url') || '/bookdetails/BOOK_ID';

    if (!$input.length || !$dropdown.length) {
        return;
    }

    // position of the suggestion picked with the arrow keys; -1 = none
    var activeIndex = -1;

    function hideDropdown() {
        activeIndex = -1;
        $dropdown.empty().hide();
    }

    function setActive(index) {
        var $items = $dropdown.children('.search-suggestion-item');
        activeIndex = index;
        $items.removeClass('active');
        if (index >= 0) {
            $items.eq(index).addClass('active')[0].scrollIntoView({block: 'nearest'});
        }
    }

    function renderSuggestions(books) {
        activeIndex = -1;
        $dropdown.empty();

        if (!books.length) {
            hideDropdown();
            return;
        }

        books.slice(0, 5).forEach(function (book) {
            var authorNames = (book.authorInBooks || []).map(function (author) {
                return author.name;
            }).join(', ');

            var $item = $('<li>').addClass('search-suggestion-item');
            var $link = $('<a>').attr('href', bookUrl.replace('BOOK_ID', book.id));
            $link.append($('<span>').addClass('search-suggestion-title').text(book.bookTitle));
            if (authorNames) {
                $link.append($('<span>').addClass('search-suggestion-author').text(authorNames));
            }
            $item.append($link);
            $dropdown.append($item);
        });

        $dropdown.show();
    }

    $input.on('input', function () {
        var keyword = $input.val().trim();

        clearTimeout(debounceTimer);

        if (!keyword) {
            hideDropdown();
            return;
        }

        debounceTimer = setTimeout(function () {
            $.get('/api/books/suggestions', {keyword: keyword})
                .done(renderSuggestions)
                .fail(hideDropdown);
        }, 300);
    });

    $(document).on('click', function (event) {
        if (!$(event.target).closest('.search-wrapper').length) {
            hideDropdown();
        }
    });

    $input.on('keydown', function (event) {
        var count = $dropdown.children('.search-suggestion-item').length;

        if (event.key === 'Escape') {
            hideDropdown();
        } else if (count && (event.key === 'ArrowDown' || event.key === 'ArrowUp')) {
            // keep the text cursor where it is; wrap round at either end of the list
            event.preventDefault();
            if (event.key === 'ArrowDown') {
                setActive((activeIndex + 1) % count);
            } else {
                setActive(activeIndex <= 0 ? count - 1 : activeIndex - 1);
            }
        } else if (event.key === 'Enter' && activeIndex >= 0) {
            // open the picked book instead of submitting the search form
            event.preventDefault();
            window.location.href = $dropdown.find('.search-suggestion-item.active a').attr('href');
        }
    });

})(jQuery);
