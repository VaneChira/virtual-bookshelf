package com.project.bookstore.controller.advice;

import com.project.bookstore.exception.BookshelfException;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.webmvc.autoconfigure.error.ErrorViewResolver;
import org.springframework.http.HttpStatus;
import org.springframework.ui.ExtendedModelMap;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.servlet.ModelAndView;

import java.util.Map;

/**
 * Turns errors into the app's error page (templates/error.html) with the right status:
 * <ul>
 *     <li>the app's own exceptions ({@link BookshelfException}) get their status and message,
 *     e.g. 404 "Book 42 was not found."</li>
 *     <li>every other error Spring Boot renders (an unknown address, a crash) gets a general
 *     message for its status, so internal details are never shown</li>
 * </ul>
 * A controller can still handle an exception itself, which wins over this class:
 * BookDetailsViewController answers a refused page number with plain text for its form.
 * <p>
 * Exception handlers do not get GlobalModelAttributes' values, so they are added here for the
 * header and footer. It is optional because web-layer slice tests leave GlobalModelAttributes out.
 */
@Slf4j
@ControllerAdvice
public class GlobalExceptionHandler implements ErrorViewResolver {

    private final ObjectProvider<GlobalModelAttributes> pageAttributes;

    public GlobalExceptionHandler(ObjectProvider<GlobalModelAttributes> pageAttributes) {
        this.pageAttributes = pageAttributes;
    }

    @ExceptionHandler(BookshelfException.class)
    public ModelAndView handleBookshelfException(BookshelfException e, HttpServletRequest request) {
        // expected outcomes (not found, invalid input), so no stack trace; real crashes are logged by Spring
        log.debug("{} {} -> {} {}", request.getMethod(), request.getRequestURI(), e.getHttpStatus().value(), e.getMessage());
        return errorPage(e.getHttpStatus(), e.getMessage());
    }

    @Override
    public ModelAndView resolveErrorView(HttpServletRequest request, HttpStatus status, Map<String, Object> model) {
        return errorPage(status, defaultMessage(status));
    }

    private ModelAndView errorPage(HttpStatus status, String message) {
        final var model = new ExtendedModelMap();
        pageAttributes.ifAvailable(attributes -> {
            attributes.addLoggedUserAttributes(model);
            model.addAttribute("usedGenres", attributes.getAllGenres());
            model.addAttribute("isAdmin", attributes.isAdmin());
        });
        model.addAttribute("status", status.value());
        model.addAttribute("error", status.getReasonPhrase());
        model.addAttribute("message", message);
        return new ModelAndView("error", model, status);
    }

    private static String defaultMessage(HttpStatus status) {
        return switch (status) {
            case NOT_FOUND -> "There is no page at this address.";
            case FORBIDDEN -> "You do not have access to this page.";
            default -> status.is4xxClientError()
                    ? "This request could not be completed."
                    : "Something went wrong on our side. Please try again.";
        };
    }
}
