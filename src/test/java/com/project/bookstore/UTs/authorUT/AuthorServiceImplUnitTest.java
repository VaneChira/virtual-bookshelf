package com.project.bookstore.UTs.authorUT;

import com.project.bookstore.model.Author;
import com.project.bookstore.repository.AuthorRepository;
import com.project.bookstore.service.AuthorServiceImpl;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import java.util.Optional;

/**
 * Pure unit test for {@link AuthorServiceImpl}, the lookups behind the admin book form:
 * names are normalized before searching, and suggestions need at least two characters.
 */
@ExtendWith(MockitoExtension.class)
class AuthorServiceImplUnitTest {

    @Mock
    private AuthorRepository authorRepository;

    @InjectMocks
    private AuthorServiceImpl authorService;

    @Test
    void findBio_looksUpTheNormalizedName() {
        when(authorRepository.findByName("Jane Doe")).thenReturn(Optional.of(author("Jane Doe", "Writes novels.")));

        assertThat(authorService.findBio("  Jane   Doe ")).contains("Writes novels.");
    }

    @Test
    void findBio_isAnEmptyString_whenTheAuthorHasNoBio() {
        when(authorRepository.findByName("Jane Doe")).thenReturn(Optional.of(author("Jane Doe", null)));

        assertThat(authorService.findBio("Jane Doe")).contains("");
    }

    @Test
    void findBio_isEmpty_whenNoAuthorHasThatName() {
        when(authorRepository.findByName("Nobody")).thenReturn(Optional.empty());

        assertThat(authorService.findBio("Nobody")).isEmpty();
    }

    @Test
    void findNameSuggestions_returnsTheMatchingAuthorsNames() {
        when(authorRepository.findTop8ByNameContainingIgnoreCaseOrderByNameAsc("ja"))
                .thenReturn(List.of(author("Jane Doe", null), author("Jack Roe", null)));

        assertThat(authorService.findNameSuggestions(" ja ")).containsExactly("Jane Doe", "Jack Roe");
    }

    @Test
    void findNameSuggestions_isEmpty_forFewerThanTwoCharacters() {
        assertThat(authorService.findNameSuggestions(" j ")).isEmpty();
        verify(authorRepository, never()).findTop8ByNameContainingIgnoreCaseOrderByNameAsc(anyString());
    }

    private static Author author(String name, String description) {
        final var author = new Author();
        author.setName(name);
        author.setDescription(description);
        return author;
    }
}
