package com.example.hotelmanagement.config;


import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.nio.file.Path;
import java.nio.file.Paths;

@Configuration
public class HotelImageConfig implements WebMvcConfigurer {

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {

        Path uploadDir = Paths.get("uploads", "hotels")
                .toAbsolutePath()
                .normalize();

        registry.addResourceHandler("/hotel-images/**")
                .addResourceLocations(uploadDir.toUri().toString());
    }


}
