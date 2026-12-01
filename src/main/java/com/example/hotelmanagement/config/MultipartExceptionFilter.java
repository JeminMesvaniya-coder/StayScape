package com.example.hotelmanagement.config;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.multipart.MaxUploadSizeExceededException;

import java.io.IOException;

public class MultipartExceptionFilter extends OncePerRequestFilter {

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {

        try {
            filterChain.doFilter(request, response);

        } catch (Exception ex) {

            if (request.getRequestURI().matches(
                    "/owner/hotels/\\d+/image")) {

                if (isMultipartSizeException(ex)) {

                    response.sendRedirect(
                            request.getContextPath()
                                    + "/owner/dashboard?uploadError=size"
                    );

                    return;
                }
            }

            if (ex instanceof ServletException servletException) {
                throw servletException;
            }

            if (ex instanceof IOException ioException) {
                throw ioException;
            }

            if (ex instanceof RuntimeException runtimeException) {
                throw runtimeException;
            }

            throw new ServletException(ex);
        }
    }

    private boolean isMultipartSizeException(Throwable ex) {

        while (ex != null) {

            if (ex instanceof MaxUploadSizeExceededException
                    || ex.getClass().getName().contains(
                    "SizeLimitExceededException")) {
                return true;
            }

            ex = ex.getCause();
        }

        return false;
    }
}
