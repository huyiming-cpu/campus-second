package com.campus.campusbao.config;

import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 极简令牌签发器（内存版）
 *
 * 作用：小程序端没有 cookie，拿不到 HttpSession。
 * 登录成功后后端签发一个 token 返回，小程序存本地，
 * 之后每次请求带 X-Token 请求头，由 TokenAuthFilter 还原成 session 里的 loginUser。
 *
 * 这样所有现有 Controller（它们都用 session.getAttribute("loginUser")）
 * 一行代码都不用改。web 端走自己的 cookie session，完全不受影响。
 *
 * 注意：token 存内存，重启后端会失效，需要重新登录。
 */
@Component
public class TokenStore {

    private final Map<String, Integer> tokens = new ConcurrentHashMap<>();

    /** 签发令牌 */
    public String issue(Integer userId) {
        if (userId == null) {
            return null;
        }
        String token = UUID.randomUUID().toString().replace("-", "");
        tokens.put(token, userId);
        return token;
    }

    /** 解析令牌 -> 用户ID，无效返回 null */
    public Integer parse(String token) {
        if (token == null || token.isEmpty()) {
            return null;
        }
        return tokens.get(token);
    }

    /** 注销令牌 */
    public void revoke(String token) {
        if (token != null) {
            tokens.remove(token);
        }
    }
}
