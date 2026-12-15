package com.project.bookstore.controller.view;

import com.project.bookstore.exception.InvalidInputException;
import com.project.bookstore.model.ReviewReply;
import com.project.bookstore.security.CurrentUser;
import com.project.bookstore.service.ReviewReplyService;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

/**
 * Replies to reviews on the book page. Each action answers with that review's replies section
 * (fragments/reviews.html), shown open, and js/book-reviews.js swaps it in, so the rest of the
 * page, including reviews loaded with "Show more", stays as it is.
 */
@Controller
@RequestMapping("/bookdetails/replies")
public class ReviewReplyController {

    private final ReviewReplyService reviewReplyService;
    private final CurrentUser currentUser;

    public ReviewReplyController(ReviewReplyService reviewReplyService, CurrentUser currentUser) {
        this.reviewReplyService = reviewReplyService;
        this.currentUser = currentUser;
    }

    @PostMapping
    public String addReply(@RequestParam Long reviewerId, @RequestParam Long bookId,
                           @RequestParam(required = false) String text, Model model) {
        final var reply = reviewReplyService.addReply(currentUser.get(), reviewerId, bookId, text);
        return repliesOf(reply, model);
    }

    @PostMapping("/{id}/edit")
    public String editReply(@PathVariable Long id, @RequestParam(required = false) String text, Model model) {
        final var reply = reviewReplyService.editReply(id, currentUser.get().getId(), text);
        return repliesOf(reply, model);
    }

    @PostMapping("/{id}/delete")
    public String deleteReply(@PathVariable Long id, Model model) {
        final var reply = reviewReplyService.deleteReply(id, currentUser.get().getId(), currentUser.isAdmin());
        return repliesOf(reply, model);
    }

    /** Why a reply was not accepted (empty, too long, edit window over), as text the form shows. */
    @ExceptionHandler(InvalidInputException.class)
    public ResponseEntity<String> replyNotAccepted(InvalidInputException e) {
        return ResponseEntity.status(e.getHttpStatus())
                .contentType(MediaType.TEXT_PLAIN)
                .body(e.getMessage());
    }

    /** The replies section of the review this reply belongs to, as it is now. */
    private String repliesOf(ReviewReply reply, Model model) {
        final var review = reply.getReview();
        final var replies = reviewReplyService.findReplies(review.getUser().getId(), review.getBook().getId());
        model.addAttribute("review", review);
        model.addAttribute("replies", replies);
        model.addAttribute("editableReplyIds", reviewReplyService.findEditableIds(replies, currentUser.get().getId()));
        return "fragments/reviews :: repliesFromModel";
    }
}
