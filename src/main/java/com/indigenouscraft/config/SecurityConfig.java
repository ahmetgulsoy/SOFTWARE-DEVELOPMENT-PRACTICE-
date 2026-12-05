
package com.indigenouscraft.config;

import com.indigenouscraft.repository.UserRepository;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.AnonymousAuthenticationFilter;
import org.springframework.security.web.authentication.LoginUrlAuthenticationEntryPoint;
import org.springframework.security.web.servlet.util.matcher.PathPatternRequestMatcher;

@Configuration
public class SecurityConfig {

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http, UserRepository users,
                                                   RecordingLoginSuccessHandler loginSuccessHandler)
            throws Exception {

        var followRequest = PathPatternRequestMatcher.withDefaults().matcher("/users/*/follow");
        var registrationEntryPoint = new LoginUrlAuthenticationEntryPoint("/register");
        var loginEntryPoint = new LoginUrlAuthenticationEntryPoint("/login");
        http
                .addFilterBefore(new ActiveAccountFilter(users), AnonymousAuthenticationFilter.class)
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/register", "/css/**", "/js/**", "/images/**")
                        .permitAll()
                        .requestMatchers("/admin/**").hasRole("ADMIN")
                        .requestMatchers("/metadata-requests/new").authenticated()
                        .requestMatchers(HttpMethod.POST, "/users/*/reports").authenticated()
                        .requestMatchers("/users/*/follow", "/users/*/followers", "/users/*/following").authenticated()
                        .requestMatchers("/crafts/my", "/crafts/new", "/crafts/*/edit").authenticated()
                        .requestMatchers(HttpMethod.POST, "/crafts", "/crafts/**").authenticated()
                        .anyRequest().permitAll()
                )
                .exceptionHandling(exceptions -> exceptions.authenticationEntryPoint((request, response, exception) -> {
                    var entryPoint = followRequest.matches(request) ? registrationEntryPoint : loginEntryPoint;
                    entryPoint.commence(request, response, exception);
                }))
                .formLogin(form -> form
                        .loginPage("/login")
                        .loginProcessingUrl("/login")
                        .usernameParameter("email")
                        .passwordParameter("password")
                        .successHandler(loginSuccessHandler)
                        .failureUrl("/login?error")
                        .permitAll()
                )
                .logout(logout -> logout
                        .logoutSuccessUrl("/login?logout")
                        .permitAll()
                );

        return http.build();
    }
}
