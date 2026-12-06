/*
 * Admin book form: suggests existing authors while typing in Author(s).
 *
 * Only the name being typed is searched for, i.e. the part between the commas around the cursor
 * ("Dan Brown, Colle" searches for "Colle"). From 2 characters on, the names come from
 * GET <data-suggest-url>?q=... (a JSON array of names). Picking one, by click or with
 * ArrowUp/ArrowDown + Enter, replaces the typed part with the exact name; the "input" event that
 * follows lets js/author-bios.js add that author's bio box and fill in their bio.
 */
(function () {
    'use strict';

    var input = document.getElementById('authorNames');
    var dropdown = document.getElementById('authorSuggestions');
    if (!input || !dropdown) {
        return;
    }

    var suggestUrl = dropdown.getAttribute('data-suggest-url');
    var debounceTimer;
    var latestRequest = 0;

    // Where the name under the cursor starts and ends in the field, and what it is.
    function currentPart() {
        var value = input.value;
        var caret = input.selectionStart == null ? value.length : input.selectionStart;
        var start = value.lastIndexOf(',', caret - 1) + 1;
        var end = value.indexOf(',', caret);
        if (end === -1) {
            end = value.length;
        }
        return {start: start, end: end, text: value.slice(start, end).trim().replace(/\s+/g, ' ')};
    }

    function otherNames(part) {
        var before = input.value.slice(0, part.start);
        var after = input.value.slice(part.end);
        return (before + ',' + after).split(',')
            .map(function (name) { return name.trim().replace(/\s+/g, ' ').toLowerCase(); })
            .filter(Boolean);
    }

    function items() {
        return Array.prototype.slice.call(dropdown.querySelectorAll('.search-suggestion-item'));
    }

    function hide() {
        dropdown.innerHTML = '';
        dropdown.style.display = 'none';
    }

    function setActive(index) {
        items().forEach(function (item, i) {
            item.classList.toggle('active', i === index);
        });
    }

    function activeIndex() {
        return items().findIndex(function (item) {
            return item.classList.contains('active');
        });
    }

    function pick(name) {
        var part = currentPart();
        var before = input.value.slice(0, part.start).replace(/\s*$/, '');
        var after = input.value.slice(part.end);
        var prefix = before ? before + ' ' : '';
        // at the end of the field, add ", " so the next author can be typed straight away
        var suffix = after ? after : ', ';

        input.value = prefix + name + suffix;
        var caret = prefix.length + name.length + (after ? 0 : suffix.length);
        input.setSelectionRange(caret, caret);
        hide();
        input.focus();
        input.dispatchEvent(new Event('input', {bubbles: true})); // author-bios.js syncs the bio boxes
    }

    function render(names) {
        dropdown.innerHTML = '';
        if (!names.length) {
            hide();
            return;
        }
        names.forEach(function (name) {
            var item = document.createElement('li');
            item.className = 'search-suggestion-item';
            item.setAttribute('role', 'option');

            var link = document.createElement('a');
            link.href = '#';
            var title = document.createElement('span');
            title.className = 'search-suggestion-title';
            title.textContent = name;
            link.appendChild(title);

            // mousedown would take the focus away from the field before the click lands
            link.addEventListener('mousedown', function (event) { event.preventDefault(); });
            link.addEventListener('click', function (event) {
                event.preventDefault();
                pick(name);
            });

            item.appendChild(link);
            dropdown.appendChild(item);
        });
        dropdown.style.display = 'block';
    }

    function suggest() {
        var part = currentPart();
        if (part.text.length < 2) {
            hide();
            return;
        }
        var alreadyListed = otherNames(part);
        var request = ++latestRequest;

        fetch(suggestUrl + '?q=' + encodeURIComponent(part.text), {headers: {'Accept': 'application/json'}})
            .then(function (response) {
                // not the login page an expired session is redirected to
                var type = response.headers.get('Content-Type') || '';
                if (!response.ok || response.redirected || type.indexOf('application/json') === -1) {
                    return [];
                }
                return response.json();
            })
            .then(function (names) {
                if (request !== latestRequest) {
                    return; // an answer for an older keystroke arrived late
                }
                render(names.filter(function (name) {
                    // nothing to suggest if the name is already complete, or already in the field
                    // compared ignoring case, like the server: "dan brown" is Dan Brown
                    return name.toLowerCase() !== part.text.toLowerCase()
                        && alreadyListed.indexOf(name.toLowerCase()) === -1;
                }));
            })
            .catch(hide);
    }

    input.addEventListener('input', function () {
        clearTimeout(debounceTimer);
        debounceTimer = setTimeout(suggest, 300);
    });

    input.addEventListener('keydown', function (event) {
        var count = items().length;
        if (!count) {
            return;
        }
        var index = activeIndex();
        if (event.key === 'ArrowDown') {
            event.preventDefault();
            setActive((index + 1) % count);
        } else if (event.key === 'ArrowUp') {
            event.preventDefault();
            setActive(index <= 0 ? count - 1 : index - 1);
        } else if (event.key === 'Enter' && index !== -1) {
            event.preventDefault(); // pick the name instead of submitting the form
            pick(items()[index].textContent);
        } else if (event.key === 'Escape') {
            hide();
        }
    });

    input.addEventListener('blur', hide);
})();
