package com.iews.backend.controller;

import com.iews.backend.annotation.RequireAuth;
import com.iews.backend.dto.*;
import com.iews.backend.service.AdminService;
import com.iews.backend.service.CaptchaService;
import com.iews.backend.service.OperationLogService;
import com.iews.backend.service.SmsService;
import com.iews.backend.service.SmsCodeService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 管理员控制器
 */
@RestController
@RequestMapping("/api/admin")
public class AdminController {
    
    @Autowired
    private AdminService adminService;
    
    @Autowired
    private CaptchaService captchaService;
    
    @Autowired
    private OperationLogService operationLogService;
    
    @Autowired
    private SmsService smsService;
    
    @Autowired
    private SmsCodeService smsCodeService;
    
    /**
     * 获取验证码
     */
    @GetMapping("/captcha")
    public ResponseEntity<Map<String, Object>> getCaptcha() {
        try {
            Map<String, String> captcha = captchaService.generateCaptcha();
            
            Map<String, Object> result = new HashMap<>();
            result.put("code", 200);
            result.put("data", captcha);
            return ResponseEntity.ok(result);
            
        } catch (Exception e) {
            Map<String, Object> result = new HashMap<>();
            result.put("code", 400);
            result.put("message", "生成验证码失败");
            return ResponseEntity.badRequest().body(result);
        }
    }
    
    /**
     * 管理员注册
     */
    @PostMapping("/register")
    public ResponseEntity<Map<String, Object>> register(@RequestBody AdminRegisterRequest request) {
        try {
            AdminResponse admin = adminService.register(request);
            Map<String, Object> result = new HashMap<>();
            result.put("code", 200);
            result.put("message", "注册成功");
            result.put("data", admin);
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            Map<String, Object> result = new HashMap<>();
            result.put("code", 400);
            result.put("message", e.getMessage());
            return ResponseEntity.badRequest().body(result);
        }
    }

    /**
     * 发送短信验证码
     */
    @PostMapping("/send-sms-code")
    public ResponseEntity<Map<String, Object>> sendSmsCode(@RequestBody Map<String, String> request) {
        try {
            String usernameOrPhone = request.get("username");
            String captcha = request.get("captcha");
            String captchaKey = request.get("captchaKey");
            
            if (usernameOrPhone == null || usernameOrPhone.trim().isEmpty()) {
                Map<String, Object> result = new HashMap<>();
                result.put("code", 400);
                result.put("message", "请输入用户名或手机号");
                return ResponseEntity.badRequest().body(result);
            }
            
            // 验证图形验证码
            if (!captchaService.verifyCaptcha(captchaKey, captcha)) {
                Map<String, Object> result = new HashMap<>();
                result.put("code", 400);
                result.put("message", "图形验证码错误或已过期");
                return ResponseEntity.badRequest().body(result);
            }
            
            // 判断是用户名还是手机号，获取手机号
            String phone = null;
            if (isPhoneNumber(usernameOrPhone)) {
                phone = usernameOrPhone.trim();
            } else {
                // 根据用户名查找管理员
                com.iews.backend.entity.Admin admin = adminService.findByUsername(usernameOrPhone);
                if (admin == null) {
                    Map<String, Object> result = new HashMap<>();
                    result.put("code", 400);
                    result.put("message", "用户名不存在");
                    return ResponseEntity.badRequest().body(result);
                }
                phone = admin.getPhone();
                if (phone == null || phone.trim().isEmpty()) {
                    Map<String, Object> result = new HashMap<>();
                    result.put("code", 400);
                    result.put("message", "该账号未绑定手机号");
                    return ResponseEntity.badRequest().body(result);
                }
            }
            
            // 检查发送间隔
            if (!smsCodeService.canSend(phone)) {
                long remaining = smsCodeService.getRemainingSeconds(phone);
                Map<String, Object> result = new HashMap<>();
                result.put("code", 400);
                result.put("message", "发送过于频繁，请" + remaining + "秒后再试");
                return ResponseEntity.badRequest().body(result);
            }
            
            // 生成验证码
            String code = smsService.generateCode();
            
            // 发送短信（改密场景使用 RESET_PASSWORD 模板，避免和登录注册共用频控）
            boolean success = smsService.sendSmsCode(phone, code, 5, SmsService.SmsScene.RESET_PASSWORD);
            if (!success) {
                Map<String, Object> result = new HashMap<>();
                result.put("code", 400);
                result.put("message", "短信发送失败，请稍后重试");
                return ResponseEntity.badRequest().body(result);
            }
            
            // 保存验证码
            smsCodeService.saveCode(phone, code);
            
            Map<String, Object> result = new HashMap<>();
            result.put("code", 200);
            result.put("message", "短信验证码已发送");
            return ResponseEntity.ok(result);
            
        } catch (Exception e) {
            Map<String, Object> result = new HashMap<>();
            result.put("code", 400);
            result.put("message", e.getMessage());
            return ResponseEntity.badRequest().body(result);
        }
    }
    
