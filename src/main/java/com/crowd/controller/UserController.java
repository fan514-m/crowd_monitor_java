package com.crowd.controller;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.crowd.entity.User;
import com.crowd.mapper.UserMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/users")
@CrossOrigin
public class UserController {

    @Autowired private UserMapper userMapper;
    @Autowired private PasswordEncoder passwordEncoder;

    // 获取用户列表
    @GetMapping
    public List<User> getUserList() {
        return userMapper.selectList(null);
    }

    // 新增用户
    @PostMapping("/add")
    public String addUser(@RequestBody User user) {
        // 检查重名
        if (userMapper.selectCount(new QueryWrapper<User>().eq("username", user.getUsername())) > 0) {
            return "USERNAME_EXIST";
        }
        user.setPassword(passwordEncoder.encode(user.getPassword()));
        userMapper.insert(user);
        return "SUCCESS";
    }

    // 删除用户
    @DeleteMapping("/{id}")
    public String deleteUser(@PathVariable Long id) {
        userMapper.deleteById(id);
        return "SUCCESS";
    }

    // 重置密码 (可选)
    @PostMapping("/reset/{id}")
    public String resetPassword(@PathVariable Long id) {
        User user = userMapper.selectById(id);
        if(user != null) {
            user.setPassword(passwordEncoder.encode("123456")); // 重置为默认密码
            userMapper.updateById(user);
            return "SUCCESS";
        }
        return "USER_NOT_FOUND";
    }
}