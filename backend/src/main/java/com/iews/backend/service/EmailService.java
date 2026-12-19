package com.iews.backend.service;

import com.aliyun.dm20151123.Client;
import com.aliyun.dm20151123.models.*;
import com.aliyun.teaopenapi.models.Config;
import com.iews.backend.entity.ApiConfig;
import com.iews.backend.repository.ApiConfigRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

@Service
@Slf4j
public class EmailService {
    
    @Autowired
    private ApiConfigRepository apiConfigRepository;
    
    private Client client;
    
    /**
     * 初始化阿里云 DirectMail 客户端
     */
    private Client getClient() throws Exception {
        if (client != null) {
            return client;
        }
        
        // 从数据库获取阿里云配置
        ApiConfig aliyunConfig = apiConfigRepository.findByApiName("aliyun_directmail")
                .orElseThrow(() -> new RuntimeException("未找到阿里云邮件推送配置"));
        
        String accessKeyId = aliyunConfig.getApiKey();
        String accessKeySecret = aliyunConfig.getBaseUrl();
        
        // 使用通用 endpoint，避免 DNS 解析问题
        // 如果网络环境无法访问，可以尝试使用区域 endpoint: dm.cn-hangzhou.aliyuncs.com
        Config config = new Config()
                .setAccessKeyId(accessKeyId)
                .setAccessKeySecret(accessKeySecret)
                .setEndpoint("dm.aliyuncs.com");  // 使用通用 endpoint
        
        log.info("初始化阿里云 DirectMail 客户端: endpoint=dm.aliyuncs.com, accessKeyId={}", 
            accessKeyId != null ? accessKeyId.substring(0, Math.min(8, accessKeyId.length())) + "..." : "null");
        
        client = new Client(config);
        return client;
    }
    
    /**
     * 发送过期提醒邮件
     */
    public boolean sendExpirationEmail(String toEmail, String itemName, int remainingDays) {
        String subject = String.format("【过期提醒】%s", itemName);
        String htmlBody = buildExpirationEmailContent(itemName, remainingDays);
        return sendMail(toEmail, subject, htmlBody, "有没有过期");
    }

    /**
     * 发送邮箱绑定验证码
     */
    public boolean sendBindEmailCode(String toEmail, String code) {
        String subject = "【邮箱验证】验证码";
        String htmlBody = buildVerifyCodeEmailContent(code);
        return sendMail(toEmail, subject, htmlBody, "有没有过期");
    }

    private boolean sendMail(String toEmail, String subject, String htmlBody, String fromAlias) {
        try {
            Client client = getClient();

            ApiConfig aliyunConfig = apiConfigRepository.findByApiName("aliyun_directmail")
                    .orElseThrow(() -> new RuntimeException("未找到阿里云邮件推送配置"));

            String fromAddress = aliyunConfig.getDescription();
            if (fromAddress == null || fromAddress.isEmpty()) {
                throw new RuntimeException("未配置发件人地址，请在API配置中设置description字段为发件人邮箱地址");
            }

            SingleSendMailRequest request = new SingleSendMailRequest()
                    .setAccountName(fromAddress)
                    .setFromAlias(fromAlias)
                    .setToAddress(toEmail)
                    .setSubject(subject)
                    .setHtmlBody(htmlBody)
                    .setAddressType(1)
                    .setReplyToAddress(false);

            SingleSendMailResponse response = client.singleSendMail(request);

            if (response.getStatusCode() == 200) {
                log.info("邮件发送成功: toEmail={}, subject={}", toEmail, subject);
                return true;
            } else {
                log.error("邮件发送失败: statusCode={}, toEmail={}, subject={}",
                    response.getStatusCode(), toEmail, subject);
                return false;
            }
        } catch (java.net.UnknownHostException e) {
            log.error("DNS 解析失败，无法连接到阿里云邮件服务: endpoint=dm.aliyuncs.com, toEmail={}",
                toEmail, e);
            return false;
        } catch (com.aliyun.tea.TeaUnretryableException e) {
            log.error("阿里云 SDK 不可重试异常: message={}, toEmail={}",
                e.getMessage(), toEmail, e);
            return false;
        } catch (com.aliyun.tea.TeaRetryableException e) {
            log.error("阿里云 SDK 可重试异常: message={}, toEmail={}",
                e.getMessage(), toEmail, e);
            return false;
        } catch (com.aliyun.tea.TeaException e) {
            log.error("阿里云 SDK 异常: message={}, toEmail={}",
                e.getMessage(), toEmail, e);
            return false;
        } catch (Exception e) {
            log.error("发送邮件异常: toEmail={}, errorType={}, message={}",
                toEmail, e.getClass().getSimpleName(), e.getMessage(), e);
            return false;
        }
    }
    
