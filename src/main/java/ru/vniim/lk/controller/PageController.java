package ru.vniim.lk.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class PageController {

    @GetMapping({"/", "/customer", "/customer/"})
    public String customer() {
        return "redirect:/customer/index.html";
    }

    @GetMapping({"/staff", "/staff/"})
    public String staff() {
        return "redirect:/staff/index.html";
    }
}
