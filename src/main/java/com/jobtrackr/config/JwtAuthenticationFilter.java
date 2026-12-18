package com.jobtrackr.config;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import java.io.IOException;
import java.util.List;

@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private static final Logger log = LoggerFactory.getLogger(JwtAuthenticationFilter.class);
    private final JwtService jwtService;

    public JwtAuthenticationFilter(JwtService jwtService) {
        this.jwtService = jwtService;
    }

   @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        String header = request.getHeader("Authorization");

        if(header != null && header.startsWith("Bearer ")) {
            String token = header.substring(7);

            // is request authenticated bcz spring security check SecurityContextHolder box for the stamp.
            try{
                Long userId = jwtService.parseUserId(token); // api 1
                UsernamePasswordAuthenticationToken auth = new UsernamePasswordAuthenticationToken(userId,null, List.of()); // api 2
                SecurityContextHolder.getContext().setAuthentication(auth); // api 3
            } catch (Exception e) {
                log.warn("Invalid JWT rejected: {}", e.getMessage());
            }
        }
       filterChain.doFilter(request, response);
   }
}