    /**
     * 判断字符串是否为手机号
     */
    private boolean isPhoneNumber(String str) {
        if (str == null || str.trim().isEmpty()) {
            return false;
        }
        return str.trim().matches("^1[3-9]\\d{9}$");
    }
    
    /**
     * 管理员登录
     */
    @PostMapping("/login")
    public ResponseEntity<Map<String, Object>> login(@RequestBody AdminLoginRequest request, HttpServletRequest httpRequest) {
        try {
            AdminLoginResponse response = adminService.login(request);
            
            // 记录登录日志
            operationLogService.log(
                response.getAdminId(),
                "登录",
                "管理员登录系统",
                null,
                null,
                getClientIp(httpRequest),
                httpRequest.getHeader("User-Agent")
            );
            
            Map<String, Object> result = new HashMap<>();
            result.put("code", 200);
            result.put("message", "登录成功");
            result.put("data", response);
            return ResponseEntity.ok(result);
            
        } catch (Exception e) {
            Map<String, Object> result = new HashMap<>();
            result.put("code", 400);
            result.put("message", e.getMessage());
            return ResponseEntity.badRequest().body(result);
        }
    }
    
    /**
     * root 专用：提升管理员为2级高级管理员
     * 安全修复：添加权限验证，确保只有root管理员可以执行此操作
     */
    @RequireAuth(requireAdmin = true)
    @PostMapping("/promote")
    public ResponseEntity<Map<String, Object>> promote(
            @RequestBody PromoteAdminRequest request,
            HttpServletRequest httpRequest) {
        try {
            if (request.getAdminId() == null) {
                Map<String, Object> result = new HashMap<>();
                result.put("code", 400);
                result.put("message", "adminId不能为空");
                return ResponseEntity.badRequest().body(result);
            }

            // 从拦截器设置的属性中获取管理员ID
            Long operatorAdminId = (Long) httpRequest.getAttribute("adminId");
            
            // 验证操作者是否为root管理员
            com.iews.backend.entity.Admin operator = adminService.getAdminEntityById(operatorAdminId);
            if (operator == null) {
                Map<String, Object> result = new HashMap<>();
                result.put("code", 403);
                result.put("message", "管理员不存在");
                return ResponseEntity.status(403).body(result);
            }
            
            if (!AdminService.ROLE_ROOT.equals(operator.getRole())) {
                Map<String, Object> result = new HashMap<>();
                result.put("code", 403);
                result.put("message", "无权限：仅root管理员可提升权限");
                return ResponseEntity.status(403).body(result);
            }

            adminService.promoteToAdvanced(operatorAdminId, request.getAdminId());
            operationLogService.log(
                    operatorAdminId,
                    "提升管理员",
                    "提升管理员为高级管理员: " + request.getAdminId(),
                    "admins",
                    request.getAdminId()
            );

            Map<String, Object> result = new HashMap<>();
            result.put("code", 200);
            result.put("message", "提升成功");
            return ResponseEntity.ok(result);

        } catch (Exception e) {
            Map<String, Object> result = new HashMap<>();
            result.put("code", 400);
            result.put("message", e.getMessage());
            return ResponseEntity.badRequest().body(result);
        }
    }

