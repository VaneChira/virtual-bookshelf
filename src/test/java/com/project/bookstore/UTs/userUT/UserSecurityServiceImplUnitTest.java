package com.project.bookstore.UTs.userUT;

import com.project.bookstore.exception.DuplicateEmailException;
import com.project.bookstore.model.Role;
import com.project.bookstore.model.User;
import com.project.bookstore.repository.RoleRepository;
import com.project.bookstore.repository.UserRepository;
import com.project.bookstore.security.RoleName;
import com.project.bookstore.security.UserRegistrationFormEntity;
import com.project.bookstore.security.UserSecurityServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import java.util.Optional;

/**
 * Pure unit test for {@link UserSecurityServiceImpl}: repositories and the password
 * encoder are fully mocked, no Spring context and no database.
 */
@ExtendWith(MockitoExtension.class)
class UserSecurityServiceImplUnitTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private RoleRepository roleRepository;

    @Mock
    private BCryptPasswordEncoder passwordEncoder;

    private UserSecurityServiceImpl userSecurityService;

    private final UserRegistrationFormEntity form =
            new UserRegistrationFormEntity("Jane", "Doe", "jane.doe@example.com", "plain-password");

    @BeforeEach
    void setUp() {
        userSecurityService = new UserSecurityServiceImpl(userRepository, roleRepository, passwordEncoder);
    }

    @Test
    void save_encodesPasswordAndCopiesFormFieldsOntoUser() {
        final var existingRoleUser = new Role(RoleName.ROLE_USER);
        when(roleRepository.findByName(RoleName.ROLE_USER)).thenReturn(existingRoleUser);
        when(passwordEncoder.encode("plain-password")).thenReturn("encoded-password");
        when(userRepository.save(any(User.class))).thenAnswer(invocation -> invocation.getArgument(0));

        final var savedUser = userSecurityService.save(form);

        assertThat(savedUser.getName()).isEqualTo("Jane");
        assertThat(savedUser.getLastName()).isEqualTo("Doe");
        assertThat(savedUser.getEmail()).isEqualTo("jane.doe@example.com");
        assertThat(savedUser.getPassword()).isEqualTo("encoded-password");
    }

    @Test
    void save_attachesExistingRoleUserInsteadOfCreatingANewOne() {
        final var existingRoleUser = new Role(RoleName.ROLE_USER);
        existingRoleUser.setId(1L);
        when(roleRepository.findByName(RoleName.ROLE_USER)).thenReturn(existingRoleUser);
        when(passwordEncoder.encode(any())).thenReturn("encoded-password");
        when(userRepository.save(any(User.class))).thenAnswer(invocation -> invocation.getArgument(0));

        final var savedUser = userSecurityService.save(form);

        verify(roleRepository).findByName(eq(RoleName.ROLE_USER));
        assertThat(savedUser.getRoles()).containsExactly(existingRoleUser);
        assertThat(savedUser.getRoles()).extracting(Role::getId).containsOnly(1L);
    }

    @Test
    void save_throwsDuplicateEmailException_whenEmailAlreadyExists() {
        final var existingUser = new User();
        existingUser.setEmail("jane.doe@example.com");
        when(userRepository.findByEmail("jane.doe@example.com")).thenReturn(Optional.of(existingUser));

        assertThatThrownBy(() -> userSecurityService.save(form))
                .isInstanceOf(DuplicateEmailException.class);

        verify(userRepository, never()).save(any(User.class));
        verify(roleRepository, never()).findByName(any());
    }
}
