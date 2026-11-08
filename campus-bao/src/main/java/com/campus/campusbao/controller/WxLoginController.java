package com.campus.campusbao.controller;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import com.campus.campusbao.common.Result;
import com.campus.campusbao.config.TokenStore;
import com.campus.campusbao.entity.User;
import com.campus.campusbao.repository.UserRepository;
import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestTemplate;

import java.util.Map;

/**
 * 微信小程序登录
 *
 * 流程：小程序端 wx.login() 拿到 code -> 调本接口 ->
 *      后端用 code + appid + secret 请求微信换 openid ->
 *      首次登录自动建号，之后直接登录 -> 返回 token
 *
 * 这个类是新增的，没有改动 LoginController 里 web 端的账号密码登录逻辑。
 */
@RestController
@CrossOrigin
@RequestMapping("/user")
public class WxLoginController {

    @Value("${weixin.appid:}")
    private String appid;

    @Value("${weixin.secret:}")
    private String secret;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private TokenStore tokenStore;

    private final RestTemplate rest = new RestTemplate();

    @PostMapping("/wxLogin")
    public Result wxLogin(@RequestBody Map<String, Object> body, HttpSession session) {
        String code = body == null ? null : (String) body.get("code");
        if (code == null || code.isEmpty()) {
            return Result.error("缺少 code");
        }
        if (appid == null || appid.isEmpty() || secret == null || secret.isEmpty()) {
            return Result.error("后端未配置微信 appid/secret（application.properties）");
        }

        String url = "https://api.weixin.qq.com/sns/jscode2session?appid=" + appid
                + "&secret=" + secret
                + "&js_code=" + code
                + "&grant_type=authorization_code";

        String resp;
        try {
            resp = rest.getForObject(url, String.class);
        } catch (Exception e) {
            e.printStackTrace();
            return Result.error("请求微信接口失败：" + e.getMessage());
        }

        JSONObject json;
        try {
            json = JSON.parseObject(resp);
        } catch (Exception e) {
            return Result.error("微信返回解析失败：" + resp);
        }

        String openid = json.getString("openid");
        if (openid == null || openid.isEmpty()) {
            int errcode = json.getIntValue("errcode");
            return Result.error("微信登录失败（errcode=" + errcode + "）：" + json.getString("errmsg"));
        }

        // 已存在 -> 直接登录；不存在 -> 自动建号
        User user = userRepository.findByOpenid(openid);
        if (user == null) {
            String nickname = (String) (body == null ? null : body.get("nickname"));
            if (nickname == null || nickname.trim().isEmpty()) {
                nickname = "微信用户" + openid.substring(Math.max(0, openid.length() - 4));
            }
            user = new User();
            user.setOpenid(openid);
            user.setUsername(nickname);
            user.setPassword("wx_openid_" + openid); // 微信用户不走密码登录
            user.setCreditScore(60);
            user.setCreditLevel("良好");
            user.setAvatar("default.jpg");
            user.setUniversity("未填写");
            user.setDescription("这个人很懒，什么都没留下~");
            user = userRepository.save(user);
        }

        // 建立登录态（session 与 web 端一致，方便复用所有已有接口）
        session.setAttribute("loginUser", user);

        // 签发 token，小程序端存本地，之后每次请求带 X-Token
        String token = tokenStore.issue(user.getId());
        user.setToken(token);

        return Result.success(user);
    }

    /** 退出登录 */
    @PostMapping("/wxLogout")
    public Result wxLogout(HttpSession session) {
        session.removeAttribute("loginUser");
        return Result.success("已退出");
    }
}
