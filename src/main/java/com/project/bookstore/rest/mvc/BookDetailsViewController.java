package com.project.bookstore.rest.mvc;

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
import com.project.bookstore.security.RoleName;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.User;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;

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
        model.addAttribute("isPreview", Boolean.TRUE.equals(preview));
        final var book = bookService.findBookById(id);
        final var userId = getUser().getId();
        final var feedbackKey = new FeedbackKey(userId, id);

        if (feedbackRepository.existsById(feedbackKey)) {
            final var optionalFeedback = feedbackRepository.findById(feedbackKey);
            optionalFeedback.ifPresent(feedback -> model.addAttribute("existingComment", feedback.getComment()));
        }

        final var bookProgressKey = new BookProgressKey(userId, book.getId());
        final var bookProgress = bookProgressRepository.findById(bookProgressKey);
        final var storedState = bookProgress.map(BookProgress::getBookState);
        final var bookState = storedState.map(BookStateEnum::fromInt).orElse(BookStateEnum.NONE);
        final long currentPagesRead = bookProgress.map(BookProgress::getProgressPage).orElse(0L);

        model.addAttribute("bookStateExists", storedState.isPresent());
        model.addAttribute("progress", bookState.getLabel());
        model.addAttribute("isCurrentlyReading", bookState == BookStateEnum.CURRENTLY_READING);
        model.addAttribute("isCurrentlyReadingOrRead", bookState.isReadingOrRead());
        model.addAttribute("commentExists", feedbackRepository.existsById(feedbackKey));
        model.addAttribute("book", book);
        model.addAttribute("authors", book.getAuthorInBooks());
        model.addAttribute("genres", bookService.findBookById(id).getGenresInBooks());
        model.addAttribute("averageRating", feedbackRepository.getAverageRating(id));
        model.addAttribute("feedbacks", feedbackRepository.getFeedbacksByBook(id));
        model.addAttribute("numberOfRatings", feedbackRepository.getNumberOfRatings(id));
        model.addAttribute("percentageRead", percentageRead(currentPagesRead, book.getPages()));

        if (bookService.findBookById(id).getGenresInBooks().stream().findFirst().isPresent()) {
            model.addAttribute("relatedBooks", bookRepository.relatedBooksBasedOnGender(id, bookService.findBookById(id).getGenresInBooks()
                    .stream()
                    .findFirst()
                    .get()
                    .getType()));
        }
        return Boolean.TRUE.equals(preview) ? "bookdetails :: previewContent" : "bookdetails";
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
    public String updatePages(@ModelAttribute("bookProgress") BookProgress bookProgress,
                              @RequestParam("bookId") Long bookId) {

        try {
            bookProgressService.updatePages(getUser().getId(), bookId, bookProgress.getProgressPage());
        } catch (PreconditionFailedException e) {
            System.out.println("Pages not set");
        }
        return "redirect:/bookdetails/" + bookId;
    }

    private long percentageRead(long pagesRead, Long totalPages) {
        if (totalPages == null || totalPages <= 0) return 0;
        return pagesRead * 100 / totalPages;
    }

    /**
     * Mirrors ModelAttributesController#isAdmin, which is what the template's isAdmin
     * flag comes from — kept local because that one is a private @ControllerAdvice
     * method and cannot be called from here.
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
