
package com.example.hotelmanagement.config;

import com.example.hotelmanagement.service.CustomUserDetailsService;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.ProviderManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.security.web.savedrequest.HttpSessionRequestCache;
import org.springframework.security.web.savedrequest.RequestCache;
import org.springframework.security.web.savedrequest.SavedRequest;
import org.springframework.security.web.csrf.CsrfFilter;

@Configuration
public class SecurityConfig {

    private final CustomUserDetailsService customUserDetailsService;

    public SecurityConfig(CustomUserDetailsService customUserDetailsService) {
        this.customUserDetailsService = customUserDetailsService;
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {

        http
                .csrf(csrf -> csrf.ignoringRequestMatchers(
                        "/register",
                        "/login",
                        "/admin/login"
                ))

                .addFilterBefore(new MultipartExceptionFilter(), CsrfFilter.class)

                .authorizeHttpRequests(auth -> auth

                        .requestMatchers(
                                "/register",
                                "/login",
                                "/admin/login",
                                "/create-account",
                                "/css/**",
                                "/js/**",
                                "/images/**",
                                "/hotel-images/**",
                                "/favicon.ico"
                        ).permitAll()

                        .requestMatchers(
                                HttpMethod.GET,
                                "/customer/hotels",
                                "/customer/hotels/{id}"
                        ).permitAll()

                        .requestMatchers("/admin/**").hasRole("SUPER_ADMIN")

                        .requestMatchers("/owner/apply", "/owner/apply/**").authenticated()

                        .requestMatchers("/owner/**").hasRole("HOTEL_OWNER")

                        .anyRequest().authenticated()
                )

                .requestCache(cache ->
                        cache.requestCache(requestCache())
                )

                .securityContext(context ->
                        context.securityContextRepository(securityContextRepository())
                )

                .formLogin(form -> form
                        .loginPage("/admin/login")
                        .loginProcessingUrl("/admin/login")

                        .successHandler((request, response, authentication) -> {

                            boolean isHotelOwner = authentication.getAuthorities()
                                    .stream()
                                    .anyMatch(authority ->
                                            authority.getAuthority().equals("ROLE_HOTEL_OWNER"));

                            boolean isCustomer = authentication.getAuthorities()
                                    .stream()
                                    .anyMatch(authority ->
                                            authority.getAuthority().equals("ROLE_CUSTOMER"));

                            if (isCustomer) {

                                // First priority: Return to the originally requested protected page
                                SavedRequest savedRequest =
                                        requestCache().getRequest(request, response);

                                if (savedRequest != null) {

                                    String redirectUrl = savedRequest.getRedirectUrl();

                                    if (redirectUrl.contains("/customer/")) {
                                        requestCache().removeRequest(request, response);
                                        response.sendRedirect(redirectUrl);
                                        return;
                                    }
                                }

                                // Second priority: Return to the public hotels page
                                String redirectUrl = request.getParameter("redirect");

                                if (redirectUrl != null
                                        && redirectUrl.startsWith("/customer/")
                                        && !redirectUrl.startsWith("//")) {

                                    response.sendRedirect(redirectUrl);
                                    return;
                                }

                                // Default customer destination
                                response.sendRedirect("/customer/dashboard");

                            } else if (isHotelOwner) {

                                response.sendRedirect("/owner/dashboard");

                            } else {

                                response.sendRedirect("/admin/dashboard");
                            }
                        })

                        .permitAll()
                )

                .logout(logout -> logout
                        .logoutUrl("/logout")
                        .logoutSuccessUrl("/admin/login?logout")
                        .invalidateHttpSession(true)
                        .clearAuthentication(true)
                );

        return http.build();
    }

    @Bean
    public RequestCache requestCache() {
        return new HttpSessionRequestCache();
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public AuthenticationManager authenticationManager() {

        DaoAuthenticationProvider provider =
                new DaoAuthenticationProvider(customUserDetailsService);

        provider.setPasswordEncoder(passwordEncoder());

        return new ProviderManager(provider);
    }

    @Bean
    public SecurityContextRepository securityContextRepository() {
        return new HttpSessionSecurityContextRepository();
    }
}
