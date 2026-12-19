package com.iews.backend.service;

import com.iews.backend.dto.*;
import com.iews.backend.entity.Admin;
import com.iews.backend.repository.AdminRepository;
import com.iews.backend.util.JwtUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * 管理员服务类
 */
@Service
public class AdminService {
    
    @Autowired
    private AdminRepository adminRepository;
    
    @Autowired
    private JwtUtil jwtUtil;
    
    @Autowired
    private SmsCodeService smsCodeService;
    
    @Autowired
    private CaptchaService captchaService;
    
    private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();
    
    // 角色常量
    public static final String ROLE_NORMAL = "normal_admin";
    public static final String ROLE_ADVANCED = "advanced_admin";
    public static final String ROLE_ROOT = "root_admin";
    
    // 手机号正则表达式
    private static final Pattern PHONE_PATTERN = Pattern.compile("^1[3-9]\\d{9}$");
    
    /**
     * 管理员登录
     */
    public AdminLoginResponse login(AdminLoginRequest request) {
        String loginType = request.getLoginType() != null ? request.getLoginType() : "password";
        String usernameOrPhone = request.getUsername();
        
        // 密码登录需要验证图形验证码，短信验证码登录不需要（发送短信时已验证）
        if (!"sms".equals(loginType)) {
            if (!captchaService.verifyCaptcha(request.getCaptchaKey(), request.getCaptcha())) {
                throw new RuntimeException("图形验证码错误或已过期");
            }
        }
        
        Admin admin = null;
        
        // 判断是用户名还是手机号
        if (isPhoneNumber(usernameOrPhone)) {
            // 手机号登录
            Optional<Admin> adminOpt = adminRepository.findByPhone(usernameOrPhone);
            if (adminOpt.isEmpty()) {
                throw new RuntimeException("手机号不存在");
            }
            admin = adminOpt.get();
        } else {
            // 用户名登录
            Optional<Admin> adminOpt = adminRepository.findByUsername(usernameOrPhone);
            if (adminOpt.isEmpty()) {
                throw new RuntimeException("用户名或密码错误");
            }
            admin = adminOpt.get();
        }
        
        // 检查账号状态
        if (admin.getStatus() != 1) {
            throw new RuntimeException("账号已被禁用");
        }
        
        // 根据登录类型进行验证
        if ("sms".equals(loginType)) {
            // 短信验证码登录
            if (request.getSmsCode() == null || request.getSmsCode().trim().isEmpty()) {
                throw new RuntimeException("请输入短信验证码");
            }
            
            // 获取手机号（如果是用户名登录，使用管理员绑定的手机号）
            String phone = isPhoneNumber(usernameOrPhone) ? usernameOrPhone : admin.getPhone();
            if (phone == null || phone.trim().isEmpty()) {
                throw new RuntimeException("该账号未绑定手机号，无法使用短信验证码登录");
            }
            
            // 验证短信验证码
            if (!smsCodeService.verifyCode(phone, request.getSmsCode())) {
                throw new RuntimeException("短信验证码错误或已过期");
            }
        } else {
            // 密码登录
            if (request.getPassword() == null || request.getPassword().trim().isEmpty()) {
                throw new RuntimeException("请输入密码");
            }
            
            // 验证密码（不记录验证结果到日志）
            boolean passwordMatch = passwordEncoder.matches(request.getPassword(), admin.getPassword());
            
            if (!passwordMatch) {
                throw new RuntimeException("用户名或密码错误");
            }
        }
        
        // 更新最后登录时间
        admin.setLastLoginTime(LocalDateTime.now());
        adminRepository.save(admin);
        
        // 生成JWT Token (使用管理员专用方法)
        String token = jwtUtil.generateAdminToken(admin.getId());
        
        return new AdminLoginResponse(token, admin.getId(), admin.getUsername(), admin.getRole());
    }
    
    /**
     * 判断字符串是否为手机号
     */
    private boolean isPhoneNumber(String str) {
        if (str == null || str.trim().isEmpty()) {
            return false;
        }
        return PHONE_PATTERN.matcher(str.trim()).matches();
    }
    
    /**
     * 获取所有管理员
     */
    public List<AdminResponse> getAllAdmins() {
        return adminRepository.findAll().stream()
                .map(AdminResponse::new)
                .collect(Collectors.toList());
    }
    
