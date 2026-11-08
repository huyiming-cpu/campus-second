package com.campus.campusbao.controller;

import com.campus.campusbao.common.Result;
import com.campus.campusbao.entity.Product;
import com.campus.campusbao.entity.User;
import com.campus.campusbao.repository.ProductRepository;
import com.campus.campusbao.repository.UserRepository;
import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

/**
 * 小程序（campus-mp）专用接口
 *
 * 说明：这里只做“加法”，不改动 web 端已有接口的任何逻辑。
 * - /mp/product/add ：小程序发布商品，默认直接上架（status=0）
 *   web 端 /product/add 保持原有审核流程（status=3）不变。
 * - /mp/ping        ：连通性自检，排查小程序连不上后端时很有用。
 */
@RestController
@CrossOrigin
@RequestMapping("/mp")
public class MpController {

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private UserRepository userRepository;

    /** 发布商品（小程序端直接上架） */
    @PostMapping("/product/add")
    public Result add(@RequestBody Product product, HttpSession session) {
        User loginUser = (User) session.getAttribute("loginUser");
        if (loginUser == null) {
            return Result.error("未登录");
        }

        User user = new User();
        user.setId(loginUser.getId());
        product.setUser(user);
        product.setStatus(0);   // 0 = 在售（web 端发布为 3 = 待审核）
        product.setHot(0);
        productRepository.save(product);
        return Result.success("发布成功");
    }

    /** 我的商品数量概览（小程序「我的」页用） */
    @GetMapping("/my/summary")
    public Result summary(HttpSession session) {
        User loginUser = (User) session.getAttribute("loginUser");
        if (loginUser == null) {
            return Result.error("未登录");
        }
        Map<String, Object> map = new HashMap<>();
        map.put("userId", loginUser.getId());
        map.put("username", loginUser.getUsername());
        map.put("publishCount", productRepository.findByUserId(loginUser.getId()).size());
        return Result.success(map);
    }

    /** 连通性自检 */
    @GetMapping("/ping")
    public Result ping(HttpSession session) {
        User loginUser = (User) session.getAttribute("loginUser");
        Map<String, Object> map = new HashMap<>();
        map.put("pong", true);
        map.put("loginUser", loginUser == null ? null : loginUser.getUsername());
        return Result.success(map);
    }
}
