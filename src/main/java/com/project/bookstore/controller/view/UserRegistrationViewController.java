package com.project.bookstore.controller.view;

import com.project.bookstore.exception.DuplicateEmailException;
import com.project.bookstore.security.UserRegistrationFormEntity;
import com.project.bookstore.security.UserSecurityService;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;

@Controller
@RequestMapping("/registration")
public class UserRegistrationViewController {
    private final UserSecurityService userSecurityService;

    public UserRegistrationViewController(UserSecurityService userSecurityService) {
        super();
        this.userSecurityService = userSecurityService;
    }

    @ModelAttribute("user")
    public UserRegistrationFormEntity userRegistrationEntity() {
        return new UserRegistrationFormEntity();
    }

    @GetMapping
    public String showRegistrationForm() {
        return "registration";
    }

    @PostMapping
    public String registerUserAccount(@ModelAttribute("user") UserRegistrationFormEntity userForm) {
        try {
            userSecurityService.save(userForm);
        } catch (DuplicateEmailException e) {
            return "redirect:/registration?error";
        }
        return "redirect:/registration?success";
    }
}