    /**
     * 根据ID获取管理员
     */
    public AdminResponse getAdminById(Long id) {
        Admin admin = adminRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("管理员不存在"));
        return new AdminResponse(admin);
    }
    
    /**
     * 根据ID获取管理员实体（内部使用）
     */
    public Admin getAdminEntityById(Long id) {
        return adminRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("管理员不存在"));
    }
    
    /**
     * 根据用户名查找管理员实体（内部使用）
     */
    public Admin findByUsername(String username) {
        return adminRepository.findByUsername(username).orElse(null);
    }

    /**
     * 判断手机号是否被其他管理员占用
     */
    public boolean isPhoneUsedByOtherAdmin(Long adminId, String phone) {
        Optional<Admin> adminOpt = adminRepository.findByPhone(phone);
        return adminOpt.isPresent() && !adminOpt.get().getId().equals(adminId);
    }

    /**
     * 修改/绑定手机号
     * - 已绑定手机号：走改绑流程（流程A：旧号验证码 + 新号验证码）
     * - 未绑定手机号：走绑定流程（流程B：仅新号验证码）
     */
    public void changePhone(Long adminId, ChangePhoneRequest request) {
        Admin admin = getAdminEntityById(adminId);

        String oldPhone = admin.getPhone();

        // 统一校验新手机号
        if (request.getNewPhone() == null || request.getNewPhone().trim().isEmpty()) {
            throw new RuntimeException("请输入新手机号");
        }

        String newPhone = request.getNewPhone().trim();
        if (!isPhoneNumber(newPhone)) {
            throw new RuntimeException("新手机号格式不正确");
        }

        if (isPhoneUsedByOtherAdmin(adminId, newPhone)) {
            throw new RuntimeException("该手机号已被绑定");
        }

        if (request.getNewPhoneCode() == null || request.getNewPhoneCode().trim().isEmpty()) {
            throw new RuntimeException("请输入新手机号验证码");
        }

        // 未绑定手机号：绑定流程（流程B）
        if (oldPhone == null || oldPhone.trim().isEmpty()) {
            if (!smsCodeService.verifyCode(newPhone, request.getNewPhoneCode().trim())) {
                throw new RuntimeException("新手机号验证码错误或已过期");
            }

            admin.setPhone(newPhone);
            adminRepository.save(admin);
            return;
        }

        // 已绑定手机号：改绑流程（流程A）
        if (request.getOldPhoneCode() == null || request.getOldPhoneCode().trim().isEmpty()) {
            throw new RuntimeException("请输入旧手机号验证码");
        }

        if (!smsCodeService.verifyCode(oldPhone.trim(), request.getOldPhoneCode().trim())) {
            throw new RuntimeException("旧手机号验证码错误或已过期");
        }

        if (!smsCodeService.verifyCode(newPhone, request.getNewPhoneCode().trim())) {
            throw new RuntimeException("新手机号验证码错误或已过期");
        }

        admin.setPhone(newPhone);
        adminRepository.save(admin);
    }
    
    /**
     * 创建管理员
     */
    public AdminResponse createAdmin(CreateAdminRequest request) {
        // 检查用户名是否已存在
        if (adminRepository.existsByUsername(request.getUsername())) {
            throw new RuntimeException("用户名已存在");
        }
        
        // root_admin 唯一性校验
        if (ROLE_ROOT.equals(request.getRole()) && adminRepository.existsByRole(ROLE_ROOT)) {
            throw new RuntimeException("root管理员已存在，不能创建多个root管理员");
        }
        
        // 角色合法性校验
        validateRole(request.getRole());
        
        Admin admin = new Admin();
        admin.setUsername(request.getUsername());
        admin.setPassword(passwordEncoder.encode(request.getPassword()));
        admin.setRole(request.getRole());
        admin.setStatus(1);
        
        Admin saved = adminRepository.save(admin);
        return new AdminResponse(saved);
    }
    
    /**
     * 更新管理员
     */
    public AdminResponse updateAdmin(Long id, CreateAdminRequest request) {
        Admin admin = adminRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("管理员不存在"));
        
        // 如果用户名变化，检查新用户名是否已存在
        if (!admin.getUsername().equals(request.getUsername()) && 
            adminRepository.existsByUsername(request.getUsername())) {
            throw new RuntimeException("用户名已存在");
        }
        
        // 角色合法性校验
        validateRole(request.getRole());
        
        // root_admin 唯一性校验：如果要把当前管理员升级为root_admin，且当前不是root，则必须确保不存在其他root
        if (ROLE_ROOT.equals(request.getRole()) && !ROLE_ROOT.equals(admin.getRole()) && adminRepository.existsByRole(ROLE_ROOT)) {
            throw new RuntimeException("root管理员已存在，不能设置多个root管理员");
        }
        
        admin.setUsername(request.getUsername());
        if (request.getPassword() != null && !request.getPassword().isEmpty()) {
            admin.setPassword(passwordEncoder.encode(request.getPassword()));
        }
        admin.setRole(request.getRole());
        
        Admin updated = adminRepository.save(admin);
        return new AdminResponse(updated);
    }
    
    /**
     * 校验角色是否合法
     */
    private void validateRole(String role) {
        if (role == null) {
            throw new RuntimeException("角色不能为空");
        }
        if (!ROLE_NORMAL.equals(role) && !ROLE_ADVANCED.equals(role) && !ROLE_ROOT.equals(role)) {
            throw new RuntimeException("角色不合法");
        }
    }

    /**
     * 删除管理员
     */
    public void deleteAdmin(Long id) {
        if (!adminRepository.existsById(id)) {
            throw new RuntimeException("管理员不存在");
        }
        adminRepository.deleteById(id);
    }
    
    /**
     * 修改密码
     */
    public void changePassword(Long adminId, ChangePasswordRequest request) {
        Admin admin = adminRepository.findById(adminId)
                .orElseThrow(() -> new RuntimeException("管理员不存在"));
        
        String verifyType = request.getVerifyType() != null ? request.getVerifyType() : "password";
        
        // 根据验证类型进行验证
        if ("sms".equals(verifyType)) {
            // 短信验证码验证
            if (admin.getPhone() == null || admin.getPhone().trim().isEmpty()) {
                throw new RuntimeException("该账号未绑定手机号，无法使用短信验证码验证");
            }
            
            if (request.getSmsCode() == null || request.getSmsCode().trim().isEmpty()) {
                throw new RuntimeException("请输入短信验证码");
            }
            
            // 验证短信验证码
            if (!smsCodeService.verifyCode(admin.getPhone(), request.getSmsCode())) {
                throw new RuntimeException("短信验证码错误或已过期");
            }
        } else {
            // 密码验证
            if (request.getOldPassword() == null || request.getOldPassword().trim().isEmpty()) {
                throw new RuntimeException("请输入原密码");
            }
            
            // 验证旧密码
            if (!passwordEncoder.matches(request.getOldPassword(), admin.getPassword())) {
                throw new RuntimeException("原密码错误");
            }
        }
        
        // 设置新密码
        admin.setPassword(passwordEncoder.encode(request.getNewPassword()));
        adminRepository.save(admin);
    }
    
    /**
     * 管理员注册（默认注册为1级普通管理员）
     */
    public AdminResponse register(AdminRegisterRequest request) {
        if (request.getUsername() == null || request.getUsername().trim().isEmpty()) {
            throw new RuntimeException("用户名不能为空");
        }
        if (request.getPassword() == null || request.getPassword().trim().isEmpty()) {
            throw new RuntimeException("密码不能为空");
        }
        if (request.getPassword().length() < 6) {
            throw new RuntimeException("密码长度至少6位");
        }

        // 图形验证码校验（注册改为：用户名+密码+图形验证码）
        if (!captchaService.verifyCaptcha(request.getCaptchaKey(), request.getCaptcha())) {
            throw new RuntimeException("图形验证码错误或已过期");
        }

        // 检查用户名唯一
        if (adminRepository.existsByUsername(request.getUsername().trim())) {
            throw new RuntimeException("用户名已存在");
        }

        Admin admin = new Admin();
        admin.setUsername(request.getUsername().trim());
        // 注册阶段不再要求手机号
        admin.setPhone(null);
        admin.setPassword(passwordEncoder.encode(request.getPassword()));
        admin.setRole(ROLE_NORMAL);
        admin.setStatus(1);

        Admin saved = adminRepository.save(admin);
        return new AdminResponse(saved);
    }

    /**
     * 切换管理员状态
     */
    public void toggleAdminStatus(Long id) {
        Admin admin = adminRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("管理员不存在"));
        
        admin.setStatus(admin.getStatus() == 1 ? 0 : 1);
        adminRepository.save(admin);
    }

    /**
     * root 专用：将 1级普通管理员提升为 2级高级管理员
     */
    public void promoteToAdvanced(Long operatorAdminId, Long targetAdminId) {
        Admin operator = getAdminEntityById(operatorAdminId);
        if (!ROLE_ROOT.equals(operator.getRole())) {
            throw new RuntimeException("无权限：仅root管理员可执行此操作");
        }

        Admin target = getAdminEntityById(targetAdminId);
        if (!ROLE_NORMAL.equals(target.getRole())) {
            throw new RuntimeException("仅可将1级普通管理员提升为2级高级管理员");
        }

        target.setRole(ROLE_ADVANCED);
        adminRepository.save(target);
    }
}