    /**
     * 获取所有管理员
     */
    @GetMapping("/list")
    public ResponseEntity<Map<String, Object>> getAllAdmins() {
        try {
            List<AdminResponse> admins = adminService.getAllAdmins();
            
            Map<String, Object> result = new HashMap<>();
            result.put("code", 200);
            result.put("data", admins);
            return ResponseEntity.ok(result);
            
        } catch (Exception e) {
            Map<String, Object> result = new HashMap<>();
            result.put("code", 400);
            result.put("message", e.getMessage());
            return ResponseEntity.badRequest().body(result);
        }
    }
    
    /**
     * 获取管理员详情
     */
    @GetMapping("/{id}")
    public ResponseEntity<Map<String, Object>> getAdminById(@PathVariable Long id) {
        try {
            AdminResponse admin = adminService.getAdminById(id);
            
            Map<String, Object> result = new HashMap<>();
            result.put("code", 200);
            result.put("data", admin);
            return ResponseEntity.ok(result);
            
        } catch (Exception e) {
            Map<String, Object> result = new HashMap<>();
            result.put("code", 400);
            result.put("message", e.getMessage());
            return ResponseEntity.badRequest().body(result);
        }
    }
    
    /**
     * 创建管理员
     */
    @PostMapping("/create")
    public ResponseEntity<Map<String, Object>> createAdmin(
            @RequestBody CreateAdminRequest request,
            @RequestHeader("Admin-Id") Long adminId) {
        try {
            // 权限：3级可增删改查1/2级；2级仅可增删改查1级
            com.iews.backend.entity.Admin operator = adminService.getAdminEntityById(adminId);
            if (operator == null) {
                throw new RuntimeException("管理员不存在");
            }
            String opRole = operator.getRole();
            if (AdminService.ROLE_ADVANCED.equals(opRole)) {
                // 2级只能创建1级
                if (request.getRole() != null && !AdminService.ROLE_NORMAL.equals(request.getRole())) {
                    throw new RuntimeException("无权限：2级管理员只能创建1级管理员");
                }
            } else if (!AdminService.ROLE_ROOT.equals(opRole)) {
                // 1级不能管理管理员
                throw new RuntimeException("无权限：仅2级/3级管理员可创建管理员");
            }

            AdminResponse admin = adminService.createAdmin(request);
            
            // 记录操作日志
            operationLogService.log(
                adminId,
                "创建管理员",
                "创建管理员: " + request.getUsername(),
                "admins",
                admin.getId()
            );
            
            Map<String, Object> result = new HashMap<>();
            result.put("code", 200);
            result.put("message", "创建成功");
            result.put("data", admin);
            return ResponseEntity.ok(result);
            
        } catch (Exception e) {
            Map<String, Object> result = new HashMap<>();
            result.put("code", 400);
            result.put("message", e.getMessage());
            return ResponseEntity.badRequest().body(result);
        }
    }
    
    /**
     * 更新管理员
     */
    @PutMapping("/{id}")
    public ResponseEntity<Map<String, Object>> updateAdmin(
            @PathVariable Long id,
            @RequestBody CreateAdminRequest request,
            @RequestHeader("Admin-Id") Long adminId) {
        try {
            // 权限：3级可改1/2级(可改等级为1/2)；2级仅可改1级(且不可改等级)
            com.iews.backend.entity.Admin operator = adminService.getAdminEntityById(adminId);
            if (operator == null) {
                throw new RuntimeException("管理员不存在");
            }
            com.iews.backend.entity.Admin target = adminService.getAdminEntityById(id);
            if (target == null) {
                throw new RuntimeException("管理员不存在");
            }

            String opRole = operator.getRole();
            String targetRole = target.getRole();

            if (AdminService.ROLE_ROOT.equals(opRole)) {
                // 3级管理员不能编辑/创建/删除3级管理员（页面要求隐藏3级）
                if (AdminService.ROLE_ROOT.equals(targetRole)) {
                    throw new RuntimeException("无权限：不可编辑3级管理员");
                }
                // 3级允许把对方改为1级或2级，不允许改成3级
                if (request.getRole() != null && AdminService.ROLE_ROOT.equals(request.getRole())) {
                    throw new RuntimeException("无权限：不可将管理员设置为3级");
                }
            } else if (AdminService.ROLE_ADVANCED.equals(opRole)) {
                // 2级只能管理1级
                if (!AdminService.ROLE_NORMAL.equals(targetRole)) {
                    throw new RuntimeException("无权限：2级管理员只能编辑1级管理员");
                }
                // 2级无编辑等级权限：强制保持原等级
                request.setRole(targetRole);
            } else {
                throw new RuntimeException("无权限：仅2级/3级管理员可编辑管理员");
            }

            AdminResponse admin = adminService.updateAdmin(id, request);
            
            // 记录操作日志
            operationLogService.log(
                adminId,
                "更新管理员",
                "更新管理员: " + request.getUsername(),
                "admins",
                id
            );
            
            Map<String, Object> result = new HashMap<>();
            result.put("code", 200);
            result.put("message", "更新成功");
            result.put("data", admin);
            return ResponseEntity.ok(result);
            
        } catch (Exception e) {
            Map<String, Object> result = new HashMap<>();
            result.put("code", 400);
            result.put("message", e.getMessage());
            return ResponseEntity.badRequest().body(result);
        }
    }
    
