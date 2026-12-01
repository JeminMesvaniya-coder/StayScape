package com.example.hotelmanagement.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class RegisterPageController {

    @GetMapping("/create-account")
    public String showRegisterPage() {
        return "create-account";
    }

}
