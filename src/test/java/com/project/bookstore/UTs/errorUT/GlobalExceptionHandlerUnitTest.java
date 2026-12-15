package com.project.bookstore.UTs.errorUT;

import com.project.bookstore.controller.advice.GlobalExceptionHandler;
import com.project.bookstore.exception.DuplicateEmailException;
import com.project.bookstore.exception.InvalidInputException;
import com.project.bookstore.exception.ResourceNotFoundException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.servlet.ModelAndView;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

/**
 * Pure unit test for {@link GlobalExceptionHandler}: which status and message each error gets.
 * GlobalModelAttributes is left unavailable, as in a web-layer slice test.
 */
class GlobalExceptionHandlerUnitTest {

    private static final MockHttpServletRequest REQUEST = new MockHttpServletRequest("GET", "/bookdetails/42");

    @SuppressWarnings("unchecked")
    private final GlobalExceptionHandler handler =
            new GlobalExceptionHandler(mock(ObjectProvider.class, invocation -> null));

    @Test
    void theAppsOwnExceptions_keepTheirStatusAndMessage() {
        assertPage(handler.handleBookshelfException(new ResourceNotFoundException("Book", 42L), REQUEST),
                HttpStatus.NOT_FOUND, "Book 42 was not found.");
        assertPage(handler.handleBookshelfException(new InvalidInputException("Enter the page you are on."), REQUEST),
                HttpStatus.BAD_REQUEST, "Enter the page you are on.");
        assertPage(handler.handleBookshelfException(new DuplicateEmailException("reader@example.test"), REQUEST),
                HttpStatus.CONFLICT, "An account with this email already exists: reader@example.test");
    }

    @Test
    void otherErrors_getAGeneralMessage_neverTheInternalOne() {
        final var internalDetails = Map.<String, Object>of("message", "NullPointerException at line 12");

        assertPage(handler.resolveErrorView(null, HttpStatus.INTERNAL_SERVER_ERROR, internalDetails),
                HttpStatus.INTERNAL_SERVER_ERROR, "Something went wrong on our side. Please try again.");
        assertPage(handler.resolveErrorView(null, HttpStatus.NOT_FOUND, Map.of()),
                HttpStatus.NOT_FOUND, "There is no page at this address.");
        assertPage(handler.resolveErrorView(null, HttpStatus.FORBIDDEN, Map.of()),
                HttpStatus.FORBIDDEN, "You do not have access to this page.");
    }

    private static void assertPage(ModelAndView page, HttpStatus status, String message) {
        assertThat(page.getViewName()).isEqualTo("error");
        assertThat(page.getStatus()).isEqualTo(status);
        assertThat(page.getModel())
                .containsEntry("status", status.value())
                .containsEntry("error", status.getReasonPhrase())
                .containsEntry("message", message);
    }
}
