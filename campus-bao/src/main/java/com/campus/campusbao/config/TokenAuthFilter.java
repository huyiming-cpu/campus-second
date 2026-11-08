package com.campus.campusbao.config;

import com.campus.campusbao.entity.User;
import com.campus.campusbao.repository.UserRepository;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/**
 * 令牌 -> session 还原过滤器
 *
 * 小程序（campus-mp）的 wx.request 不维护 cookie，
 * 所以请求进来时 session 里没有 loginUser。
 *
 * 本过滤器做的事很简单：
 *   读请求头 X-Token（也兼容 URL 参数 ?token=） -> 查出用户 ->
 *   塞进 session.setAttribute("loginUser", user)
 *
 * 之后请求继续往下走，所有现有 Controller 都能像 web 端一样正常工作。
 *
 * 这是"只做加法"的关键：没有改动任何一个已有 Controller。
 */
@Component
public class TokenAuthFilter extends OncePerRequestFilter {

    @Autowired
    private TokenStore tokenStore;

    @Autowired
    private UserRepository userRepository;

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain chain) throws ServletException, IOException {
        try {
            HttpSession session = request.getSession(false);
            boolean alreadyLogin = session != null && session.getAttribute("loginUser") != null;

            if (!alreadyLogin) {
                String token = request.getHeader("X-Token");
                if (token == null || token.isEmpty()) {
                    token = request.getParameter("token");
                }
                Integer userId = tokenStore.parse(token);
                if (userId != null) {
                    User user = userRepository.findById(userId).orElse(null);
                    if (user != null) {
                        request.getSession(true).setAttribute("loginUser", user);
                    }
                }
            }
        } catch (Exception ignored) {
            // 令牌解析失败不影响正常请求，直接放行
        }

        chain.doFilter(request, response);
    }
}
