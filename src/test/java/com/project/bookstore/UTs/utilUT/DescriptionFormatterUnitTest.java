package com.project.bookstore.UTs.utilUT;

import com.project.bookstore.util.DescriptionFormatter;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Book descriptions are stored as clean paragraphs: whatever is typed, pasted or sent by the editor
 * comes out as {@code <p>} blocks with only bold/italic/underline, line breaks and indents kept.
 */
class DescriptionFormatterUnitTest {

    @Test
    void toHtml_wrapsPlainTextInAParagraph() {
        assertThat(DescriptionFormatter.toHtml("A description")).isEqualTo("<p>A description</p>");
    }

    @Test
    void toHtml_startsANewParagraphAtEachBlankLine_andKeepsSingleLineBreaks() {
        assertThat(DescriptionFormatter.toHtml("First line\nsecond line\r\n\r\n\n  Second paragraph  "))
                .isEqualTo("<p>First line<br>second line</p>\n<p>Second paragraph</p>");
    }

    @Test
    void toHtml_turnsTheEditorsDivsIntoParagraphs_andDropsEmptyLinesAndSpaceIndents() {
        final var fromEditor = "&nbsp; &nbsp;First <b>bold</b> paragraph.&nbsp;"
                + "<div><br></div><div>&nbsp; &nbsp;Second paragraph.</div><p><br></p>";

        assertThat(DescriptionFormatter.toHtml(fromEditor))
                .isEqualTo("<p>First <b>bold</b> paragraph.</p>\n<p>Second paragraph.</p>");
    }

    @Test
    void toHtml_treatsTwoLineBreaksInARowAsAParagraphBreak() {
        assertThat(DescriptionFormatter.toHtml("<p>One<br><br>Two<br>still two</p>"))
                .isEqualTo("<p>One</p>\n<p>Two<br>still two</p>");
    }

    @Test
    void toHtml_keepsIndentedParagraphs() {
        assertThat(DescriptionFormatter.toHtml(
                "<p>Normal</p><blockquote style=\"margin: 0 0 0 40px\"><p>Indented</p></blockquote>"))
                .isEqualTo("<p>Normal</p>\n<blockquote><p>Indented</p></blockquote>");
    }

    @Test
    void toHtml_removesScriptsAttributesAndUnknownTags_butKeepsTheirText() {
        final var unsafe = "<p onclick=\"steal()\">Hello <a href=\"javascript:steal()\">there</a>"
                + "<script>steal()</script> <span style=\"color:red\"><i>you</i></span></p><img src=x onerror=steal()>";

        assertThat(DescriptionFormatter.toHtml(unsafe)).isEqualTo("<p>Hello there <i>you</i></p>");
    }

    @Test
    void toHtml_escapesTextThatLooksLikeMarkup() {
        assertThat(DescriptionFormatter.toHtml("Tom & Jerry: 2 < 3")).isEqualTo("<p>Tom &amp; Jerry: 2 &lt; 3</p>");
    }

    @Test
    void toHtml_isBlankWhenOnlyEmptyLinesAreLeft_soTheFormRejectsIt() {
        assertThat(DescriptionFormatter.toHtml("<p><br></p><div>&nbsp;</div>")).isEmpty();
        assertThat(DescriptionFormatter.toHtml("  \n\n ")).isEmpty();
        assertThat(DescriptionFormatter.toHtml(null)).isNull();
    }

    @Test
    void toHtml_leavesAnAlreadyStoredDescriptionUnchanged() {
        final var stored = DescriptionFormatter.toHtml("One <u>two</u>\n\nThree é “quoted”");

        assertThat(stored).isEqualTo("<p>One <u>two</u></p>\n<p>Three é “quoted”</p>");
        assertThat(DescriptionFormatter.toHtml(stored)).isEqualTo(stored);
    }

    @Test
    void toPlainText_dropsTheMarkup_andPutsASpaceBetweenParagraphs() {
        assertThat(DescriptionFormatter.toPlainText("<p>One <b>two</b></p>\n<blockquote><p>Three &amp; four</p></blockquote>"))
                .isEqualTo("One two Three & four");
        assertThat(DescriptionFormatter.toPlainText(null)).isEmpty();
    }
}