    /**
     * 删除管理员
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<Map<String, Object>> deleteAdmin(
            @PathVariable Long id,
            @RequestHeader("Admin-Id") Long adminId) {
        try {
            // 权限：3级可删1/2级；2级仅可删1级；且都不能删3级
            com.iews.backend.entity.Admin operator = adminService.getAdminEntityById(adminId);
            if (operator == null) {
                throw new RuntimeException("管理员不存在");
            }
            com.iews.backend.entity.Admin target = adminService.getAdminEntityById(id);
            if (target == null) {
                throw new RuntimeException("管理员不存在");
            }

            String opRole = operator.getRole();
            String targetRole = target.getRole();

            if (AdminService.ROLE_ROOT.equals(targetRole)) {
                throw new RuntimeException("无权限：不可删除3级管理员");
            }

            if (AdminService.ROLE_ROOT.equals(opRole)) {
                // ok
            } else if (AdminService.ROLE_ADVANCED.equals(opRole)) {
                if (!AdminService.ROLE_NORMAL.equals(targetRole)) {
                    throw new RuntimeException("无权限：2级管理员只能删除1级管理员");
                }
            } else {
                throw new RuntimeException("无权限：仅2级/3级管理员可删除管理员");
            }

            adminService.deleteAdmin(id);
            
            // 记录操作日志
            operationLogService.log(
                adminId,
                "删除管理员",
                "删除管理员ID: " + id,
                "admins",
                id
            );
            
            Map<String, Object> result = new HashMap<>();
            result.put("code", 200);
            result.put("message", "删除成功");
            return ResponseEntity.ok(result);
            
        } catch (Exception e) {
            Map<String, Object> result = new HashMap<>();
            result.put("code", 400);
            result.put("message", e.getMessage());
            return ResponseEntity.badRequest().body(result);
        }
    }
    
    /**
     * 发送修改密码短信验证码
     */
    @PostMapping("/send-change-password-sms")
    public ResponseEntity<Map<String, Object>> sendChangePasswordSms(
            @RequestBody Map<String, String> request,
            @RequestHeader("Admin-Id") Long adminId) {
        try {
            String captcha = request.get("captcha");
            String captchaKey = request.get("captchaKey");
            
            // 获取管理员信息
            com.iews.backend.entity.Admin admin = adminService.getAdminEntityById(adminId);
            if (admin == null) {
                Map<String, Object> result = new HashMap<>();
                result.put("code", 400);
                result.put("message", "管理员不存在");
                return ResponseEntity.badRequest().body(result);
            }
            
            // 检查是否绑定手机号
            if (admin.getPhone() == null || admin.getPhone().trim().isEmpty()) {
                Map<String, Object> result = new HashMap<>();
                result.put("code", 400);
                result.put("message", "该账号未绑定手机号，请使用图形验证码");
                return ResponseEntity.badRequest().body(result);
            }
            
            // 验证图形验证码
            if (!captchaService.verifyCaptcha(captchaKey, captcha)) {
                Map<String, Object> result = new HashMap<>();
                result.put("code", 400);
                result.put("message", "图形验证码错误或已过期");
                return ResponseEntity.badRequest().body(result);
            }
            
            String phone = admin.getPhone();
            
            // 检查发送间隔
            if (!smsCodeService.canSend(phone)) {
                long remaining = smsCodeService.getRemainingSeconds(phone);
                Map<String, Object> result = new HashMap<>();
                result.put("code", 400);
                result.put("message", "发送过于频繁，请" + remaining + "秒后再试");
                return ResponseEntity.badRequest().body(result);
            }
            
            // 生成验证码
            String code = smsService.generateCode();
            
            // 发送短信
            boolean success = smsService.sendSmsCode(phone, code, 5, SmsService.SmsScene.LOGIN_OR_REGISTER);
            if (!success) {
                Map<String, Object> result = new HashMap<>();
                result.put("code", 400);
                result.put("message", "短信发送失败，请稍后重试");
                return ResponseEntity.badRequest().body(result);
            }
            
            // 保存验证码
            smsCodeService.saveCode(phone, code);
            
            Map<String, Object> result = new HashMap<>();
            result.put("code", 200);
            result.put("message", "短信验证码已发送");
            return ResponseEntity.ok(result);
            
        } catch (Exception e) {
            Map<String, Object> result = new HashMap<>();
            result.put("code", 400);
            result.put("message", e.getMessage());
            return ResponseEntity.badRequest().body(result);
        }
    }
    
