package com.example.config;

import org.springframework.security.config.annotation.web.builders.HttpSecurity;

public class WebSecurityConfig {

    protected void configure(HttpSecurity http) throws Exception {
        http.csrf().disable();
    }
}
