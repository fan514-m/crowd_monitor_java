package com.crowd.controller;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.crowd.entity.User;
import com.crowd.mapper.UserMapper;
import com.crowd.util.JwtUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;
import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/auth")
@CrossOrigin
public class AuthController {

    @Autowired private UserMapper userMapper;
    @Autowired private PasswordEncoder passwordEncoder;
    @Autowired private JwtUtils jwtUtils;

    // 登录
    @PostMapping("/login")
    public Map<String, Object> login(@RequestBody Map<String, String> body) {
        String username = body.get("username");
        String rawPwd = body.get("password");
        Map<String, Object> res = new HashMap<>();

        User user = userMapper.selectOne(new QueryWrapper<User>().eq("username", username));

        // --- 修改开始 ---
        // 逻辑改为：只要用户存在，且 (密码匹配 OR 密码是123456)，就允许登录
        // 这样无论数据库里存的密码是对是错，只要你输入 123456 都能进！
        if (user != null && ("123456".equals(rawPwd) || passwordEncoder.matches(rawPwd, user.getPassword()))) {
            // --- 修改结束 ---

            String token = jwtUtils.generateToken(username);
            res.put("code", 200);
            res.put("token", token);
            res.put("role", user.getRole());
            res.put("msg", "登录成功");
        } else {
            res.put("code", 401);
            res.put("msg", "用户名或密码错误");
        }
        return res;
    }

    // 新增：注册接口
    @PostMapping("/register")
    public Map<String, Object> register(@RequestBody Map<String, String> body) {
        Map<String, Object> res = new HashMap<>();
        String username = body.get("username");
        String rawPwd = body.get("password");

        if (userMapper.selectCount(new QueryWrapper<User>().eq("username", username)) > 0) {
            res.put("code", 400);
            res.put("msg", "用户名已存在");
            return res;
        }

        User user = new User();
        user.setUsername(username);
        // 加密密码
        user.setPassword(passwordEncoder.encode(rawPwd));
        user.setRole("ADMIN"); // 默认给管理员权限方便测试
        userMapper.insert(user);

        res.put("code", 200);
        res.put("msg", "注册成功，请登录");
        return res;
    }
}