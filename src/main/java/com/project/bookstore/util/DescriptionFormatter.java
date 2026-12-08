package com.project.bookstore.util;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.nodes.Entities;
import org.jsoup.nodes.Node;
import org.jsoup.nodes.TextNode;
import org.jsoup.safety.Safelist;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Book descriptions are stored as a small, safe subset of HTML: paragraphs ({@code <p>}), optionally
 * indented ({@code <blockquote>}), with bold/italic/underline and line breaks inside them.
 * Whatever the admin form's editor (or a paste, or plain text) produces is brought to that shape here,
 * so a description always shows as it was arranged and never carries scripts, styles or other markup.
 */
public final class DescriptionFormatter {

    // elements that start a new paragraph
    private static final Set<String> BLOCKS = Set.of(
            "p", "div", "li", "ul", "ol", "h1", "h2", "h3", "h4", "h5", "h6");
    private static final String INDENT = "blockquote";
    private static final String LINE_BREAK = "<br>";

    // formatting kept inside a paragraph, by the tag it is stored as
    private static final Set<String> INLINE = Set.of("b", "i", "u", "strong", "em");

    private static final Safelist STORED_TAGS = Safelist.none()
            .addTags("p", INDENT, "br", "b", "i", "u", "strong", "em");

    private static final Pattern HAS_BLOCK_MARKUP =
            Pattern.compile("(?i)<\\s*(p|div|br|blockquote|li|h[1-6])\\b");
    private static final Pattern BLANK_LINE = Pattern.compile("\\n[ \\t]*\\n\\s*");
    private static final Pattern WHITESPACE = Pattern.compile("[\\s\\u00A0]+");

    private static final Document.OutputSettings COMPACT = new Document.OutputSettings().prettyPrint(false);

    private DescriptionFormatter() {
    }

    /**
     * The description as it is stored. Plain text becomes paragraphs at its blank lines (a single line
     * break stays a line break); editor HTML keeps its paragraphs, indents and bold/italic/underline.
     * Empty lines, spaces used as indents and every other tag or attribute are dropped.
     * Returns "" when nothing readable is left, so a description of only empty lines counts as blank.
     */
    public static String toHtml(String raw) {
        if (raw == null) {
            return null;
        }
        var source = raw.replace("\r\n", "\n").replace('\r', '\n');
        if (!HAS_BLOCK_MARKUP.matcher(source).find()) {
            source = plainTextToParagraphs(source);
        }

        final var paragraphs = new Paragraphs();
        collect(Jsoup.parseBodyFragment(source).body(), paragraphs, false);
        paragraphs.end();

        // parsing once more balances any tag a paragraph break cut in two, and is the safety net
        return Jsoup.clean(paragraphs.html(), "", STORED_TAGS, COMPACT).trim();
    }

    /** The description without any markup, on one line: for cards that show only its first lines. */
    public static String toPlainText(String html) {
        if (html == null) {
            return "";
        }
        return WHITESPACE.matcher(Jsoup.parseBodyFragment(html).text()).replaceAll(" ").trim();
    }

    private static String plainTextToParagraphs(String text) {
        final var html = new StringBuilder();
        for (String paragraph : BLANK_LINE.split(text.strip())) {
            html.append("<p>").append(paragraph.strip().replace("\n", LINE_BREAK)).append("</p>");
        }
        return html.toString();
    }

    private static void collect(Node parent, Paragraphs paragraphs, boolean indented) {
        for (Node child : parent.childNodes()) {
            if (child instanceof TextNode text) {
                paragraphs.text(text.getWholeText());
            } else if (child instanceof Element element) {
                final var tag = element.normalName();
                if (tag.equals("br")) {
                    paragraphs.lineBreak();
                } else if (tag.equals(INDENT) || BLOCKS.contains(tag)) {
                    paragraphs.end();
                    paragraphs.indented = indented || tag.equals(INDENT);
                    collect(element, paragraphs, paragraphs.indented);
                    paragraphs.end();
                    paragraphs.indented = indented;
                } else if (INLINE.contains(tag)) {
                    paragraphs.markup("<" + tag + ">");
                    collect(element, paragraphs, indented);
                    paragraphs.markup("</" + tag + ">");
                } else if (!tag.equals("script") && !tag.equals("style")) {
                    collect(element, paragraphs, indented); // span, font, a...: keep the text only
                }
            }
        }
    }

    /** Builds the paragraphs one at a time; an empty one is never kept. */
    private static final class Paragraphs {
        private final List<String> done = new ArrayList<>();
        private final List<Boolean> doneIndented = new ArrayList<>();
        private StringBuilder current = new StringBuilder();
        private boolean indented;

        void text(String text) {
            var collapsed = WHITESPACE.matcher(text).replaceAll(" ");
            if (endsWithBreakOrIsEmpty() && collapsed.startsWith(" ")) {
                collapsed = collapsed.substring(1); // no leading space on a line
            }
            current.append(Entities.escape(collapsed));
        }

        void markup(String tag) {
            current.append(tag);
        }

        // two line breaks in a row are an empty line: that ends the paragraph
        void lineBreak() {
            if (current.toString().endsWith(LINE_BREAK)) {
                end();
            } else {
                current.append(LINE_BREAK);
            }
        }

        void end() {
            var html = current.toString().trim();
            while (html.startsWith(LINE_BREAK)) {
                html = html.substring(LINE_BREAK.length()).trim();
            }
            while (html.endsWith(LINE_BREAK)) {
                html = html.substring(0, html.length() - LINE_BREAK.length()).trim();
            }
            if (!Jsoup.parseBodyFragment(html).text().isBlank()) {
                done.add(html);
                doneIndented.add(indented);
            }
            current = new StringBuilder();
        }

        String html() {
            final var html = new StringBuilder();
            for (int i = 0; i < done.size(); i++) {
                final var paragraph = "<p>" + done.get(i) + "</p>";
                html.append(doneIndented.get(i) ? "<" + INDENT + ">" + paragraph + "</" + INDENT + ">" : paragraph);
                html.append('\n');
            }
            return html.toString();
        }

        private boolean endsWithBreakOrIsEmpty() {
            final var soFar = current.toString();
            return soFar.isEmpty() || soFar.endsWith(LINE_BREAK);
        }
    }
}
