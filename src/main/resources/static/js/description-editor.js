/* The description editor of the admin book form (templates/admin/book-form.html).
   Enter starts a real paragraph, pasted text arrives as clean paragraphs, and the result is
   copied into the hidden "description" field on submit. The server tidies it once more
   (util/DescriptionFormatter), so this only has to make the editor show what will be saved. */
(function () {

    "use strict";

    var editor = document.getElementById('descriptionEditor');
    var field = document.getElementById('description');
    var form = document.getElementById('bookForm');

    if (!editor || !field || !form) {
        return;
    }

    function escapeHtml(text) {
        return text.replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;');
    }

    // a blank line starts a new paragraph; a single line break stays a line break
    function textToParagraphs(text) {
        return text.replace(/\r\n?/g, '\n').trim().split(/\n[ \t]*\n\s*/)
            .map(function (paragraph) {
                return paragraph.trim();
            })
            .filter(function (paragraph) {
                return paragraph.length > 0;
            })
            .map(function (paragraph) {
                return '<p>' + escapeHtml(paragraph).replace(/\n/g, '<br>') + '</p>';
            })
            .join('');
    }

    function isEmpty() {
        return editor.textContent.trim() === '';
    }

    // typing into an empty editor would otherwise produce text outside any paragraph
    function startFirstParagraph() {
        if (!isEmpty()) {
            return;
        }
        editor.innerHTML = '<p><br></p>';
        var range = document.createRange();
        range.setStart(editor.firstChild, 0);
        range.collapse(true);
        var selection = window.getSelection();
        selection.removeAllRanges();
        selection.addRange(range);
    }

    editor.addEventListener('focus', function () {
        // Enter makes a <p> instead of the browser's default <div>
        document.execCommand('defaultParagraphSeparator', false, 'p');
        startFirstParagraph();
    });

    editor.addEventListener('input', startFirstParagraph);

    // paste as plain text, so no fonts, colours or layout come along from the page it was copied from
    editor.addEventListener('paste', function (event) {
        var text = (event.clipboardData || window.clipboardData).getData('text');
        event.preventDefault();
        if (!text.trim()) {
            return;
        }
        var paragraphs = textToParagraphs(text);
        var singleLine = paragraphs.indexOf('<br>') < 0 && paragraphs.lastIndexOf('<p>') === 0;
        // one line goes in where the cursor is; several paragraphs are inserted as paragraphs
        document.execCommand('insertHTML', false, singleLine ? escapeHtml(text.trim()) : paragraphs);
    });

    form.addEventListener('submit', function () {
        field.value = isEmpty() ? '' : editor.innerHTML;
    });

})();
