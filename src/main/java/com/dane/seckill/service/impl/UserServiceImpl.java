package com.dane.seckill.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.dane.seckill.common.BusinessException;
import com.dane.seckill.dto.LoginRequest;
import com.dane.seckill.entity.User;
import com.dane.seckill.mapper.UserMapper;
import com.dane.seckill.service.UserService;
import com.dane.seckill.utils.JwtUtil;
import com.dane.seckill.utils.UserContext;
import com.dane.seckill.vo.LoginResponse;
import com.dane.seckill.vo.UserVO;
import java.time.Duration;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class UserServiceImpl implements UserService {

    private static final Duration LOGIN_TOKEN_TTL = Duration.ofHours(24);

    private final UserMapper userMapper;
    private final JwtUtil jwtUtil;
    private final StringRedisTemplate stringRedisTemplate;

    @Override
    public LoginResponse login(LoginRequest request) {
        User user = userMapper.selectOne(new LambdaQueryWrapper<User>()
                .eq(User::getPhone, request.getPhone()));
        if (user == null) {
            throw new BusinessException("用户不存在");
        }
        if (!user.getPassword().equals(request.getPassword())) {
            throw new BusinessException("手机号或密码错误");
        }

        String token = jwtUtil.generateToken(user);
        stringRedisTemplate.opsForValue().set("login:token:" + token, String.valueOf(user.getId()), LOGIN_TOKEN_TTL);
        return new LoginResponse(token, LOGIN_TOKEN_TTL.toHours(), new UserVO(user.getId(), user.getPhone(), user.getNickname()));
    }

    @Override
    public UserVO getCurrentUser() {
        UserVO currentUser = UserContext.getUser();
        if (currentUser == null) {
            throw new BusinessException("用户未登录");
        }
        return currentUser;
    }
}

