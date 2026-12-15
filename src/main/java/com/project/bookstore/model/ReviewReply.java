package com.project.bookstore.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Duration;
import java.time.LocalDateTime;

/**
 * A reader's reply to a review. Replies are one level deep: they answer a review, not each other.
 * Deleting the review (or its book) deletes its replies too (ON DELETE CASCADE in the database).
 */
@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "review_reply")
public class ReviewReply {

    /** How long after posting its author may still change a reply, e.g. to fix a typo. */
    public static final Duration EDIT_WINDOW = Duration.ofMinutes(15);

    /** The most characters a reply may have (the column is varchar(1000)). */
    public static final int MAX_LENGTH = 1000;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    Long id;

    /** The review this answers; a review is identified by its author and its book. */
    @ManyToOne(optional = false)
    @JoinColumns({
            @JoinColumn(name = "review_user_id", referencedColumnName = "user_id"),
            @JoinColumn(name = "review_book_id", referencedColumnName = "book_id")})
    Feedback review;

    @ManyToOne(optional = false)
    @JoinColumn(name = "user_id")
    User author;

    @Column(name = "text", nullable = false, length = MAX_LENGTH)
    String text;

    @Column(name = "created_at", nullable = false)
    LocalDateTime createdAt;

    /** When the text was last changed; null if never. */
    @Column(name = "edited_at")
    LocalDateTime editedAt;

    /** The last moment its author may still change it. */
    public LocalDateTime getEditableUntil() {
        return createdAt.plus(EDIT_WINDOW);
    }
}
