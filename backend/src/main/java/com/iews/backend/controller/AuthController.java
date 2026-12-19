package com.iews.backend.controller;

import com.iews.backend.annotation.RequireAuth;
import com.iews.backend.dto.LoginRequest;
import com.iews.backend.dto.LoginResponse;
import com.iews.backend.dto.UpdateUserInfoRequest;
import com.iews.backend.entity.User;
import com.iews.backend.repository.UserRepository;
import com.iews.backend.service.EmailCodeService;
import com.iews.backend.service.EmailService;
import com.iews.backend.service.FileService;
import com.iews.backend.service.WeChatLoginService;
import com.iews.backend.util.InputValidator;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

@RestController
@RequestMapping("/api/auth")
public class AuthController {
    
    @Autowired
    private WeChatLoginService weChatLoginService;
    
    @Autowired
    private UserRepository userRepository;
    
    @Autowired
    private FileService fileService;

    @Autowired
    private EmailService emailService;

    @Autowired
    private EmailCodeService emailCodeService;
    
    /**
     * 微信小程序登录接口
     * @param loginRequest 登录请求，包含微信code和用户信息
     * @return 登录响应
     */
    @PostMapping("/wechat/login")
    public LoginResponse wechatLogin(@RequestBody LoginRequest loginRequest) {
        if (loginRequest.getCode() == null || loginRequest.getCode().trim().isEmpty()) {
            return new LoginResponse(false, "code参数不能为空");
        }

        return weChatLoginService.login(loginRequest.getCode());
    }
    
    /**
     * 发送邮箱绑定验证码
     */
    @RequireAuth
    @PostMapping("/user/email/code")
    public ResponseEntity<Map<String, Object>> sendEmailCode(@RequestBody UpdateUserInfoRequest request) {
        Map<String, Object> response = new HashMap<>();

        String email = request.getEmail() == null ? "" : request.getEmail().trim();
        if (email.isEmpty()) {
            response.put("success", false);
            response.put("message", "邮箱不能为空");
            return ResponseEntity.badRequest().body(response);
        }
        if (!InputValidator.isValidEmail(email)) {
            response.put("success", false);
            response.put("message", "邮箱格式不正确");
            return ResponseEntity.badRequest().body(response);
        }
        if (InputValidator.containsDangerousChars(email) || !InputValidator.isValidLength(email, 1, 100)) {
            response.put("success", false);
            response.put("message", "邮箱不合法");
            return ResponseEntity.badRequest().body(response);
        }

        long remain = emailCodeService.getRemainingSeconds(email);
        if (remain > 0) {
            response.put("success", false);
            response.put("message", "发送过于频繁，请" + remain + "秒后重试");
            return ResponseEntity.badRequest().body(response);
        }

        String code = String.valueOf((int) ((Math.random() * 9 + 1) * 100000));
        boolean saved = emailCodeService.saveCode(email, code);
        if (!saved) {
            response.put("success", false);
            response.put("message", "发送过于频繁，请稍后再试");
            return ResponseEntity.badRequest().body(response);
        }

        boolean sent = emailService.sendBindEmailCode(email, code);
        if (!sent) {
            response.put("success", false);
            response.put("message", "验证码发送失败，请稍后重试");
            return ResponseEntity.badRequest().body(response);
        }

        response.put("success", true);
        response.put("message", "验证码已发送");
        return ResponseEntity.ok(response);
    }

    /**
     * 更新用户信息接口（仅邮箱）
     */
    @RequireAuth
    @PutMapping("/user/info")
    public ResponseEntity<Map<String, Object>> updateUserInfo(
            @RequestBody UpdateUserInfoRequest request,
            HttpServletRequest httpRequest) {
        Map<String, Object> response = new HashMap<>();

        try {
            Long userId = (Long) httpRequest.getAttribute("userId");

            Optional<User> userOptional = userRepository.findById(userId);
            if (!userOptional.isPresent()) {
                response.put("success", false);
                response.put("message", "用户不存在");
                return ResponseEntity.badRequest().body(response);
            }

            User user = userOptional.get();
            if (request.getEmail() != null) {
                String email = request.getEmail().trim();
                if (!email.isEmpty()) {
                    if (!InputValidator.isValidEmail(email)) {
                        response.put("success", false);
                        response.put("message", "邮箱格式不正确");
                        return ResponseEntity.badRequest().body(response);
                    }
                    if (InputValidator.containsDangerousChars(email)) {
                        response.put("success", false);
                        response.put("message", "邮箱包含非法字符");
                        return ResponseEntity.badRequest().body(response);
                    }
                    if (!InputValidator.isValidLength(email, 1, 100)) {
                        response.put("success", false);
                        response.put("message", "邮箱长度不正确");
                        return ResponseEntity.badRequest().body(response);
                    }

                    String verifyCode = request.getVerifyCode() == null ? "" : request.getVerifyCode().trim();
                    if (!verifyCode.matches("^\\d{6}$")) {
                        response.put("success", false);
                        response.put("message", "请输入6位验证码");
                        return ResponseEntity.badRequest().body(response);
                    }
                    if (!emailCodeService.verifyCode(email, verifyCode)) {
                        response.put("success", false);
                        response.put("message", "验证码错误或已过期");
                        return ResponseEntity.badRequest().body(response);
                    }
                }
                user.setEmail(email.isEmpty() ? null : email);
            }

            userRepository.save(user);

            LoginResponse.UserInfo userInfo = new LoginResponse.UserInfo(
                user.getId(),
                user.getOpenid(),
                user.getEmail()
            );

            response.put("success", true);
            response.put("message", "更新成功");
            response.put("data", userInfo);
            return ResponseEntity.ok(response);

        } catch (Exception e) {
            response.put("success", false);
            response.put("message", "更新失败");
            return ResponseEntity.badRequest().body(response);
        }
    }
    
    /**
     * 注销账号接口
     * 注意：此操作需要二次确认，建议前端添加确认对话框
     * @param httpRequest HTTP请求（用于获取用户ID）
     * @return 注销响应
     */
    @RequireAuth
    @DeleteMapping("/user/account")
    public ResponseEntity<Map<String, Object>> deleteAccount(HttpServletRequest httpRequest) {
        Map<String, Object> response = new HashMap<>();
        
        try {
            // 从拦截器设置的属性中获取用户ID
            Long userId = (Long) httpRequest.getAttribute("userId");
            
            // 查找用户
            Optional<User> userOptional = userRepository.findById(userId);
            if (!userOptional.isPresent()) {
                response.put("success", false);
                response.put("message", "用户不存在");
                return ResponseEntity.badRequest().body(response);
            }
            
            User user = userOptional.get();

            // 删除用户（建议改为软删除，保留7天）
            userRepository.delete(user);
            
            response.put("success", true);
            response.put("message", "账号已注销");
            return ResponseEntity.ok(response);
            
        } catch (Exception e) {
            response.put("success", false);
            response.put("message", "注销失败");
            return ResponseEntity.badRequest().body(response);
        }
    }
    
}
