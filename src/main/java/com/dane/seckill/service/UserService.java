package com.dane.seckill.service;

import com.dane.seckill.dto.LoginRequest;
import com.dane.seckill.vo.LoginResponse;
import com.dane.seckill.vo.UserVO;

public interface UserService {

    LoginResponse login(LoginRequest request);

    UserVO getCurrentUser();
}

