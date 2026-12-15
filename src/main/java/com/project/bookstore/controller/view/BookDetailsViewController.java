package com.project.bookstore.controller.view;

import com.project.bookstore.exception.InvalidInputException;
import com.project.bookstore.model.BookProgress;
import com.project.bookstore.model.Feedback;
import com.project.bookstore.model.FeedbackKey;
import com.project.bookstore.model.ReviewSort;
import com.project.bookstore.security.CurrentUser;
import com.project.bookstore.service.BookProgressService;
import com.project.bookstore.service.BookService;
import com.project.bookstore.service.FeedbackService;
import com.project.bookstore.service.ReviewReplyService;
import org.springframework.data.domain.Slice;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.List;

import static java.lang.Boolean.TRUE;

@Controller
@RequestMapping("/bookdetails")
public class BookDetailsViewController {

    private final BookService bookService;
    private final FeedbackService feedbackService;
    private final BookProgressService bookProgressService;
    private final ReviewReplyService reviewReplyService;
    private final CurrentUser currentUser;

    public BookDetailsViewController(BookService bookService, FeedbackService feedbackService,
                                     BookProgressService bookProgressService, ReviewReplyService reviewReplyService,
                                     CurrentUser currentUser) {
        this.bookService = bookService;
        this.feedbackService = feedbackService;
        this.bookProgressService = bookProgressService;
        this.reviewReplyService = reviewReplyService;
        this.currentUser = currentUser;
    }

    @GetMapping("/{id}")
    public String bookDetails(@PathVariable("id") Long id,
                               @RequestParam(required = false) Boolean preview,
                               @RequestParam(required = false) String reviewSort,
                               Model model) {
        final var book = bookService.findBookById(id);
        final var userId = currentUser.get().getId();
        final var isPreview = TRUE.equals(preview);
        final var sort = ReviewSort.fromParam(reviewSort);

        model.addAttribute("isPreview", isPreview);
        model.addAttribute("bookState", bookProgressService.getBookState(userId, id));
        // the viewer's own review is shown pinned above the others, so the list leaves it out
        final var existingReview = feedbackService.findReview(userId, id).orElse(null);
        final var reviews = feedbackService.findOtherReviews(id, userId, sort, 0);
        model.addAttribute("existingReview", existingReview);
        model.addAttribute("book", book);
        model.addAttribute("reviews", reviews);
        addReplies(model, id, userId, reviews, existingReview);
        model.addAttribute("reviewSort", sort);
        model.addAttribute("reviewSorts", ReviewSort.values());
        model.addAttribute("numberOfRatings", feedbackService.countReviews(id));
        model.addAttribute("averageRating", feedbackService.averageRating(id));
        model.addAttribute("percentageRead", bookProgressService.percentRead(userId, id));
        model.addAttribute("relatedBooks", bookService.findRelatedBooks(book));

        return isPreview ? "bookdetails :: previewContent" : "bookdetails";
    }

    /**
     * One more page of the book's reviews, as HTML for the reviews tab: "Show more" asks for the
     * next page, and choosing an order in the "Sort" menu asks for page 0 again.
     */
    @GetMapping("/{id}/reviews")
    public String reviewsPage(@PathVariable("id") Long id,
                              @RequestParam(required = false) String sort,
                              @RequestParam(defaultValue = "0") int page,
                              Model model) {
        final var userId = currentUser.get().getId();
        final var reviews = feedbackService.findOtherReviews(id, userId, ReviewSort.fromParam(sort), page);
        model.addAttribute("reviews", reviews);
        addReplies(model, id, userId, reviews, null);
        return "fragments/reviews :: reviewItems";
    }

    /**
     * The replies to every review on screen, fetched together, and which of them the viewer may
     * still edit (their own, within 15 minutes), for fragments/reviews.html.
     */
    private void addReplies(Model model, Long bookId, Long viewerId, Slice<Feedback> reviews, Feedback pinnedReview) {
        final var reviewerIds = new ArrayList<Long>();
        reviews.forEach(review -> reviewerIds.add(review.getUser().getId()));
        if (pinnedReview != null) {
            reviewerIds.add(pinnedReview.getUser().getId());
        }
        final var repliesByReviewer = reviewReplyService.findRepliesByReviewer(bookId, reviewerIds);
        model.addAttribute("repliesByReviewer", repliesByReviewer);
        model.addAttribute("editableReplyIds", reviewReplyService.findEditableIds(
                repliesByReviewer.values().stream().flatMap(List::stream).toList(), viewerId));
    }

    @ModelAttribute("newrating")
    public Feedback feedback() {
        return new Feedback();
    }

    @ModelAttribute("feedbackkey")
    public FeedbackKey feedbackKey() {
        return new FeedbackKey();
    }

    @PostMapping("/deletereview")
    public String deleteReview(@ModelAttribute("feedbackkey") FeedbackKey feedbackKey) {
        // the template hides the button from other users; the service enforces it
        feedbackService.deleteReview(feedbackKey, currentUser.get().getId(), currentUser.isAdmin());
        return "redirect:/bookdetails/" + feedbackKey.getBookId();
    }

    @PostMapping("/addreview")
    public String addReview(@ModelAttribute("newrating") Feedback feedback,
                            @RequestParam("bookId") Long bookId) {
        feedbackService.addReview(currentUser.get(), bookId, feedback);
        return "redirect:/bookdetails/" + bookId;
    }

    @ModelAttribute("bookProgress")
    public BookProgress pages() {
        return new BookProgress();
    }

    @PostMapping("/update-pages")
    public String updatePages(@RequestParam("bookId") Long bookId,
                              @RequestParam(value = "progressPage", required = false) String progressPage) {
        bookProgressService.updatePages(currentUser.get().getId(), bookId, parsePage(progressPage));
        return "redirect:/bookdetails/" + bookId;
    }

    /**
     * Catches a "page number not accepted" error and turns it into a short text reply the page can show to the reader.
     * Method called by Spring when InvalidInputException happens and only for this controller.
     */
    @ExceptionHandler(InvalidInputException.class)
    public ResponseEntity<String> pageNotAccepted(InvalidInputException e) {
        return ResponseEntity.status(e.getHttpStatus())
                .contentType(MediaType.TEXT_PLAIN)
                .body(e.getMessage());
    }

    // the field is read as text so that "abc" or "1e2" gets the same kind of answer as a page out of range
    private Long parsePage(String progressPage) {
        if (progressPage == null || progressPage.isBlank()) {
            return null;
        }
        try {
            return Long.valueOf(progressPage.trim());
        } catch (NumberFormatException e) {
            throw new InvalidInputException("Enter the page as a whole number.");
        }
    }
}