    /**
     * 获取当前管理员手机号绑定信息
     */
    @GetMapping("/me/phone")
    public ResponseEntity<Map<String, Object>> getMyPhone(@RequestHeader("Admin-Id") Long adminId) {
        try {
            com.iews.backend.entity.Admin admin = adminService.getAdminEntityById(adminId);
            Map<String, Object> data = new HashMap<>();
            data.put("phone", admin.getPhone());
            data.put("hasPhone", admin.getPhone() != null && !admin.getPhone().trim().isEmpty());

            Map<String, Object> result = new HashMap<>();
            result.put("code", 200);
            result.put("data", data);
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            Map<String, Object> result = new HashMap<>();
            result.put("code", 400);
            result.put("message", e.getMessage());
            return ResponseEntity.badRequest().body(result);
        }
    }

    /**
     * 发送修改手机号【旧手机号】验证码（需要图形验证码）
     */
    @PostMapping("/phone/send-old-phone-code")
    public ResponseEntity<Map<String, Object>> sendOldPhoneCode(
            @RequestBody SendPhoneChangeCodeRequest request,
            @RequestHeader("Admin-Id") Long adminId) {
        try {
            // 图形验证码校验
            if (!captchaService.verifyCaptcha(request.getCaptchaKey(), request.getCaptcha())) {
                Map<String, Object> result = new HashMap<>();
                result.put("code", 400);
                result.put("message", "图形验证码错误或已过期");
                return ResponseEntity.badRequest().body(result);
            }

            com.iews.backend.entity.Admin admin = adminService.getAdminEntityById(adminId);
            String oldPhone = admin.getPhone();
            if (oldPhone == null || oldPhone.trim().isEmpty()) {
                Map<String, Object> result = new HashMap<>();
                result.put("code", 400);
                result.put("message", "当前账号未绑定手机号");
                return ResponseEntity.badRequest().body(result);
            }

            if (!smsCodeService.canSend(oldPhone)) {
                long remaining = smsCodeService.getRemainingSeconds(oldPhone);
                Map<String, Object> result = new HashMap<>();
                result.put("code", 400);
                result.put("message", "发送过于频繁，请" + remaining + "秒后再试");
                return ResponseEntity.badRequest().body(result);
            }

            String code = smsService.generateCode();
            boolean success = smsService.sendSmsCode(oldPhone, code, 5, SmsService.SmsScene.CHANGE_OLD_PHONE);
            if (!success) {
                Map<String, Object> result = new HashMap<>();
                result.put("code", 400);
                result.put("message", "短信发送失败，请稍后重试");
                return ResponseEntity.badRequest().body(result);
            }

            smsCodeService.saveCode(oldPhone, code);

            Map<String, Object> result = new HashMap<>();
            result.put("code", 200);
            result.put("message", "短信验证码已发送");
            return ResponseEntity.ok(result);

        } catch (Exception e) {
            Map<String, Object> result = new HashMap<>();
            result.put("code", 400);
            result.put("message", e.getMessage());
            return ResponseEntity.badRequest().body(result);
        }
    }

