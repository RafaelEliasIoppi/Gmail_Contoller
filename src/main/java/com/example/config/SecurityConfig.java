package com.example.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
public class SecurityConfig {

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
            .csrf().disable()
            .authorizeRequests()
                .antMatchers("/", "/index.html", "/app.js", "/css/**", "/images/**").permitAll()
                .antMatchers("/oauth2/**", "/login/**").permitAll()
                .antMatchers("/gmail/**").authenticated()
                .anyRequest().authenticated()
            .and()
            .oauth2Login()
                .loginPage("/oauth2/authorization/google")
                .defaultSuccessUrl("/index.html", true)
                .failureUrl("/index.html?error=true")
            .and()
            .logout()
                .logoutUrl("/logout")
                .logoutSuccessUrl("/index.html")
                .invalidateHttpSession(true)
                .deleteCookies("JSESSIONID");

        return http.build();
    }
}
