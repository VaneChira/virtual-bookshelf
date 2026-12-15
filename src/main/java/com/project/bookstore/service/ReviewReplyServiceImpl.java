package com.project.bookstore.service;

import com.project.bookstore.exception.InvalidInputException;
import com.project.bookstore.exception.ResourceNotFoundException;
import com.project.bookstore.model.ReviewReply;
import com.project.bookstore.model.User;
import com.project.bookstore.repository.ReviewReplyRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import static com.project.bookstore.model.ReviewReply.EDIT_WINDOW;
import static com.project.bookstore.model.ReviewReply.MAX_LENGTH;

@Slf4j
@Service
public class ReviewReplyServiceImpl implements ReviewReplyService {

    private final ReviewReplyRepository reviewReplyRepository;
    private final FeedbackService feedbackService;
    private final Clock clock;

    public ReviewReplyServiceImpl(ReviewReplyRepository reviewReplyRepository, FeedbackService feedbackService,
                                  Clock clock) {
        this.reviewReplyRepository = reviewReplyRepository;
        this.feedbackService = feedbackService;
        this.clock = clock;
    }

    @Override
    public Map<Long, List<ReviewReply>> findRepliesByReviewer(Long bookId, Collection<Long> reviewerIds) {
        final var byReviewer = new LinkedHashMap<Long, List<ReviewReply>>();
        reviewerIds.forEach(id -> byReviewer.put(id, new ArrayList<>()));
        if (reviewerIds.isEmpty()) {
            return byReviewer;
        }
        reviewReplyRepository.findRepliesTo(bookId, reviewerIds)
                .forEach(reply -> byReviewer.get(reply.getReview().getUser().getId()).add(reply));
        return byReviewer;
    }

    @Override
    public List<ReviewReply> findReplies(Long reviewerId, Long bookId) {
        return reviewReplyRepository.findRepliesTo(bookId, List.of(reviewerId));
    }

    @Override
    public ReviewReply addReply(User author, Long reviewerId, Long bookId, String text) {
        final var checkedText = checkedText(text);
        final var review = feedbackService.findReview(reviewerId, bookId)
                .orElseThrow(() -> new ResourceNotFoundException("That review was not found."));
        final var reply = new ReviewReply();
        reply.setReview(review);
        reply.setAuthor(author);
        reply.setText(checkedText);
        reply.setCreatedAt(now());
        final var saved = reviewReplyRepository.save(reply);
        log.info("User {} replied to the review of user {} on book {}", author.getId(), reviewerId, bookId);
        return saved;
    }

    @Override
    public ReviewReply editReply(Long replyId, Long callerId, String text) {
        final var reply = findReply(replyId);
        if (!reply.getAuthor().getId().equals(callerId)) {
            log.warn("User {} tried to edit reply {} of user {}", callerId, replyId, reply.getAuthor().getId());
            throw new AccessDeniedException("Cannot edit a reply belonging to another user");
        }
        if (!isWithinEditWindow(reply)) {
            throw new InvalidInputException(
                    "Replies can only be changed in the first " + EDIT_WINDOW.toMinutes() + " minutes.");
        }
        reply.setText(checkedText(text));
        reply.setEditedAt(now());
        return reviewReplyRepository.save(reply);
    }

    @Override
    public ReviewReply deleteReply(Long replyId, Long callerId, boolean callerIsAdmin) {
        final var reply = findReply(replyId);
        if (!callerIsAdmin && !reply.getAuthor().getId().equals(callerId)) {
            log.warn("User {} tried to delete reply {} of user {}", callerId, replyId, reply.getAuthor().getId());
            throw new AccessDeniedException("Cannot delete a reply belonging to another user");
        }
        reviewReplyRepository.delete(reply);
        log.info("Reply {} deleted by user {}", replyId, callerId);
        return reply;
    }

    @Override
    public boolean canEdit(ReviewReply reply, Long viewerId) {
        return reply.getAuthor().getId().equals(viewerId) && isWithinEditWindow(reply);
    }

    @Override
    public Set<Long> findEditableIds(Collection<ReviewReply> replies, Long viewerId) {
        return replies.stream()
                .filter(reply -> canEdit(reply, viewerId))
                .map(ReviewReply::getId)
                .collect(Collectors.toSet());
    }

    private ReviewReply findReply(Long replyId) {
        return reviewReplyRepository.findById(replyId)
                .orElseThrow(() -> new ResourceNotFoundException("That reply was not found."));
    }

    private boolean isWithinEditWindow(ReviewReply reply) {
        return !now().isAfter(reply.getEditableUntil());
    }

    private LocalDateTime now() {
        return LocalDateTime.now(clock);
    }

    private static String checkedText(String text) {
        final var trimmed = text == null ? "" : text.trim();
        if (trimmed.isEmpty()) {
            throw new InvalidInputException("Write something before posting your reply.");
        }
        if (trimmed.length() > MAX_LENGTH) {
            throw new InvalidInputException("A reply can have at most " + MAX_LENGTH + " characters.");
        }
        return trimmed;
    }
}
