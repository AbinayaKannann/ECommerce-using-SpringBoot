package com.dakart.ecommerce.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.nio.file.Path;
import java.nio.file.Paths;

@Configuration
public class WebMvcConfig implements WebMvcConfigurer {

    @Value("${app.media.location:media}")
    private String mediaLocation;

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        Path mediaPath = Paths.get(mediaLocation).toAbsolutePath().normalize();
        String mediaUri = mediaPath.toUri().toString();
        if (!mediaUri.endsWith("/")) {
            mediaUri += "/";
        }
        registry.addResourceHandler("/media/**")
                .addResourceLocations(mediaUri, "classpath:/static/media/");

        Path staticPath = Paths.get("static").toAbsolutePath().normalize();
        String staticUri = staticPath.toUri().toString();
        if (!staticUri.endsWith("/")) {
            staticUri += "/";
        }
        registry.addResourceHandler("/css/**")
                .addResourceLocations("classpath:/static/css/", staticUri + "css/");
        registry.addResourceHandler("/js/**")
                .addResourceLocations("classpath:/static/js/", staticUri + "js/");
        registry.addResourceHandler("/images/**")
                .addResourceLocations("classpath:/static/images/", staticUri + "images/");
        registry.addResourceHandler("/fonts/**")
                .addResourceLocations("classpath:/static/fonts/", staticUri + "fonts/");
    }
}
