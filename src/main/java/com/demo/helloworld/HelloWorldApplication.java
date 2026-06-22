package com.demo.helloworld;

import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;
import org.springframework.context.annotation.Bean;
import org.springframework.web.servlet.config.annotation.CorsRegistry;

@SpringBootApplication
public class HelloWorldApplication implements WebMvcConfigurer {

    public static void main(String[] args) {
        SpringApplication.run(HelloWorldApplication.class, args);
    }

    // 跨域配置
    @Bean
    public WebMvcConfigurer corsConfigurer() {
        return new WebMvcConfigurer() {
            @Override
            public void addCorsMappings(CorsRegistry registry) {
                registry.addMapping("/**")
                        .allowedOrigins("*")
                        .allowedMethods("*")
                        .allowedHeaders("*");
            }
        };
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(new JwtInterceptor())
                .addPathPatterns("/**")
                .excludePathPatterns("/login", "/swagger-ui/**", "/api-docs/**", "/swagger.html");
    }

    @RestController
    class UserController {

        @Autowired
        private JdbcTemplate jdbcTemplate;

        @Autowired
        private RedisTemplate<String, Object> redisTemplate;

        // 登录接口
        @PostMapping("/login")
        public Result<String> login(@RequestParam String username, @RequestParam String password) {
            if ("admin".equals(username) && "123456".equals(password)) {
                String token = JwtUtil.generateToken(username);
                return Result.success("登录成功，token: " + token);
            }
            throw new BusinessException(500, "用户名或密码错误");
        }

        // 1. 根据 ID 查询单个用户（带 Redis 缓存）
        @GetMapping("/user/{id}")
        public Result<User> getUserById(@PathVariable int id) {
            String cacheKey = "user:" + id;

            User user = (User) redisTemplate.opsForValue().get(cacheKey);
            if (user != null) {
                System.out.println("从 Redis 缓存读取用户 " + id);
                return Result.success(user);
            }

            System.out.println("从 MySQL 查询用户 " + id);
            String sql = "SELECT * FROM user WHERE id = ?";
            user = jdbcTemplate.queryForObject(sql, (rs, rowNum) -> {
                User u = new User();
                u.setId(rs.getInt("id"));
                u.setName(rs.getString("name"));
                u.setAge(rs.getInt("age"));
                return u;
            }, id);

            if (user != null) {
                redisTemplate.opsForValue().set(cacheKey, user);
                System.out.println("用户 " + id + " 已存入 Redis");
            }

            return Result.success(user);
        }

        // 2. 查询所有用户（带 Redis 缓存）
        @GetMapping("/users")
        public Result<List<User>> getUsers() {
            System.out.println("========== 1. 进入 getUsers ==========");

            List<User> userList = (List<User>) redisTemplate.opsForValue().get("userList");
            System.out.println("========== 2. Redis 查询完成 ==========");

            if (userList != null) {
                System.out.println("========== 3. Redis 有数据，直接返回 ==========");
                return Result.success(userList);
            }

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

            redisTemplate.opsForValue().set("userList", userList);
            System.out.println("========== 6. 已存入 Redis ==========");

            return Result.success(userList);
        }

        // 3. 条件查询：年龄大于指定值（带 Redis 缓存）
        @GetMapping("/users/age")
        public Result<List<User>> getUsersByAge(@RequestParam int minAge) {
            String cacheKey = "users:age:" + minAge;

            List<User> userList = (List<User>) redisTemplate.opsForValue().get(cacheKey);
            if (userList != null) {
                System.out.println("从 Redis 缓存读取年龄 > " + minAge + " 的用户");
                return Result.success(userList);
            }

            System.out.println("从 MySQL 查询年龄 > " + minAge + " 的用户");
            String sql = "SELECT * FROM user WHERE age > ?";
            userList = jdbcTemplate.query(sql, (rs, rowNum) -> {
                User user = new User();
                user.setId(rs.getInt("id"));
                user.setName(rs.getString("name"));
                user.setAge(rs.getInt("age"));
                return user;
            }, minAge);

            redisTemplate.opsForValue().set(cacheKey, userList);
            System.out.println("年龄 > " + minAge + " 的用户列表已存入 Redis");

            return Result.success(userList);
        }

        // 4. 添加用户
        @PostMapping("/user")
        public Result<String> addUser(@RequestParam String name, @RequestParam int age) {
            String sql = "INSERT INTO user (name, age) VALUES (?, ?)";
            jdbcTemplate.update(sql, name, age);
            redisTemplate.delete("userList");
            System.out.println("========== 添加用户，清空 Redis 缓存 ==========");
            return Result.success("添加成功");
        }

        // 5. 修改用户
        @PutMapping("/user/{id}")
        public Result<String> updateUser(@PathVariable int id, @RequestParam String name, @RequestParam int age) {
            String sql = "UPDATE user SET name = ?, age = ? WHERE id = ?";
            jdbcTemplate.update(sql, name, age, id);
            redisTemplate.delete("userList");
            redisTemplate.delete("user:" + id);
            System.out.println("========== 修改用户 " + id + "，清空缓存 ==========");
            return Result.success("修改成功");
        }

        // 6. 删除用户
        @DeleteMapping("/user/{id}")
        public Result<String> deleteUser(@PathVariable int id) {
            String sql = "DELETE FROM user WHERE id = ?";
            jdbcTemplate.update(sql, id);
            redisTemplate.delete("userList");
            redisTemplate.delete("user:" + id);
            System.out.println("========== 删除用户 " + id + "，清空缓存 ==========");
            return Result.success("删除成功");
        }
    }

    @RestController
    class HelloAPI {
        @GetMapping("/hello")
        public Result<String> hello() {
            return Result.success("我成功了 - 来自 my-feature 分支");
        }

        @GetMapping("/info")
        public Result<String> info() {
            return Result.success("这是 my-feature 分支上的新接口");
        }
    }
}