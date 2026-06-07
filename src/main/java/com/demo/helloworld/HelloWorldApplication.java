package com.demo.helloworld;

import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;
import org.springframework.data.redis.core.RedisTemplate;

@SpringBootApplication
public class HelloWorldApplication {

    public static void main(String[] args) {
        SpringApplication.run(HelloWorldApplication.class, args);
    }
}

@RestController
class UserController {
    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private RedisTemplate<String, Object> redisTemplate;

    @GetMapping("/users")
    public List<User> getUsers() {
        System.out.println("========== 1. 进入 getUsers ==========");

        // 先从 Redis 取
        List<User> userList = (List<User>) redisTemplate.opsForValue().get("userList");
        System.out.println("========== 2. Redis 查询完成 ==========");

        if (userList != null) {
            System.out.println("========== 3. Redis 有数据，直接返回 ==========");
            return userList;
        }

        // Redis 没有，查数据库
        System.out.println("========== 4. Redis 无数据，查 MySQL ==========");
        String sql = "SELECT * FROM user";
        userList = jdbcTemplate.query(sql, (rs, rowNum) -> {
            User user = new User();
            user.setId(rs.getInt("id"));
            user.setName(rs.getString("name"));
            user.setAge(rs.getInt("age"));
            return user;
        });
        System.out.println("========== 5. MySQL 查到 " + userList.size() + " 条 ==========");

        // 存到 Redis
        redisTemplate.opsForValue().set("userList", userList);
        System.out.println("========== 6. 已存入 Redis ==========");

        return userList;
    }

    @PostMapping("/user")
    public String addUser(@RequestParam String name, @RequestParam int age) {
        String sql = "INSERT INTO user (name, age) VALUES (?, ?)";
        jdbcTemplate.update(sql, name, age);
        redisTemplate.delete("userList");
        System.out.println("========== 添加用户，清空 Redis 缓存 ==========");
        return "添加成功";
    }

    @PutMapping("/user/{id}")
    public String updateUser(@PathVariable int id, @RequestParam String name, @RequestParam int age) {
        String sql = "UPDATE user SET name = ?, age = ? WHERE id = ?";
        jdbcTemplate.update(sql, name, age, id);
        redisTemplate.delete("userList");
        System.out.println("========== 修改用户，清空 Redis 缓存 ==========");
        return "修改成功";
    }

    @DeleteMapping("/user/{id}")
    public String deleteUser(@PathVariable int id) {
        String sql = "DELETE FROM user WHERE id = ?";
        jdbcTemplate.update(sql, id);
        redisTemplate.delete("userList");
        System.out.println("========== 删除用户，清空 Redis 缓存 ==========");
        return "删除成功";
    }
}

@RestController
class HelloAPI {
    @GetMapping("/hello")
    public String hello() {
        return "我成功了";
    }
}