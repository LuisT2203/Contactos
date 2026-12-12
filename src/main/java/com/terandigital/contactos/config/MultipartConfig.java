package com.terandigital.contactos.config;

import org.springframework.boot.autoconfigure.security.SecurityProperties;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.web.multipart.support.MultipartFilter;

@Configuration
@Profile("!test")
public class MultipartConfig {

    /**
     * Parsea multipart antes de Spring Security para que el token CSRF del
     * formulario de contacto esté disponible en el filtro de seguridad.
     */
    @Bean
    FilterRegistrationBean<MultipartFilter> multipartFilter() {
        MultipartFilter filter = new MultipartFilter();
        filter.setMultipartResolverBeanName("multipartResolver");

        FilterRegistrationBean<MultipartFilter> registration = new FilterRegistrationBean<>(filter);
        registration.setOrder(SecurityProperties.DEFAULT_FILTER_ORDER - 1);
        return registration;
    }
}