    /**
     * 发送修改手机号【新手机号】验证码（需要图形验证码）
     */
    @PostMapping("/phone/send-new-phone-code")
    public ResponseEntity<Map<String, Object>> sendNewPhoneCode(
            @RequestBody SendPhoneChangeCodeRequest request,
            @RequestHeader("Admin-Id") Long adminId) {
        try {
            // 图形验证码校验
            if (!captchaService.verifyCaptcha(request.getCaptchaKey(), request.getCaptcha())) {
                Map<String, Object> result = new HashMap<>();
                result.put("code", 400);
                result.put("message", "图形验证码错误或已过期");
                return ResponseEntity.badRequest().body(result);
            }

            if (request.getPhone() == null || request.getPhone().trim().isEmpty()) {
                Map<String, Object> result = new HashMap<>();
                result.put("code", 400);
                result.put("message", "请输入新手机号");
                return ResponseEntity.badRequest().body(result);
            }

            String newPhone = request.getPhone().trim();
            if (!newPhone.matches("^1[3-9]\\d{9}$")) {
                Map<String, Object> result = new HashMap<>();
                result.put("code", 400);
                result.put("message", "新手机号格式不正确");
                return ResponseEntity.badRequest().body(result);
            }

            // 新手机号不能已被其他管理员绑定
            if (adminService.isPhoneUsedByOtherAdmin(adminId, newPhone)) {
                Map<String, Object> result = new HashMap<>();
                result.put("code", 400);
                result.put("message", "该手机号已被绑定");
                return ResponseEntity.badRequest().body(result);
            }

            if (!smsCodeService.canSend(newPhone)) {
                long remaining = smsCodeService.getRemainingSeconds(newPhone);
                Map<String, Object> result = new HashMap<>();
                result.put("code", 400);
                result.put("message", "发送过于频繁，请" + remaining + "秒后再试");
                return ResponseEntity.badRequest().body(result);
            }

            String code = smsService.generateCode();
            boolean success = smsService.sendSmsCode(newPhone, code, 5, SmsService.SmsScene.BIND_NEW_PHONE);
            if (!success) {
                Map<String, Object> result = new HashMap<>();
                result.put("code", 400);
                result.put("message", "短信发送失败，请稍后重试");
                return ResponseEntity.badRequest().body(result);
            }

            smsCodeService.saveCode(newPhone, code);

            Map<String, Object> result = new HashMap<>();
            result.put("code", 200);
            result.put("message", "短信验证码已发送");
            return ResponseEntity.ok(result);

        } catch (Exception e) {
            Map<String, Object> result = new HashMap<>();
            result.put("code", 400);
            result.put("message", e.getMessage());
            return ResponseEntity.badRequest().body(result);
        }
    }

    /**
     * 修改/绑定手机号（流程A：旧号验证码 + 新号验证码）
     */
    @PostMapping("/phone/change")
    public ResponseEntity<Map<String, Object>> changePhone(
            @RequestBody ChangePhoneRequest request,
            @RequestHeader("Admin-Id") Long adminId) {
        try {
            adminService.changePhone(adminId, request);

            operationLogService.log(
                    adminId,
                    "修改手机号",
                    "管理员修改手机号"
            );

            Map<String, Object> result = new HashMap<>();
            result.put("code", 200);
            result.put("message", "手机号修改成功");
            return ResponseEntity.ok(result);

        } catch (Exception e) {
            Map<String, Object> result = new HashMap<>();
            result.put("code", 400);
            result.put("message", e.getMessage());
            return ResponseEntity.badRequest().body(result);
        }
    }

