package com.example.javaproject.config;

import com.example.javaproject.security.JwtAuthenticationFilter;
import com.example.javaproject.security.JwtUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Autowired
    private JwtUtil jwtUtil;

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder(12);
    }

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        JwtAuthenticationFilter jwtAuthenticationFilter = new JwtAuthenticationFilter(jwtUtil);
        http.csrf(csrf -> csrf.disable())
            .sessionManagement(sm -> sm.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .authorizeHttpRequests(auth -> auth
                // 静态前端页面
                .requestMatchers("/", "/index.html", "/*.css", "/*.js", "/favicon.ico", "/static/**").permitAll()
                // 登录注册
                .requestMatchers("/api/auth/**").permitAll()
                // 纪录浏览、检索、详情、排行榜、分类列表：公开
                .requestMatchers(HttpMethod.GET, "/api/records/**").permitAll()
                .requestMatchers(HttpMethod.GET, "/api/categories/**").permitAll()
                // 挑战者
                .requestMatchers(HttpMethod.GET, "/api/applications/my").hasRole("CHALLENGER")
                .requestMatchers(HttpMethod.POST, "/api/applications").hasRole("CHALLENGER")
                .requestMatchers(HttpMethod.PUT, "/api/applications/*/withdraw").hasRole("CHALLENGER")
                // 审核员
                .requestMatchers(HttpMethod.GET, "/api/applications/pending").hasRole("ADJUDICATOR")
                .requestMatchers(HttpMethod.PUT, "/api/applications/*/review").hasRole("ADJUDICATOR")
                .requestMatchers(HttpMethod.POST, "/api/applications/*/certification").hasRole("ADJUDICATOR")
                // 申请详情：登录即可
                .requestMatchers(HttpMethod.GET, "/api/applications/*").authenticated()
                // 证据上传、通知：登录即可
                .requestMatchers("/api/evidence/**").authenticated()
                .requestMatchers("/api/notifications/**").authenticated()
                // 管理员
                .requestMatchers("/api/categories/**").hasRole("ADMIN")
                .requestMatchers(HttpMethod.POST, "/api/records").hasRole("ADMIN")
                .requestMatchers(HttpMethod.PUT, "/api/records/*").hasRole("ADMIN")
                .requestMatchers(HttpMethod.DELETE, "/api/records/*").hasRole("ADMIN")
                .requestMatchers("/api/users/**").hasRole("ADMIN")
                .requestMatchers("/api/admin/**").hasRole("ADMIN")
                .anyRequest().authenticated())
            .exceptionHandling(e -> e
                .authenticationEntryPoint((request, response, authException) -> {
                    response.setStatus(401);
                    response.setContentType("application/json;charset=UTF-8");
                    response.getWriter().write("{\"code\":401,\"message\":\"未登录或登录已失效\"}");
                })
                .accessDeniedHandler((request, response, accessDeniedException) -> {
                    response.setStatus(403);
                    response.setContentType("application/json;charset=UTF-8");
                    response.getWriter().write("{\"code\":403,\"message\":\"无权限执行该操作\"}");
                }))
            .addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class);
        return http.build();
    }
}
