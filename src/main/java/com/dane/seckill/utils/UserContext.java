package com.dane.seckill.utils;

import com.dane.seckill.vo.UserVO;

public final class UserContext {

    private static final ThreadLocal<UserVO> USER_HOLDER = new ThreadLocal<>();

    private UserContext() {
    }

    public static void setUser(UserVO user) {
        USER_HOLDER.set(user);
    }

    public static UserVO getUser() {
        return USER_HOLDER.get();
    }

    public static void clear() {
        USER_HOLDER.remove();
    }
}

