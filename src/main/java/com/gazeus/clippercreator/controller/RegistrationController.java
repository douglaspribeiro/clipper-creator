package com.gazeus.clippercreator.controller;

import com.gazeus.clippercreator.dto.RegisterForm;
import com.gazeus.clippercreator.service.EmailAlreadyUsedException;
import com.gazeus.clippercreator.service.UserService;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;

@Controller
public class RegistrationController {

    private final UserService userService;

    public RegistrationController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping("/login")
    public String login() {
        return "login";
    }

    @GetMapping("/register")
    public String form(Model model) {
        model.addAttribute("registerForm", new RegisterForm());
        return "register";
    }

    @PostMapping("/register")
    public String submit(@Valid @ModelAttribute("registerForm") RegisterForm form,
                         BindingResult result) {
        if (result.hasErrors()) {
            return "register";
        }
        try {
            userService.register(form.getEmail(), form.getPassword());
        } catch (EmailAlreadyUsedException e) {
            result.rejectValue("email", "email.duplicate", "E-mail já cadastrado");
            return "register";
        }
        return "redirect:/login?registered";
    }
}