    /**
     * 构建过期提醒邮件内容
     */
    private String buildExpirationEmailContent(String itemName, int remainingDays) {
        StringBuilder html = new StringBuilder();
        html.append("<!DOCTYPE html>");
        html.append("<html>");
        html.append("<head>");
        html.append("<meta charset=\"UTF-8\">");
        html.append("<style>");
        html.append("body { font-family: Arial, sans-serif; line-height: 1.6; color: #333; }");
        html.append(".container { max-width: 560px; margin: 0 auto; padding: 20px; }");
        html.append(".header { background: linear-gradient(135deg, #1e3a5f, #2f5d8f); color: white; padding: 26px; text-align: center; border-radius: 12px 12px 0 0; }");
        html.append(".content { background: #f8fafc; padding: 28px; border-radius: 0 0 12px 12px; }");
        html.append(".item-box { margin: 16px 0; padding: 14px 16px; background: #fff; border: 1px solid #e2e8f0; border-radius: 10px; }");
        html.append(".item-name { font-size: 20px; font-weight: 700; color: #1e3a5f; margin: 0; }");
        html.append(".days { margin: 18px 0; padding: 16px; text-align: center; font-size: 36px; font-weight: 700; color: #1e3a5f; background: #fff; border-radius: 10px; border: 1px dashed #9fb3c8; }");
        html.append(".tips { color: #64748b; font-size: 13px; }");
        html.append("</style>");
        html.append("</head>");
        html.append("<body>");
        html.append("<div class=\"container\">");
        html.append("<div class=\"header\"><h2>物品过期提醒</h2></div>");
        html.append("<div class=\"content\">");
        html.append("<p>您好，系统检测到您有一个物品即将过期：</p>");
        html.append("<div class=\"item-box\"><p class=\"item-name\">").append(itemName).append("</p></div>");
        html.append("<p>剩余天数如下：</p>");
        html.append("<div class=\"days\">").append(remainingDays).append(" 天</div>");
        html.append("<p>请及时处理，避免浪费。</p>");
        html.append("<p class=\"tips\">此邮件由系统自动发送，请勿回复。</p>");
        html.append("</div>");
        html.append("</div>");
        html.append("</body>");
        html.append("</html>");
        return html.toString();
    }

    /**
     * 构建邮箱验证码邮件内容
     */
    private String buildVerifyCodeEmailContent(String code) {
        StringBuilder html = new StringBuilder();
        html.append("<!DOCTYPE html>");
        html.append("<html>");
        html.append("<head>");
        html.append("<meta charset=\"UTF-8\">");
        html.append("<style>");
        html.append("body { font-family: Arial, sans-serif; line-height: 1.6; color: #333; }");
        html.append(".container { max-width: 560px; margin: 0 auto; padding: 20px; }");
        html.append(".header { background: linear-gradient(135deg, #1e3a5f, #2f5d8f); color: white; padding: 26px; text-align: center; border-radius: 12px 12px 0 0; }");
        html.append(".content { background: #f8fafc; padding: 28px; border-radius: 0 0 12px 12px; }");
        html.append(".code { margin: 18px 0; padding: 16px; text-align: center; font-size: 36px; letter-spacing: 8px; font-weight: 700; color: #1e3a5f; background: #fff; border-radius: 10px; border: 1px dashed #9fb3c8; }");
        html.append(".tips { color: #64748b; font-size: 13px; }");
        html.append("</style>");
        html.append("</head>");
        html.append("<body>");
        html.append("<div class=\"container\">");
        html.append("<div class=\"header\"><h2>邮箱绑定验证</h2></div>");
        html.append("<div class=\"content\">");
        html.append("<p>您好，您正在进行邮箱绑定操作，验证码如下：</p>");
        html.append("<div class=\"code\">").append(code).append("</div>");
        html.append("<p>验证码 5 分钟内有效，请勿泄露给他人。</p>");
        html.append("<p class=\"tips\">如果这不是您的操作，请忽略本邮件。</p>");
        html.append("</div>");
        html.append("</div>");
        html.append("</body>");
        html.append("</html>");
        return html.toString();
    }
}