    /**
     * 修改密码
     */
    @PostMapping("/change-password")
    public ResponseEntity<Map<String, Object>> changePassword(
            @RequestBody ChangePasswordRequest request,
            @RequestHeader("Admin-Id") Long adminId) {
        try {
            String verifyType = request.getVerifyType() != null ? request.getVerifyType() : "password";
            
            // 如果是短信验证，需要先验证图形验证码（如果未绑定手机号）
            if ("sms".equals(verifyType)) {
                com.iews.backend.entity.Admin admin = adminService.getAdminEntityById(adminId);
                if (admin != null && (admin.getPhone() == null || admin.getPhone().trim().isEmpty())) {
                    // 未绑定手机号，使用图形验证码
                    if (!captchaService.verifyCaptcha(request.getCaptchaKey(), request.getCaptcha())) {
                        Map<String, Object> result = new HashMap<>();
                        result.put("code", 400);
                        result.put("message", "图形验证码错误或已过期");
                        return ResponseEntity.badRequest().body(result);
                    }
                }
            } else {
                // 密码验证时，也需要验证图形验证码（如果未绑定手机号）
                com.iews.backend.entity.Admin admin = adminService.getAdminEntityById(adminId);
                if (admin != null && (admin.getPhone() == null || admin.getPhone().trim().isEmpty())) {
                    if (!captchaService.verifyCaptcha(request.getCaptchaKey(), request.getCaptcha())) {
                        Map<String, Object> result = new HashMap<>();
                        result.put("code", 400);
                        result.put("message", "图形验证码错误或已过期");
                        return ResponseEntity.badRequest().body(result);
                    }
                }
            }
            
            adminService.changePassword(adminId, request);
            
            // 记录操作日志
            operationLogService.log(
                adminId,
                "修改密码",
                "管理员修改密码"
            );
            
            Map<String, Object> result = new HashMap<>();
            result.put("code", 200);
            result.put("message", "密码修改成功");
            return ResponseEntity.ok(result);
            
        } catch (Exception e) {
            Map<String, Object> result = new HashMap<>();
            result.put("code", 400);
            result.put("message", e.getMessage());
            return ResponseEntity.badRequest().body(result);
        }
    }
    
    /**
     * 切换管理员状态
     */
    @PutMapping("/{id}/toggle-status")
    public ResponseEntity<Map<String, Object>> toggleStatus(
            @PathVariable Long id,
            @RequestHeader("Admin-Id") Long adminId) {
        try {
            adminService.toggleAdminStatus(id);
            
            // 记录操作日志
            operationLogService.log(
                adminId,
                "切换状态",
                "切换管理员状态: " + id,
                "admins",
                id
            );
            
            Map<String, Object> result = new HashMap<>();
            result.put("code", 200);
            result.put("message", "状态切换成功");
            return ResponseEntity.ok(result);
            
        } catch (Exception e) {
            Map<String, Object> result = new HashMap<>();
            result.put("code", 400);
            result.put("message", e.getMessage());
            return ResponseEntity.badRequest().body(result);
        }
    }

    /**
     * 获取客户端真实IP（兼容反向代理）
     */
    private String getClientIp(HttpServletRequest request) {
        String[] headerNames = {
                "X-Forwarded-For",
                "Proxy-Client-IP",
                "WL-Proxy-Client-IP",
                "HTTP_CLIENT_IP",
                "HTTP_X_FORWARDED_FOR",
                "X-Real-IP"
        };

        for (String header : headerNames) {
            String ip = request.getHeader(header);
            if (ip != null && !ip.trim().isEmpty() && !"unknown".equalsIgnoreCase(ip)) {
                if (ip.contains(",")) {
                    ip = ip.split(",")[0].trim();
                }
                return normalizeIp(ip);
            }
        }

        return normalizeIp(request.getRemoteAddr());
    }

    /**
     * 统一IP展示格式
     */
    private String normalizeIp(String ip) {
        if (ip == null || ip.trim().isEmpty()) {
            return ip;
        }
        if ("0:0:0:0:0:0:0:1".equals(ip)) {
            return "127.0.0.1";
        }
        return ip;
    }
}
