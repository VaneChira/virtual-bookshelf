package com.project.bookstore.ITs.userIT;

import com.project.bookstore.BaseTest;
import com.project.bookstore.model.User;
import com.project.bookstore.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

/**
 * CRUD coverage for {@link UserRepository} against the real database.
 * <p>
 * An integration test despite its former name: it extends {@link BaseTest}, so it
 * boots the Spring context and the MySQL container rather than mocking anything.
 * Lives alongside {@link UserRegistrationIntegrationTest}, the project's other
 * user-facing integration test.
 * <p>
 * Both tests restore what they touch — the register case deletes its user and asserts
 * the count returns to where it started, and the update case writes the seeded name
 * back — so they stay order-independent against the shared container.
 */
public class UserRepositoryIntegrationTest extends BaseTest {
    @Autowired
    private UserRepository userRepository;

    @Test
    void when_userRegister_then_countIncreases() {
        final var countAll = userRepository.findAll().size();
        final var registeredUser = userRepository.save(new User());

        final var countAfterRegister = userRepository.findAll().size();
        assert (countAll + 1 == countAfterRegister);

        userRepository.deleteById(registeredUser.getId());
        final var countAfterDelete = userRepository.findAll().size();
        assert (countAll == countAfterDelete);
    }

    @Test
    void when_updateUserName_then_nameGetsUpdated() {
        final var user = userRepository.findById(USER_ID).get();
        final var originalUserName = user.getName();
        user.setName("new name");
        final var updatedUserName = userRepository.save(user);
        assert (!updatedUserName.getName().equals(originalUserName));

        updatedUserName.setName("Jessica");
        userRepository.save(updatedUserName);
    }
}
