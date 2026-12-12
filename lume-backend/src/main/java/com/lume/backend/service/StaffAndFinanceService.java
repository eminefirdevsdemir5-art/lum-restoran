package com.lume.backend.service;

import com.lume.backend.entity.*;
import com.lume.backend.exception.LumeBusinessException;
import com.lume.backend.repository.*;
import com.lume.common.dto.ManagementDtos.*;
import com.lume.common.enums.OrderStatus;
import com.lume.common.enums.RoleName;
import com.lume.common.utility.TurkishFormatters;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

@Service
public class StaffAndFinanceService {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final EmployeeRepository employeeRepository;
    private final ShiftRepository shiftRepository;
    private final CustomerRepository customerRepository;
    private final LoyaltyAccountRepository loyaltyAccountRepository;
    private final OrderRepository orderRepository;
    private final PaymentRepository paymentRepository;
    private final StaffReviewRepository staffReviewRepository;
    private final ExpenseRepository expenseRepository;
    private final OtherIncomeRepository otherIncomeRepository;
    private final SupplierRepository supplierRepository;
    private final RestaurantSettingRepository settingRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuditAndNotificationService auditService;

    public StaffAndFinanceService(
            UserRepository userRepository,
            RoleRepository roleRepository,
            EmployeeRepository employeeRepository,
            ShiftRepository shiftRepository,
            CustomerRepository customerRepository,
            LoyaltyAccountRepository loyaltyAccountRepository,
            OrderRepository orderRepository,
            PaymentRepository paymentRepository,
            StaffReviewRepository staffReviewRepository,
            ExpenseRepository expenseRepository,
            OtherIncomeRepository otherIncomeRepository,
            SupplierRepository supplierRepository,
            RestaurantSettingRepository settingRepository,
            PasswordEncoder passwordEncoder,
            AuditAndNotificationService auditService
    ) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.employeeRepository = employeeRepository;
        this.shiftRepository = shiftRepository;
        this.customerRepository = customerRepository;
        this.loyaltyAccountRepository = loyaltyAccountRepository;
        this.orderRepository = orderRepository;
        this.paymentRepository = paymentRepository;
        this.staffReviewRepository = staffReviewRepository;
        this.expenseRepository = expenseRepository;
        this.otherIncomeRepository = otherIncomeRepository;
        this.supplierRepository = supplierRepository;
        this.settingRepository = settingRepository;
        this.passwordEncoder = passwordEncoder;
        this.auditService = auditService;
    }

    // --- PERSONEL (Maaş bilgisi sadece ADMIN'e açık) ---
    public List<EmployeeDto> listEmployees(boolean includeSalary) {
        return employeeRepository.findAll().stream().map(e -> toEmployeeDto(e, includeSalary)).toList();
    }

    @Transactional
    public EmployeeDto createEmployee(EmployeeCreateRequest req) {
        if (req.role() == RoleName.CUSTOMER) {
            throw new LumeBusinessException("Personel rolü ADMIN, WAITER veya KITCHEN olmalıdır.");
        }
        if (userRepository.existsByUsernameIgnoreCase(req.username().trim())) {
            throw new LumeBusinessException("Bu kullanıcı adı zaten mevcut.");
        }
        if (userRepository.existsByEmailIgnoreCase(req.email().trim())) {
            throw new LumeBusinessException("Bu e-posta zaten kullanılıyor.");
        }
        Role role = roleRepository.findByName(req.role())
                .orElseThrow(() -> new LumeBusinessException("Rol bulunamadı."));
        User user = new User();
        user.setUsername(req.username().trim());
        user.setEmail(req.email().trim().toLowerCase());
        user.setPasswordHash(passwordEncoder.encode(req.password()));
        user.setFirstName(req.firstName().trim());
        user.setLastName(req.lastName().trim());
        user.setPhone(req.phone());
        user.setRoles(Set.of(role));
        user = userRepository.save(user);

        Employee emp = new Employee();
        emp.setUser(user);
        emp.setEmployeeCode(req.employeeCode() != null && !req.employeeCode().isBlank()
                ? req.employeeCode().trim().toUpperCase()
                : "EMP-" + String.format("%04d", user.getId()));
        emp.setJobTitle(req.jobTitle());
        emp.setDepartment(req.department());
        emp.setMonthlySalary(req.monthlySalary() != null ? req.monthlySalary() : BigDecimal.ZERO);
        emp.setHireDate(req.hireDate() != null ? req.hireDate() : LocalDate.now());
        emp.setAssignedSectionName(req.assignedSectionName());
        emp = employeeRepository.save(emp);

        auditService.audit("EMPLOYEE_CREATED", "EMPLOYEE", String.valueOf(emp.getId()),
                "Yeni personel: " + user.getUsername() + " (" + req.role() + ")");
        return toEmployeeDto(emp, true);
    }

    @Transactional
    public EmployeeDto updateEmployee(Long employeeId, EmployeeDto dto) {
        Employee emp = employeeRepository.findById(employeeId)
                .orElseThrow(() -> new LumeBusinessException("Personel bulunamadı."));
        emp.setJobTitle(dto.jobTitle());
        emp.setDepartment(dto.department());
        if (dto.monthlySalary() != null) emp.setMonthlySalary(dto.monthlySalary());
        emp.setActive(dto.active());
        emp.setAssignedSectionName(dto.assignedSectionName());
        emp.getUser().setActive(dto.active());
        if (dto.phone() != null) emp.getUser().setPhone(dto.phone());
        userRepository.save(emp.getUser());
        return toEmployeeDto(employeeRepository.save(emp), true);
    }

    // --- VARDİYA ---
    public List<ShiftDto> listShifts(LocalDate from, LocalDate to) {
        LocalDate s = from != null ? from : LocalDate.now().minusDays(7);
        LocalDate e = to != null ? to : LocalDate.now().plusDays(14);
        return shiftRepository.findByShiftDateBetweenOrderByShiftDateAscStartTimeAsc(s, e).stream()
                .map(sh -> new ShiftDto(sh.getId(), sh.getEmployee().getId(),
                        sh.getEmployee().getUser().getFullName(), sh.getEmployee().getDepartment(),
                        sh.getShiftDate(), sh.getStartTime(), sh.getEndTime(), sh.getSectionName(),
                        sh.getStatus(), sh.getNotes()))
                .toList();
    }

    @Transactional
    public ShiftDto saveShift(Long id, ShiftSaveRequest req) {
        Employee emp = employeeRepository.findById(req.employeeId())
                .orElseThrow(() -> new LumeBusinessException("Personel bulunamadı."));
        Shift sh = id != null ? shiftRepository.findById(id).orElse(new Shift()) : new Shift();
        sh.setEmployee(emp);
        sh.setShiftDate(req.shiftDate());
        sh.setStartTime(req.startTime());
        sh.setEndTime(req.endTime());
        sh.setSectionName(req.sectionName());
        sh.setStatus(req.status() != null ? req.status() : "PLANLANDI");
        sh.setNotes(req.notes());
        sh = shiftRepository.save(sh);
        return new ShiftDto(sh.getId(), emp.getId(), emp.getUser().getFullName(), emp.getDepartment(),
                sh.getShiftDate(), sh.getStartTime(), sh.getEndTime(), sh.getSectionName(), sh.getStatus(), sh.getNotes());
    }

    // --- MÜŞTERİ LİSTESİ (ADMIN) ---
    public List<CustomerSummaryDto> listCustomers() {
        return customerRepository.findAll().stream().map(c -> {
            LoyaltyAccount acc = loyaltyAccountRepository.findByCustomerId(c.getId()).orElse(null);
            List<Order> orders = orderRepository.findByCustomerIdOrderByOrderedAtDesc(c.getId()).stream()
                    .filter(o -> o.getStatus() != OrderStatus.CANCELLED).toList();
            BigDecimal spent = orders.stream().map(Order::getPaidAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
            return new CustomerSummaryDto(
                    c.getId(), c.getUser().getId(), c.getUser().getFullName(), c.getUser().getUsername(),
                    c.getUser().getEmail(), c.getUser().getPhone(),
                    acc != null ? acc.getMembershipLevel().getName() : "Bronze",
                    acc != null ? acc.getAvailablePoints() : 0,
                    acc != null ? acc.getLifetimePoints() : 0,
                    orders.size(), spent, c.isDemo()
            );
        }).toList();
    }

    // --- GELİR & GİDER ---
    public List<ExpenseDto> listExpenses(LocalDate from, LocalDate to) {
        List<Expense> list = (from != null && to != null)
                ? expenseRepository.findByExpenseDateBetweenOrderByExpenseDateDesc(from, to)
                : expenseRepository.findAllByOrderByExpenseDateDesc();
        return list.stream().map(this::toExpenseDto).toList();
    }

    @Transactional
    public ExpenseDto saveExpense(Long id, ExpenseSaveRequest req, String actor) {
        if (id == null && req.dedupKey() != null && !req.dedupKey().isBlank()
                && expenseRepository.findByDedupKey(req.dedupKey().trim()).isPresent()) {
            throw new LumeBusinessException("Bu gider kaydı daha önce eklenmiş (çift gider kaydı engellendi).", HttpStatus.CONFLICT);
        }
        Expense e = id != null ? expenseRepository.findById(id).orElse(new Expense()) : new Expense();
        e.setDedupKey(req.dedupKey() != null && !req.dedupKey().isBlank() ? req.dedupKey().trim()
                : (e.getDedupKey() != null ? e.getDedupKey() : "EXP-" + UUID.randomUUID().toString().substring(0, 12)));
        e.setCategory(req.category());
        e.setTitle(req.title().trim());
        e.setAmount(TurkishFormatters.scale(req.amount()));
        e.setExpenseDate(req.expenseDate() != null ? req.expenseDate() : LocalDate.now());
        e.setSupplier(req.supplierId() != null ? supplierRepository.findById(req.supplierId()).orElse(null) : null);
        e.setEmployee(req.employeeId() != null ? employeeRepository.findById(req.employeeId()).orElse(null) : null);
        e.setNotes(req.notes());
        e.setRecordedBy(actor);
        return toExpenseDto(expenseRepository.save(e));
    }

    public List<OtherIncomeDto> listOtherIncome(LocalDate from, LocalDate to) {
        List<OtherIncome> list = (from != null && to != null)
                ? otherIncomeRepository.findByIncomeDateBetweenOrderByIncomeDateDesc(from, to)
                : otherIncomeRepository.findAllByOrderByIncomeDateDesc();
        return list.stream().map(o -> new OtherIncomeDto(o.getId(), o.getDedupKey(), o.getCategory(),
                o.getTitle(), o.getAmount(), o.getIncomeDate(), o.getNotes(), o.getRecordedBy())).toList();
    }

    @Transactional
    public OtherIncomeDto saveOtherIncome(Long id, OtherIncomeSaveRequest req, String actor) {
        if (id == null && req.dedupKey() != null && !req.dedupKey().isBlank()
                && otherIncomeRepository.findByDedupKey(req.dedupKey().trim()).isPresent()) {
            throw new LumeBusinessException("Bu gelir kaydı zaten mevcut.", HttpStatus.CONFLICT);
        }
        OtherIncome oi = id != null ? otherIncomeRepository.findById(id).orElse(new OtherIncome()) : new OtherIncome();
        oi.setDedupKey(req.dedupKey() != null && !req.dedupKey().isBlank() ? req.dedupKey().trim()
                : "INC-" + UUID.randomUUID().toString().substring(0, 12));
        oi.setCategory(req.category() != null ? req.category() : "Diğer Gelir");
        oi.setTitle(req.title().trim());
        oi.setAmount(TurkishFormatters.scale(req.amount()));
        oi.setIncomeDate(req.incomeDate() != null ? req.incomeDate() : LocalDate.now());
        oi.setNotes(req.notes());
        oi.setRecordedBy(actor);
        oi = otherIncomeRepository.save(oi);
        return new OtherIncomeDto(oi.getId(), oi.getDedupKey(), oi.getCategory(), oi.getTitle(),
                oi.getAmount(), oi.getIncomeDate(), oi.getNotes(), oi.getRecordedBy());
    }

    public FinanceSummaryDto getFinanceSummary(LocalDate from, LocalDate to) {
        LocalDate start = from != null ? from : LocalDate.now().withDayOfMonth(1);
        LocalDate end = to != null ? to : LocalDate.now();
        LocalDateTime startDt = start.atStartOfDay();
        LocalDateTime endDt = end.atTime(23, 59, 59);

        BigDecimal sales = paymentRepository.findByStatusAndPaidAtBetweenOrderByPaidAtDesc("COMPLETED", startDt, endDt)
                .stream().map(Payment::getAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal other = otherIncomeRepository.findByIncomeDateBetweenOrderByIncomeDateDesc(start, end)
                .stream().map(OtherIncome::getAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
        List<Expense> expenses = expenseRepository.findByExpenseDateBetweenOrderByExpenseDateDesc(start, end);
        BigDecimal expTotal = expenses.stream().map(Expense::getAmount).reduce(BigDecimal.ZERO, BigDecimal::add);

        Map<String, BigDecimal> byCat = new LinkedHashMap<>();
        for (Expense e : expenses) {
            byCat.merge(e.getCategory().getLabel(), e.getAmount(), BigDecimal::add);
        }

        BigDecimal totalRev = TurkishFormatters.scale(sales.add(other));
        BigDecimal net = TurkishFormatters.scale(totalRev.subtract(expTotal));
        return new FinanceSummaryDto(
                TurkishFormatters.scale(sales), TurkishFormatters.scale(other), totalRev,
                TurkishFormatters.scale(expTotal), net,
                "Net kâr, sistemde kayıtlı tamamlanmış satışlar, diğer gelirler ve giderlerden hesaplanan işletme göstergesidir.",
                byCat
        );
    }

    // --- RESTORAN AYARLARI ---
    public Map<String, String> getAllSettings() {
        Map<String, String> map = new LinkedHashMap<>();
        for (RestaurantSetting s : settingRepository.findAll()) {
            map.put(s.getSettingKey(), s.getSettingValue());
        }
        return map;
    }

    @Transactional
    public Map<String, String> updateSettings(Map<String, String> updates) {
        for (var entry : updates.entrySet()) {
            RestaurantSetting s = settingRepository.findBySettingKey(entry.getKey()).orElseGet(() -> {
                RestaurantSetting n = new RestaurantSetting();
                n.setSettingKey(entry.getKey());
                return n;
            });
            s.setSettingValue(entry.getValue());
            settingRepository.save(s);
        }
        return getAllSettings();
    }

    private EmployeeDto toEmployeeDto(Employee e, boolean includeSalary) {
        RoleName role = e.getUser().getRoles().stream().map(Role::getName).findFirst().orElse(RoleName.WAITER);
        List<Order> orders = orderRepository.findByWaiterIdOrderByOrderedAtDesc(e.getId());
        long delivered = orders.stream().filter(o -> o.getStatus() == OrderStatus.DELIVERED).count();
        double avgSvc = orders.stream()
                .filter(o -> o.getReadyAt() != null && o.getDeliveredAt() != null)
                .mapToLong(o -> Math.max(1, Duration.between(o.getReadyAt(), o.getDeliveredAt()).toMinutes()))
                .average().orElse(0.0);
        List<StaffReview> reviews = staffReviewRepository.findByEmployeeIdOrderByCreatedAtDesc(e.getId());
        double avgRating = reviews.stream().mapToInt(StaffReview::getRating).average().orElse(0.0);

        return new EmployeeDto(
                e.getId(), e.getUser().getId(), e.getUser().getUsername(),
                e.getUser().getFirstName(), e.getUser().getLastName(),
                e.getUser().getEmail(), e.getUser().getPhone(), role,
                e.getEmployeeCode(), e.getJobTitle(), e.getDepartment(),
                includeSalary ? e.getMonthlySalary() : null,
                e.getHireDate(), e.isActive(), e.getAssignedSectionName(),
                delivered, Math.round(avgSvc * 10.0) / 10.0, Math.round(avgRating * 100.0) / 100.0
        );
    }

    private ExpenseDto toExpenseDto(Expense e) {
        return new ExpenseDto(
                e.getId(), e.getDedupKey(), e.getCategory(), e.getCategory().getLabel(),
                e.getTitle(), e.getAmount(), e.getExpenseDate(),
                e.getSupplier() != null ? e.getSupplier().getId() : null,
                e.getSupplier() != null ? e.getSupplier().getName() : null,
                e.getEmployee() != null ? e.getEmployee().getId() : null,
                e.getEmployee() != null ? e.getEmployee().getUser().getFullName() : null,
                e.getNotes(), e.getRecordedBy()
        );
    }
}
