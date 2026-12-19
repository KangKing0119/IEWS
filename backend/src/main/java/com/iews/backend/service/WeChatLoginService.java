package com.iews.backend.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.iews.backend.dto.LoginResponse;
import com.iews.backend.dto.WeChatResponse;
import com.iews.backend.entity.ApiConfig;
import com.iews.backend.entity.User;
import com.iews.backend.repository.ApiConfigRepository;
import com.iews.backend.repository.UserRepository;
import com.iews.backend.util.JwtUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;

import java.time.LocalDateTime;
import java.util.Optional;

@Service
public class WeChatLoginService {

    @Autowired
    private ApiConfigRepository apiConfigRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private JwtUtil jwtUtil;

    private final WebClient webClient;
    private final ObjectMapper objectMapper;

    public WeChatLoginService() {
        this.webClient = WebClient.builder().build();
        this.objectMapper = new ObjectMapper();
    }

    /**
     * 微信登录处理
     * @param code 微信小程序临时凭证
     * @return 登录响应
     */
    public LoginResponse login(String code) {
        try {
            // 1. 向微信服务器获取openid
            String openid = getOpenidFromWeChat(code);
            if (openid == null) {
                return new LoginResponse(false, "获取微信用户信息失败");
            }

            // 2. 查询数据库中是否存在该用户
            Optional<User> existingUser = userRepository.findByOpenid(openid);
            User user;
            boolean isFirstLogin = false;  // 是否为首次登录

            if (existingUser.isPresent()) {
                // 用户已存在，更新最后登录时间
                user = existingUser.get();

                // 检查用户是否被封禁
                if (user.getIsBanned() != null && user.getIsBanned()) {
                    return new LoginResponse(false, "该账号已被封禁，请联系管理员");
                }

                user.setLastLoginTime(LocalDateTime.now());

                userRepository.save(user);
            }else {
                // 用户不存在，创建新用户
                user = new User(openid);
                user.setLastLoginTime(LocalDateTime.now());
                isFirstLogin = true;  // 标记为首次登录
                user = userRepository.save(user);
            }

            // 3. 生成JWT Token
            String token = jwtUtil.generateToken(openid, user.getId());

            // 4. 构建用户信息
            LoginResponse.UserInfo userInfo = new LoginResponse.UserInfo(
                user.getId(),
                user.getOpenid(),
                user.getEmail(),
                isFirstLogin
            );

            return new LoginResponse(true, "登录成功", token, userInfo);

        }catch (Exception e) {
            e.printStackTrace();
            return new LoginResponse(false, "登录失败：" + e.getMessage());
        }
    }

    /**
     * 向微信服务器获取openid
     * @param code 临时凭证
     * @return openid
     */
    private String getOpenidFromWeChat(String code) {
        try {
            // 从 api_configs 表中读取微信小程序配置
            // 默认 SQL 脚本中使用的名称是 "wechat"
            ApiConfig wechatConfig = apiConfigRepository.findByApiName("wechat")
                    .orElseThrow(() -> new RuntimeException("未找到微信小程序配置: wechat"));

            if (wechatConfig.getStatus() != null && wechatConfig.getStatus() != 1) {
                throw new RuntimeException("微信小程序配置已禁用");
            }

            String appId = wechatConfig.getApiKey();
            String appSecret = wechatConfig.getBaseUrl();

            if (appId == null || appId.trim().isEmpty() || appSecret == null || appSecret.trim().isEmpty()) {
                throw new RuntimeException("微信小程序配置不完整，请检查 api_configs 表中的 apiKey/baseUrl");
            }

            String url = String.format(
                    "https://api.weixin.qq.com/sns/jscode2session?appid=%s&secret=%s&js_code=%s&grant_type=authorization_code",
                    appId, appSecret, code
            );

            // 微信API返回的是text/plain格式，需要先获取字符串再手动解析JSON
            String rawResponse = webClient.get()
                    .uri(url)
                    .retrieve()
                    .bodyToMono(String.class)
                    .block();

            if (rawResponse == null || rawResponse.trim().isEmpty()) {
                return null;
            }

            // 手动解析JSON响应
            WeChatResponse response;
            try {
                response = objectMapper.readValue(rawResponse, WeChatResponse.class);
            }catch (Exception parseException) {
                return null;
            }

            if (response.isSuccess() && response.getOpenid() != null) {
                return response.getOpenid();
            }else {
                return null;
            }

        }catch (Exception e) {
            return null;
        }
    }
}
