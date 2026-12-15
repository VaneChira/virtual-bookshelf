package com.project.bookstore.service;

import com.project.bookstore.model.ReviewReply;
import com.project.bookstore.model.User;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Set;

public interface ReviewReplyService {

    /**
     * The replies to the reviews these readers wrote about this book, oldest first, keyed by the
     * reviewer's id. Every reviewer has an entry, an empty list when nobody replied.
     */
    Map<Long, List<ReviewReply>> findRepliesByReviewer(Long bookId, Collection<Long> reviewerIds);

    /** The replies to one review, oldest first. */
    List<ReviewReply> findReplies(Long reviewerId, Long bookId);

    /** Posts a reply to the review {@code reviewerId} wrote about the book. */
    ReviewReply addReply(User author, Long reviewerId, Long bookId, String text);

    /**
     * Changes a reply's text. Only its author may, and only within {@link ReviewReply#EDIT_WINDOW}
     * of posting it.
     */
    ReviewReply editReply(Long replyId, Long callerId, String text);

    /** Deletes a reply; its author or an admin may. Returns the deleted reply. */
    ReviewReply deleteReply(Long replyId, Long callerId, boolean callerIsAdmin);

    /** Whether the viewer may still change this reply: they wrote it and the edit window is open. */
    boolean canEdit(ReviewReply reply, Long viewerId);

    /** The ids of those replies the viewer may still edit (see {@link #canEdit}). */
    Set<Long> findEditableIds(Collection<ReviewReply> replies, Long viewerId);
}
