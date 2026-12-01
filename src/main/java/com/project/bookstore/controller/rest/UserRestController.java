package com.project.bookstore.controller.rest;

import com.project.bookstore.model.User;
import com.project.bookstore.service.UserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

// TODO: review whether this API is still needed. Nothing in the app calls it (no template
//  or JS uses /users/...). If it stays: move it to /api/users, make it admin-only (right now
//  any logged-in user can list, edit and delete every account) and return a DTO instead of
//  the User entity, which currently exposes the password hash.
@RestController
@RequestMapping("/users")
public class UserRestController {

    @Autowired
    private UserService userService;

    @GetMapping("/getAllUsers")
    public List<User> getUsers() {
        return userService.findAllUsers();
    }

    @GetMapping("/getUserById/{id}")
    public User getUserById(@PathVariable Long id) {
        return userService.findUserById(id);
    }

    @PostMapping("/addUser")
    public User addUser(@RequestBody User user) {
        return userService.saveUser(user);
    }

    @PutMapping("/updateUser/{id}")
    public User updateUser(@RequestBody User user, @PathVariable Long id) {
        return userService.updateUser(user, id);
    }

    @DeleteMapping("/deleteUserById/{id}")
    public void deleteUserById(@PathVariable Long id) {
       userService.deleteUserById(id);
    }
}
