package com.lume.backend.service;

import com.lume.backend.entity.*;
import com.lume.backend.exception.LumeBusinessException;
import com.lume.backend.repository.*;
import com.lume.backend.security.JwtTokenProvider;
import com.lume.common.dto.AuthDtos.*;
import com.lume.common.enums.RoleName;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Set;
import java.util.UUID;

@Service
public class AuthService {

    private static final int MAX_FAILED_ATTEMPTS = 5;
    private static final int LOCK_MINUTES = 10;

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final CustomerRepository customerRepository;
    private final EmployeeRepository employeeRepository;
    private final MembershipLevelRepository membershipLevelRepository;
    private final LoyaltyAccountRepository loyaltyAccountRepository;
    private final PasswordResetTokenRepository passwordResetTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenProvider jwtTokenProvider;
    private final AuditAndNotificationService auditService;
    private final boolean demoMode;

    public AuthService(
            UserRepository userRepository,
            RoleRepository roleRepository,
            CustomerRepository customerRepository,
            EmployeeRepository employeeRepository,
            MembershipLevelRepository membershipLevelRepository,
            LoyaltyAccountRepository loyaltyAccountRepository,
            PasswordResetTokenRepository passwordResetTokenRepository,
            PasswordEncoder passwordEncoder,
            JwtTokenProvider jwtTokenProvider,
            AuditAndNotificationService auditService,
            @Value("${lume.demo-mode:false}") boolean demoMode
    ) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.customerRepository = customerRepository;
        this.employeeRepository = employeeRepository;
        this.membershipLevelRepository = membershipLevelRepository;
        this.loyaltyAccountRepository = loyaltyAccountRepository;
        this.passwordResetTokenRepository = passwordResetTokenRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtTokenProvider = jwtTokenProvider;
        this.auditService = auditService;
        this.demoMode = demoMode;
    }

    @Transactional
    public AuthResponse login(LoginRequest request) {
        User user = userRepository
                .findByUsernameIgnoreCaseOrEmailIgnoreCase(request.usernameOrEmail().trim(), request.usernameOrEmail().trim())
                .orElseThrow(() -> new LumeBusinessException("Kullanıcı adı/e-posta veya şifre hatalı.", HttpStatus.UNAUTHORIZED));

        if (!user.isActive()) {
            throw new LumeBusinessException("Bu hesap pasif durumdadır. Yönetici ile iletişime geçin.", HttpStatus.FORBIDDEN);
        }

        if (user.isAccountLocked() && user.getLockedUntil() != null) {
            if (user.getLockedUntil().isAfter(LocalDateTime.now())) {
                throw new LumeBusinessException("Çok fazla hatalı giriş denemesi. Hesap geçici olarak kilitlendi ("
                        + LOCK_MINUTES + " dakika).", HttpStatus.TOO_MANY_REQUESTS);
            } else {
                user.setAccountLocked(false);
                user.setFailedLoginAttempts(0);
                user.setLockedUntil(null);
            }
        }

        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            int attempts = user.getFailedLoginAttempts() + 1;
            user.setFailedLoginAttempts(attempts);
            if (attempts >= MAX_FAILED_ATTEMPTS) {
                user.setAccountLocked(true);
                user.setLockedUntil(LocalDateTime.now().plusMinutes(LOCK_MINUTES));
            }
            userRepository.save(user);
            throw new LumeBusinessException("Kullanıcı adı/e-posta veya şifre hatalı. (Kalan deneme: "
                    + Math.max(0, MAX_FAILED_ATTEMPTS - attempts) + ")", HttpStatus.UNAUTHORIZED);
        }

        user.setFailedLoginAttempts(0);
        user.setAccountLocked(false);
        user.setLockedUntil(null);
        user.setLastLoginAt(LocalDateTime.now());
        userRepository.save(user);

        RoleName role = user.getRoles().stream().map(Role::getName).findFirst().orElse(RoleName.CUSTOMER);
        Long customerId = customerRepository.findByUserId(user.getId()).map(Customer::getId).orElse(null);
        Long employeeId = employeeRepository.findByUserId(user.getId()).map(Employee::getId).orElse(null);

        String token = jwtTokenProvider.generateToken(user.getId(), user.getUsername(), role);
        auditService.audit("LOGIN", "USER", String.valueOf(user.getId()), "Başarılı giriş (" + role.name() + ")");

        return new AuthResponse(
                token, user.getId(), customerId, employeeId, user.getUsername(),
                user.getFullName(), user.getEmail(), user.getPhone(), role, demoMode,
                jwtTokenProvider.computeExpiration()
        );
    }

    @Transactional
    public AuthResponse registerCustomer(RegisterRequest request) {
        if (!request.password().equals(request.confirmPassword())) {
            throw new LumeBusinessException("Şifreler eşleşmiyor.");
        }
        String username = request.username().trim();
        String email = request.email().trim().toLowerCase();

        if (userRepository.existsByUsernameIgnoreCase(username)) {
            throw new LumeBusinessException("Bu kullanıcı adı zaten kullanılıyor.");
        }
        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw new LumeBusinessException("Bu e-posta adresi ile zaten kayıtlı bir hesap var.");
        }

        Role customerRole = roleRepository.findByName(RoleName.CUSTOMER)
                .orElseThrow(() -> new LumeBusinessException("Müşteri rolü tanımlı değil.", HttpStatus.INTERNAL_SERVER_ERROR));

        User user = new User();
        user.setUsername(username);
        user.setEmail(email);
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setFirstName(request.firstName().trim());
        user.setLastName(request.lastName().trim());
        user.setPhone(request.phone().trim());
        user.setRoles(Set.of(customerRole));
        user = userRepository.save(user);

        Customer customer = new Customer();
        customer.setUser(user);
        customer.setBirthDate(request.birthDate());
        customer = customerRepository.save(customer);

        MembershipLevel bronze = membershipLevelRepository.findByCode("BRONZE")
                .orElseGet(() -> membershipLevelRepository.findAllByOrderByMinLifetimePointsAsc().get(0));
        LoyaltyAccount loyalty = new LoyaltyAccount();
        loyalty.setCustomer(customer);
        loyalty.setMembershipLevel(bronze);
        loyalty.setCardNumber("LUME-" + String.format("%06d", customer.getId() + 100000));
        loyaltyAccountRepository.save(loyalty);

        auditService.audit("REGISTER_CUSTOMER", "CUSTOMER", String.valueOf(customer.getId()), "Yeni müşteri kaydı: " + username);

        String token = jwtTokenProvider.generateToken(user.getId(), user.getUsername(), RoleName.CUSTOMER);
        return new AuthResponse(
                token, user.getId(), customer.getId(), null, user.getUsername(),
                user.getFullName(), user.getEmail(), user.getPhone(), RoleName.CUSTOMER, demoMode,
                jwtTokenProvider.computeExpiration()
        );
    }

    @Transactional
    public PasswordResetTokenResponse requestPasswordReset(PasswordResetRequestDto dto) {
        User user = userRepository
                .findByUsernameIgnoreCaseOrEmailIgnoreCase(dto.emailOrUsername().trim(), dto.emailOrUsername().trim())
                .orElseThrow(() -> new LumeBusinessException("Bu bilgilere ait kayıtlı bir kullanıcı bulunamadı.", HttpStatus.NOT_FOUND));

        String rawToken = UUID.randomUUID().toString().replace("-", "").substring(0, 12).toUpperCase();
        PasswordResetToken prt = new PasswordResetToken();
        prt.setUser(user);
        prt.setToken(rawToken);
        prt.setExpiresAt(LocalDateTime.now().plusMinutes(15));
        passwordResetTokenRepository.save(prt);

        auditService.audit("PASSWORD_RESET_REQUEST", "USER", String.valueOf(user.getId()), "Süreli şifre sıfırlama tokenı üretildi");

        return new PasswordResetTokenResponse(
                "E-posta servisi yapılandırılmadığı için DEMO modunda 15 dakika geçerli güvenlik kodu üretilmiştir.",
                true,
                demoMode ? rawToken : null,
                prt.getExpiresAt()
        );
    }

    @Transactional
    public void confirmPasswordReset(PasswordResetConfirmDto dto) {
        if (!dto.newPassword().equals(dto.confirmPassword())) {
            throw new LumeBusinessException("Yeni şifreler eşleşmiyor.");
        }
        PasswordResetToken prt = passwordResetTokenRepository.findByToken(dto.token().trim().toUpperCase())
                .orElseThrow(() -> new LumeBusinessException("Geçersiz şifre sıfırlama kodu."));
        if (prt.isUsed() || prt.getExpiresAt().isBefore(LocalDateTime.now())) {
            throw new LumeBusinessException("Şifre sıfırlama kodunun süresi dolmuş veya daha önce kullanılmış.");
        }
        User user = prt.getUser();
        user.setPasswordHash(passwordEncoder.encode(dto.newPassword()));
        user.setAccountLocked(false);
        user.setFailedLoginAttempts(0);
        userRepository.save(user);

        prt.setUsed(true);
        passwordResetTokenRepository.save(prt);
        auditService.audit("PASSWORD_RESET_CONFIRM", "USER", String.valueOf(user.getId()), "Şifre sıfırlandı");
    }

    @Transactional
    public void changePassword(Long userId, ChangePasswordRequest req) {
        if (!req.newPassword().equals(req.confirmPassword())) {
            throw new LumeBusinessException("Yeni şifre ve şifre tekrarı uyuşmuyor.");
        }
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new LumeBusinessException("Kullanıcı bulunamadı.", HttpStatus.NOT_FOUND));
        if (!passwordEncoder.matches(req.currentPassword(), user.getPasswordHash())) {
            throw new LumeBusinessException("Mevcut şifreniz hatalı.");
        }
        user.setPasswordHash(passwordEncoder.encode(req.newPassword()));
        userRepository.save(user);
        auditService.audit("PASSWORD_CHANGE", "USER", String.valueOf(userId), "Kullanıcı şifresini güncelledi");
    }

    public UserProfileDto getProfile(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new LumeBusinessException("Kullanıcı bulunamadı.", HttpStatus.NOT_FOUND));
        RoleName role = user.getRoles().stream().map(Role::getName).findFirst().orElse(RoleName.CUSTOMER);
        Customer customer = customerRepository.findByUserId(userId).orElse(null);
        Employee employee = employeeRepository.findByUserId(userId).orElse(null);
        return new UserProfileDto(
                user.getId(),
                customer != null ? customer.getId() : null,
                employee != null ? employee.getId() : null,
                user.getUsername(), user.getFirstName(), user.getLastName(),
                user.getEmail(), user.getPhone(), role,
                customer != null ? customer.getBirthDate() : null,
                customer != null ? customer.getDietaryPreferences() : null
        );
    }

    @Transactional
    public UserProfileDto updateProfile(Long userId, UpdateProfileRequest req) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new LumeBusinessException("Kullanıcı bulunamadı.", HttpStatus.NOT_FOUND));
        user.setFirstName(req.firstName().trim());
        user.setLastName(req.lastName().trim());
        user.setEmail(req.email().trim().toLowerCase());
        user.setPhone(req.phone());
        userRepository.save(user);

        customerRepository.findByUserId(userId).ifPresent(c -> {
            c.setBirthDate(req.birthDate());
            c.setDietaryPreferences(req.dietaryPreferences());
            customerRepository.save(c);
        });
        return getProfile(userId);
    }

    public boolean isDemoMode() {
        return demoMode;
    }
}
