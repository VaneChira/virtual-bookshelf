/*
 * Admin book form: one "Bio for <author>" box per name typed into Author(s).
 *
 * - Boxes are added/removed as the names change; a box keeps what was typed in it.
 * - Names are split exactly like BookForm.authorNameList() (comma, trim, spaces collapsed, no empties,
 *   no duplicates ignoring case, same order), because the server matches the submitted bios to the
 *   names by position. The boxes are named authorBios[0], authorBios[1]... in that order (indexed names,
 *   so Spring binds each bio as one value even when it contains commas).
 * - For a name with no box yet, the existing author's bio is looked up
 *   (GET <data-lookup-url>?name=...: 200 = bio as plain text, 404 = new author) and filled in,
 *   unless the admin has already started typing in that box.
 * - For a new name, existing authors with a similar name are offered ("Did you mean Colleen Hoover?"),
 *   to catch typos that would otherwise create a second author.
 */
(function () {
    'use strict';

    var namesInput = document.getElementById('authorNames');
    var container = document.getElementById('authorBios');
    if (!namesInput || !container) {
        return;
    }

    var lookupUrl = container.getAttribute('data-lookup-url');
    var suggestionsList = document.getElementById('authorSuggestions');
    var suggestUrl = suggestionsList ? suggestionsList.getAttribute('data-suggest-url') : null;
    var lookups = {}; // name -> Promise of the bio (null when the author doesn't exist)
    var debounceTimer;

    // same as BookForm.normalizeName: trimmed, runs of spaces collapsed
    function normalizeName(name) {
        return name.trim().replace(/\s+/g, ' ');
    }

    // same as BookForm.splitNames: keeps the first spelling of names that differ only in case
    function splitNames(value) {
        var seen = {};
        return value.split(',')
            .map(normalizeName)
            .filter(function (name) {
                var key = name.toLowerCase();
                if (!name || seen[key]) {
                    return false;
                }
                seen[key] = true;
                return true;
            });
    }

    // Existing authors whose name shares a word with this one (e.g. "Colleen Hover" -> "Colleen Hoover").
    function similarAuthors(name) {
        var longestWord = name.split(' ').reduce(function (longest, word) {
            return word.length > longest.length ? word : longest;
        }, '');
        if (!suggestUrl || longestWord.length < 3) {
            return Promise.resolve([]);
        }
        return fetch(suggestUrl + '?q=' + encodeURIComponent(longestWord), {headers: {'Accept': 'application/json'}})
            .then(function (response) {
                var type = response.headers.get('Content-Type') || '';
                return response.ok && !response.redirected && type.indexOf('application/json') !== -1
                    ? response.json() : [];
            })
            .then(function (names) {
                return names.filter(function (other) { return other.toLowerCase() !== name.toLowerCase(); });
            })
            .catch(function () { return []; });
    }

    // Replaces one name in Author(s) with another; author-bios/author-suggestions then update from the input event.
    function replaceName(oldName, newName) {
        namesInput.value = namesInput.value.split(',')
            .map(function (part) {
                return normalizeName(part).toLowerCase() === oldName.toLowerCase() ? newName : normalizeName(part);
            })
            .filter(Boolean)
            .join(', ');
        namesInput.dispatchEvent(new Event('input', {bubbles: true}));
    }

    function offerSimilarAuthors(name, hint) {
        similarAuthors(name).then(function (others) {
            if (!others.length || !hint.isConnected) {
                return;
            }
            hint.textContent = 'New author. Did you mean: ';
            others.slice(0, 3).forEach(function (other, index) {
                var button = document.createElement('button');
                button.type = 'button';
                button.className = 'btn btn-link btn-sm p-0 align-baseline';
                button.textContent = other;
                button.addEventListener('click', function () { replaceName(name, other); });
                if (index > 0) {
                    hint.appendChild(document.createTextNode(', '));
                }
                hint.appendChild(button);
            });
            hint.appendChild(document.createTextNode('? Otherwise it will be added as a new author.'));
        });
    }

    function existingBoxes() {
        var boxes = {};
        container.querySelectorAll('.author-bio').forEach(function (box) {
            boxes[box.getAttribute('data-author')] = box;
        });
        return boxes;
    }

    function createBox(name) {
        var box = document.createElement('div');
        box.className = 'form-group author-bio';
        box.setAttribute('data-author', name);

        var label = document.createElement('label');
        label.className = 'control-label';
        label.textContent = 'Bio for ' + name;

        var textarea = document.createElement('textarea');
        textarea.className = 'form-control author-bio-text';
        textarea.maxLength = 1000;
        textarea.required = true; // a bio is required, like every other field on the form
        textarea.addEventListener('input', function () {
            textarea.setAttribute('data-edited', 'true');
        });

        var hint = document.createElement('small');
        hint.className = 'form-text text-muted';
        hint.textContent = 'Shared by all of this author\'s books.';

        box.appendChild(label);
        box.appendChild(textarea);
        box.appendChild(hint);
        return box;
    }

    function lookupBio(name) {
        if (!lookups[name]) {
            lookups[name] = fetch(lookupUrl + '?name=' + encodeURIComponent(name), {
                headers: {'Accept': 'text/plain'}
            }).then(function (response) {
                // only a real answer from the lookup counts: not a 404, and not the login page
                // that an expired session gets redirected to
                var type = response.headers.get('Content-Type') || '';
                if (!response.ok || response.redirected || type.indexOf('text/plain') === -1) {
                    return null;
                }
                return response.text();
            }).catch(function () {
                delete lookups[name]; // network error: allow a retry on the next change
                return null;
            });
        }
        return lookups[name];
    }

    function fillFromExistingAuthor(name, box) {
        var textarea = box.querySelector('textarea');
        var hint = box.querySelector('small');
        lookupBio(name).then(function (bio) {
            // the box may have been removed meanwhile, or the admin may have started typing
            if (!box.isConnected || textarea.getAttribute('data-edited') || textarea.value) {
                return;
            }
            if (bio === null) {
                hint.textContent = 'New author. Shared by all of their books.';
                offerSimilarAuthors(name, hint);
            } else if (bio === '') {
                hint.textContent = 'Existing author with no bio yet: please add one. It will be shared by all of their books.';
            } else {
                textarea.value = bio;
                hint.textContent = 'Existing author: their current bio. Changes apply to all of their books.';
            }
        });
    }

    function syncBoxes() {
        var boxes = existingBoxes();
        var names = splitNames(namesInput.value);

        names.forEach(function (name) {
            var box = boxes[name];
            if (!box) {
                box = createBox(name);
                fillFromExistingAuthor(name, box);
            }
            container.appendChild(box); // appending an existing box moves it, so the order follows the names
            delete boxes[name];
        });

        Object.keys(boxes).forEach(function (name) {
            boxes[name].remove(); // names that were removed from Author(s)
        });

        // number the boxes in their (new) order: bio i belongs to name i
        container.querySelectorAll('textarea').forEach(function (textarea, index) {
            textarea.name = 'authorBios[' + index + ']';
        });
    }

    namesInput.addEventListener('input', function () {
        clearTimeout(debounceTimer);
        debounceTimer = setTimeout(syncBoxes, 400); // wait until the admin pauses typing
    });

    // Boxes rendered by the server (edit form) already hold the current bio; just line them up with the names.
    syncBoxes();
})();
