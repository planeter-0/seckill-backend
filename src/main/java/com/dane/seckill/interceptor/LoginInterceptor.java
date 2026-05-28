package com.dane.seckill.interceptor;

import com.dane.seckill.common.Result;
import com.dane.seckill.utils.JwtUtil;
import com.dane.seckill.utils.UserContext;
import com.dane.seckill.vo.UserVO;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.servlet.HandlerInterceptor;

@Component
@RequiredArgsConstructor
public class LoginInterceptor implements HandlerInterceptor {

    private final JwtUtil jwtUtil;
    private final StringRedisTemplate stringRedisTemplate;
    private final ObjectMapper objectMapper;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        String authorization = request.getHeader("Authorization");
        if (!StringUtils.hasText(authorization) || !authorization.startsWith("Bearer ")) {
            writeUnauthorized(response, "未登录或 token 缺失");
            return false;
        }

        String token = authorization.substring(7);
        if (!jwtUtil.validateToken(token)) {
            writeUnauthorized(response, "token 无效或已过期");
            return false;
        }

        String tokenKey = "login:token:" + token;
        String cachedUserId = stringRedisTemplate.opsForValue().get(tokenKey);
        if (!StringUtils.hasText(cachedUserId)) {
            writeUnauthorized(response, "登录状态已失效");
            return false;
        }

        Long userId = jwtUtil.getUserId(token);
        String phone = jwtUtil.getPhone(token);
        String nickname = jwtUtil.getNickname(token);
        UserContext.setUser(new UserVO(userId, phone, nickname));
        return true;
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler, Exception ex) {
        UserContext.clear();
    }

    private void writeUnauthorized(HttpServletResponse response, String message) throws Exception {
        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        response.setContentType("application/json;charset=UTF-8");
        response.getWriter().write(objectMapper.writeValueAsString(Result.unauthorized(message)));
    }
}

