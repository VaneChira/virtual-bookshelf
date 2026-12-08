package com.project.bookstore.controller.view;

import com.project.bookstore.exception.PreconditionFailedException;
import com.project.bookstore.exception.ResourceNotFoundException;
import com.project.bookstore.model.*;
import com.project.bookstore.repository.BookProgressRepository;
import com.project.bookstore.repository.BookRepository;
import com.project.bookstore.repository.FeedbackRepository;
import com.project.bookstore.repository.UserRepository;
import com.project.bookstore.service.BookProgressService;
import com.project.bookstore.service.BookService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import com.project.bookstore.security.RoleName;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.User;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.Objects;

import static com.project.bookstore.model.BookStateEnum.NONE;
import static com.project.bookstore.model.BookStateEnum.READ;
import static java.lang.Boolean.TRUE;
import static java.lang.Math.max;
import static java.util.List.of;

@Controller
@RequestMapping("/bookdetails")
public class BookDetailsViewController {

    @Autowired
    BookService bookService;

    @Autowired
    BookRepository bookRepository;

    @Autowired
    FeedbackRepository feedbackRepository;

    @Autowired
    UserRepository userRepository;

    @Autowired
    BookProgressRepository bookProgressRepository;

    @Autowired
    BookProgressService bookProgressService;

    @GetMapping("/{id}")
    public String bookDetails(@PathVariable("id") Long id,
                               @RequestParam(required = false) Boolean preview,
                               Model model) {
        final var book = bookService.findBookById(id);
        final var userId = getUser().getId();
        final var isPreview = TRUE.equals(preview);
        final var feedbackKey = new FeedbackKey(userId, id);
        final var bookProgress = bookProgressRepository.findById(new BookProgressKey(userId, id));
        final var bookState = bookProgress.map(BookProgress::getBookState).map(BookStateEnum::fromInt).orElse(NONE);
        final long currentPagesRead = bookProgress.map(BookProgress::getProgressPage).orElse(0L);
        final var feedbacks = feedbackRepository.getFeedbacksByBook(id);

        model.addAttribute("isPreview", isPreview);
        model.addAttribute("bookState", bookState);
        model.addAttribute("existingReview", feedbackRepository.findById(feedbackKey).orElse(null));
        model.addAttribute("book", book);
        model.addAttribute("feedbacks", feedbacks);
        model.addAttribute("numberOfRatings", feedbacks.size());
        model.addAttribute("averageRating", averageRating(feedbacks));
        model.addAttribute("percentageRead", bookState == READ ? 100 : percentageRead(currentPagesRead, book.getPages()));
        model.addAttribute("relatedBooks", findRelatedBooks(book));

        return isPreview ? "bookdetails :: previewContent" : "bookdetails";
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
        final var bookId = feedbackKey.getBookId();
        final var user = feedbackKey.getUserId();
        if (user == null || bookId == null) {
            throw new ResourceNotFoundException("Book id not set", Book.class.getSimpleName());
        }
        // the posted key names whose review to delete, so it has to be checked against the
        // caller rather than trusted: the template hides the button, the endpoint enforces it
        if (!isAdmin() && !user.equals(getUser().getId())) {
            throw new AccessDeniedException("Cannot delete a review belonging to another user");
        }
        final var feedback = feedbackRepository.findById(feedbackKey)
                .orElseThrow(() -> new ResourceNotFoundException("Error in getting the feedback", Feedback.class.getSimpleName()));
        feedbackRepository.delete(feedback);
        return "redirect:/bookdetails/" + bookId;
    }

    @PostMapping("/addreview")
    public String addReview(@ModelAttribute("newrating") Feedback feedback,
                            @RequestParam("bookId") Long bookId) {
        final var user = getUser();
        feedback.setFeedbackKey(new FeedbackKey(user.getId(), bookId));
        feedback.setBook(bookService.findBookById(bookId));
        feedback.setDate(LocalDate.now());
        feedback.setUser(user);
        feedbackRepository.save(feedback);

        return "redirect:/bookdetails/" + bookId;
    }

    @ModelAttribute("bookProgress")
    public BookProgress pages() {
        return new BookProgress();
    }

    @PostMapping("/update-pages")
    public String updatePages(@RequestParam("bookId") Long bookId,
                              @RequestParam(value = "progressPage", required = false) String progressPage) {
        bookProgressService.updatePages(getUser().getId(), bookId, parsePage(progressPage));
        return "redirect:/bookdetails/" + bookId;
    }

    /**
     * Catches a "page number not accepted" error and turns it into a short text reply the page can show to the reader.
     * Method called by Spring when PreconditionFailedException happens and only for this controller.
     */
    @ExceptionHandler(PreconditionFailedException.class)
    public ResponseEntity<String> pageNotAccepted(PreconditionFailedException e) {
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
            throw new PreconditionFailedException("Enter the page as a whole number.", "Pages error");
        }
    }

    /**
     * Average of the ratings given, worked out from the reviews already loaded for the page
     * Reviews without a rating are left out, and it is null when
     * nothing is rated (the page then shows "No ratings yet").
     */
    private Double averageRating(List<Feedback> feedbacks) {
        final var average = feedbacks.stream()
                .map(Feedback::getRating)
                .filter(Objects::nonNull)
                .mapToInt(Integer::intValue)
                .average();
        return average.isPresent() ? average.getAsDouble() : null;
    }

    private long percentageRead(long pagesRead, Long totalPages) {
        if (totalPages == null || totalPages <= 0) return 0;
        return max(0, Math.min(100, pagesRead * 100 / totalPages));
    }

    /**
     * Other books sharing this book's first genre, or an empty list when the book has no genre.
     */
    private List<Book> findRelatedBooks(Book book) {
        return book.getGenresInBooks().stream()
                .findFirst()
                .map(genre -> bookRepository.relatedBooksBasedOnGender(book.getId(), genre.getType()))
                .orElse(of());
    }

    /**
     * Mirrors GlobalModelAttributes#isAdmin, which is what the template's isAdmin
     * flag comes from.
     */
    private boolean isAdmin() {
        final var authentication = SecurityContextHolder.getContext().getAuthentication();
        return authentication != null && authentication.getAuthorities().stream()
                .anyMatch(authority -> authority.getAuthority().equals(RoleName.ROLE_ADMIN));
    }

    private com.project.bookstore.model.User getUser() {
        final var authentication = SecurityContextHolder.getContext().getAuthentication();
        final var user = (User) authentication.getPrincipal(); // user from spring security (not model)
        return userRepository.findByEmail(user.getUsername());
    }
}
