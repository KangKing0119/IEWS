package com.iews.backend.service;

import com.aliyun.dypnsapi20170525.Client;
import com.aliyun.dypnsapi20170525.models.SendSmsVerifyCodeRequest;
import com.aliyun.dypnsapi20170525.models.SendSmsVerifyCodeResponse;
import com.aliyun.teaopenapi.models.Config;
import com.aliyun.teautil.models.RuntimeOptions;
import com.iews.backend.entity.ApiConfig;
import com.iews.backend.repository.ApiConfigRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.Random;

/**
 * 短信服务
 */
@Service
@Slf4j
public class SmsService {
    
    @Autowired
    private ApiConfigRepository apiConfigRepository;
    
    private Client client;
    
    /**
     * 初始化阿里云短信客户端
     */
    private Client getClient() throws Exception {
        if (client != null) {
            return client;
        }
        
        // 从数据库获取阿里云短信配置
        ApiConfig smsConfig = apiConfigRepository.findByApiName("aliyun_sms")
                .orElseThrow(() -> new RuntimeException("未找到阿里云短信配置"));
        
        if (smsConfig.getStatus() != 1) {
            throw new RuntimeException("阿里云短信服务未启用");
        }
        
        String accessKeyId = smsConfig.getApiKey();
        String accessKeySecret = smsConfig.getBaseUrl();
        
        Config config = new Config()
                .setAccessKeyId(accessKeyId)
                .setAccessKeySecret(accessKeySecret)
                .setEndpoint("dypnsapi.aliyuncs.com");
        
        log.info("初始化阿里云号码认证短信客户端: endpoint=dypnsapi.aliyuncs.com");
        
        client = new Client(config);
        return client;
    }
    
    /**
     * 生成6位数字验证码
     */
    public String generateCode() {
        Random random = new Random();
        int code = 100000 + random.nextInt(900000);
        return String.valueOf(code);
    }
    
    /**
     * 短信业务场景
     */
    public enum SmsScene {
        LOGIN_OR_REGISTER,     // 登录/注册
        CHANGE_OLD_PHONE,      // 修改绑定手机号（旧号验证）
        RESET_PASSWORD,        // 重置密码
        BIND_NEW_PHONE         // 绑定新手机号（新号验证）
    }

    /**
     * 发送短信验证码（按场景选择模板）
     *
     * api_configs. description 约定格式：
     * signName,loginOrRegisterTpl,changeOldPhoneTpl,resetPasswordTpl,bindNewPhoneTpl
     *
     * 示例：
     * 云渚科技验证平台,100001,100002,100003,100004
     *
     * @param phone 手机号
     * @param code 验证码
     * @param min  有效分钟数（模板含${min}时传入）
     * @param scene 场景
     */
    public boolean sendSmsCode(String phone, String code, int min, SmsScene scene) {
        try {
            Client client = getClient();

            ApiConfig smsConfig = apiConfigRepository.findByApiName("aliyun_sms")
                    .orElseThrow(() -> new RuntimeException("未找到阿里云短信配置"));

            String description = smsConfig.getDescription();
            if (description == null || description.isEmpty()) {
                throw new RuntimeException("未配置短信签名和模板，请在API配置中设置description字段");
            }

            String[] parts = description.split(",");
            if (parts.length < 2) {
                throw new RuntimeException("短信配置格式错误，应至少包含：签名,模板code...（逗号分隔）");
            }

            String signName = parts[0].trim();
            String templateCode = resolveTemplateCode(parts, scene);

            // 构建短信模板参数（JSON格式）
            // 注意：Dypnsapi 官方示例中变量用 ##code## 这种占位，但实际传参时直接传 JSON 字符串
            // 这里按你提供的模板字段来传：code 和 min
            String templateParam = String.format("{\"code\":\"%s\",\"min\":\"%d\"}", code, min);

            SendSmsVerifyCodeRequest req = new SendSmsVerifyCodeRequest()
                    .setSignName(signName)
                    .setTemplateCode(templateCode)
                    .setPhoneNumber(phone)
                    .setTemplateParam(templateParam);

            RuntimeOptions runtime = new RuntimeOptions();
            SendSmsVerifyCodeResponse resp = client.sendSmsVerifyCodeWithOptions(req, runtime);

            // Dypnsapi 返回结构与 Dysmsapi 不同，这里按返回码判断
            if (resp != null && resp.getBody() != null && "OK".equalsIgnoreCase(resp.getBody().getCode())) {
                log.info("短信发送成功: phone={}, scene={}, templateCode={}", phone, scene, templateCode);
                return true;
            } else {
                String msg = (resp != null && resp.getBody() != null) ? resp.getBody().getMessage() : "未知错误";
                log.error("短信发送失败: phone={}, scene={}, templateCode={}, message={}", phone, scene, templateCode, msg);
                return false;
            }
        } catch (Exception e) {
            log.error("发送短信异常: phone={}, scene={}, errorType={}, message={}",
                    phone, scene, e.getClass().getSimpleName(), e.getMessage(), e);
            return false;
        }
    }

    private String resolveTemplateCode(String[] parts, SmsScene scene) {
        // parts[0] 是签名
        // parts[1..] 对应不同模板；允许只配置一个模板（兜底所有场景）
        if (parts.length == 2) {
            return parts[1].trim();
        }

        return switch (scene) {
            case LOGIN_OR_REGISTER -> getPartOrFallback(parts, 1);
            case CHANGE_OLD_PHONE -> getPartOrFallback(parts, 2);
            case RESET_PASSWORD -> getPartOrFallback(parts, 3);
            case BIND_NEW_PHONE -> getPartOrFallback(parts, 4);
        };
    }

    private String getPartOrFallback(String[] parts, int index) {
        if (index >= 0 && index < parts.length && parts[index] != null && !parts[index].trim().isEmpty()) {
            return parts[index].trim();
        }
        // fallback：使用登录/注册模板（parts[1]）
        return parts[1].trim();
    }
}

