package com.clinicwaiting;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ViewControllerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/** On the server, Spring Boot also sends the Angular pages. Angular then shows the right page for the address. */
@Configuration
public class PagesConfig implements WebMvcConfigurer {

    @Override
    public void addViewControllers(ViewControllerRegistry registry) {
        // Addresses without a dot are pages. Files, for example main.js, have a dot.
        for (String page : new String[] {"/{page:[^.]*}", "/doctor/*", "/staff/login"}) {
            registry.addViewController(page).setViewName("forward:/index.html");
        }
    }
}
