package com.lume.backend.service;

import com.lume.backend.entity.*;
import com.lume.backend.exception.LumeBusinessException;
import com.lume.backend.repository.*;
import com.lume.common.dto.OperationsDtos.*;
import com.lume.common.enums.DomainEnums.CampaignType;
import com.lume.common.utility.TurkishFormatters;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

/**
 * Lumé Privilege sadakat puanı, üyelik seviyeleri, ödüller ve OOP Polymorphism tabanlı kampanya servisi.
 */
@Service
public class CampaignAndLoyaltyService {

    /**
     * OOP Interface & Polymorphism: Farklı kampanya türlerinin indirim hesaplama stratejisi.
     */
    public interface DiscountStrategy {
        BigDecimal calculate(Campaign campaign, BigDecimal subtotal);
    }

    private final DiscountStrategy percentageStrategy = (c, sub) -> {
        BigDecimal disc = sub.multiply(c.getDiscountValue()).divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
        if (c.getMaxDiscountAmount() != null && disc.compareTo(c.getMaxDiscountAmount()) > 0) {
            return c.getMaxDiscountAmount();
        }
        return disc;
    };

    private final DiscountStrategy fixedStrategy = (c, sub) -> c.getDiscountValue().min(sub);

    private final LoyaltyAccountRepository loyaltyAccountRepository;
    private final MembershipLevelRepository membershipLevelRepository;
    private final PointTransactionRepository pointTransactionRepository;
    private final RewardRepository rewardRepository;
    private final RewardRedemptionRepository rewardRedemptionRepository;
    private final CampaignRepository campaignRepository;
    private final CampaignUsageRepository campaignUsageRepository;
    private final CustomerRepository customerRepository;
    private final RestaurantSettingRepository settingRepository;
    private final AuditAndNotificationService notificationService;

    public CampaignAndLoyaltyService(
            LoyaltyAccountRepository loyaltyAccountRepository,
            MembershipLevelRepository membershipLevelRepository,
            PointTransactionRepository pointTransactionRepository,
            RewardRepository rewardRepository,
            RewardRedemptionRepository rewardRedemptionRepository,
            CampaignRepository campaignRepository,
            CampaignUsageRepository campaignUsageRepository,
            CustomerRepository customerRepository,
            RestaurantSettingRepository settingRepository,
            AuditAndNotificationService notificationService
    ) {
        this.loyaltyAccountRepository = loyaltyAccountRepository;
        this.membershipLevelRepository = membershipLevelRepository;
        this.pointTransactionRepository = pointTransactionRepository;
        this.rewardRepository = rewardRepository;
        this.rewardRedemptionRepository = rewardRedemptionRepository;
        this.campaignRepository = campaignRepository;
        this.campaignUsageRepository = campaignUsageRepository;
        this.customerRepository = customerRepository;
        this.settingRepository = settingRepository;
        this.notificationService = notificationService;
    }

    public LoyaltyAccount getOrCreateAccount(Customer customer) {
        return loyaltyAccountRepository.findByCustomerId(customer.getId()).orElseGet(() -> {
            MembershipLevel bronze = membershipLevelRepository.findByCode("BRONZE")
                    .orElseGet(() -> membershipLevelRepository.findAllByOrderByMinLifetimePointsAsc().get(0));
            LoyaltyAccount acc = new LoyaltyAccount();
            acc.setCustomer(customer);
            acc.setMembershipLevel(bronze);
            acc.setCardNumber("LUME-" + String.format("%06d", customer.getId() + 100000));
            return loyaltyAccountRepository.save(acc);
        });
    }

    public LoyaltyAccountDto getLoyaltySummary(Long customerId) {
        Customer customer = customerRepository.findById(customerId)
                .orElseThrow(() -> new LumeBusinessException("Müşteri bulunamadı."));
        LoyaltyAccount acc = getOrCreateAccount(customer);
        List<MembershipLevel> levels = membershipLevelRepository.findAllByOrderByMinLifetimePointsAsc();
        MembershipLevel current = acc.getMembershipLevel();
        MembershipLevel next = levels.stream()
                .filter(l -> l.getMinLifetimePoints() > current.getMinLifetimePoints())
                .min(Comparator.comparingInt(MembershipLevel::getMinLifetimePoints))
                .orElse(null);

        int toNext = next != null ? Math.max(0, next.getMinLifetimePoints() - acc.getLifetimePoints()) : 0;
        double progress = 1.0;
        if (next != null) {
            int span = Math.max(1, next.getMinLifetimePoints() - current.getMinLifetimePoints());
            progress = Math.min(1.0, Math.max(0.0, (double) (acc.getLifetimePoints() - current.getMinLifetimePoints()) / span));
        }

        List<PointTransactionDto> txs = pointTransactionRepository
                .findTop50ByLoyaltyAccountIdOrderByCreatedAtDesc(acc.getId()).stream()
                .map(t -> new PointTransactionDto(t.getId(), t.getOrder() != null ? t.getOrder().getId() : null,
                        t.getTransactionType(), t.getPointsDelta(), t.getBalanceAfter(), t.getDescription(), t.getCreatedAt()))
                .toList();

        List<RewardDto> rewards = rewardRepository.findByActiveTrueOrderByPointsRequiredAsc().stream()
                .map(r -> new RewardDto(r.getId(), r.getCode(), r.getName(), r.getDescription(),
                        r.getPointsRequired(), r.getRewardType(), r.getRewardValue(), r.isActive()))
                .toList();

        List<RewardRedemptionDto> redemptions = rewardRedemptionRepository
                .findByCustomerIdOrderByRedeemedAtDesc(customerId).stream()
                .map(rd -> new RewardRedemptionDto(rd.getId(), rd.getReward().getId(), rd.getReward().getName(),
                        rd.getPointsSpent(), rd.getVoucherCode(), rd.getStatus(), rd.getRedeemedAt()))
                .toList();

        return new LoyaltyAccountDto(
                acc.getId(), customerId, customer.getUser().getFullName(), acc.getCardNumber(),
                toLevelDto(current), next != null ? next.getName() : "Maksimum Seviye",
                acc.getLifetimePoints(), acc.getAvailablePoints(), toNext, progress,
                txs, rewards, redemptions
        );
    }

    /**
     * Her 10 TL (ayarlanabilir) uygun ödeme için 1 puan kazandırır; aynı siparişten tekrar kazanımı engeller.
     */
    @Transactional
    public int awardPointsForPaidOrder(Order order) {
        if (order.getCustomer() == null || order.isLoyaltyAwarded()) {
            return 0;
        }
        if (pointTransactionRepository.existsByOrderIdAndTransactionType(order.getId(), "EARN")) {
            return 0;
        }
        int tlPerPoint = getIntSetting("loyalty.tl_per_point", 10);
        int earned = order.getTotalAmount().divide(BigDecimal.valueOf(tlPerPoint), 0, RoundingMode.FLOOR).intValue();
        if (earned <= 0) {
            return 0;
        }
        LoyaltyAccount acc = getOrCreateAccount(order.getCustomer());
        acc.awardPoints(earned);
        recalculateTier(acc);
        loyaltyAccountRepository.save(acc);

        PointTransaction tx = new PointTransaction();
        tx.setLoyaltyAccount(acc);
        tx.setOrder(order);
        tx.setTransactionType("EARN");
        tx.setPointsDelta(earned);
        tx.setBalanceAfter(acc.getAvailablePoints());
        tx.setDescription("Sipariş " + order.getOrderNumber() + " tamamlandı (+" + earned + " puan)");
        pointTransactionRepository.save(tx);

        notificationService.notifyUser(order.getCustomer().getUser(), "LOYALTY_EARNED",
                "Sadakat Puanı Kazandınız!",
                order.getOrderNumber() + " numaralı siparişinizden +" + earned + " Lumé Puanı kazandınız.",
                "LOYALTY", acc.getId());
        return earned;
    }

    @Transactional
    public BigDecimal redeemPointsForDiscount(Customer customer, Order order, int pointsToUse) {
        if (customer == null || pointsToUse <= 0) return BigDecimal.ZERO;
        LoyaltyAccount acc = getOrCreateAccount(customer);
        try {
            acc.redeemPoints(pointsToUse);
        } catch (IllegalStateException | IllegalArgumentException ex) {
            throw new LumeBusinessException(ex.getMessage());
        }
        loyaltyAccountRepository.save(acc);

        BigDecimal pointValue = getDecimalSetting("loyalty.point_tl_value", BigDecimal.ONE);
        BigDecimal discount = TurkishFormatters.scale(pointValue.multiply(BigDecimal.valueOf(pointsToUse)));

        PointTransaction tx = new PointTransaction();
        tx.setLoyaltyAccount(acc);
        tx.setOrder(order);
        tx.setTransactionType("REDEEM");
        tx.setPointsDelta(-pointsToUse);
        tx.setBalanceAfter(acc.getAvailablePoints());
        tx.setDescription("Sipariş indirimi için " + pointsToUse + " puan kullanıldı");
        pointTransactionRepository.save(tx);
        return discount;
    }

    @Transactional
    public void reversePointsOnOrderCancel(Order order) {
        if (order.getCustomer() == null) return;
        LoyaltyAccount acc = getOrCreateAccount(order.getCustomer());
        if (order.isLoyaltyAwarded()) {
            int tlPerPoint = getIntSetting("loyalty.tl_per_point", 10);
            int earned = order.getTotalAmount().divide(BigDecimal.valueOf(tlPerPoint), 0, RoundingMode.FLOOR).intValue();
            if (earned > 0) {
                acc.reverseEarnedPoints(earned);
                recalculateTier(acc);
                loyaltyAccountRepository.save(acc);
                PointTransaction tx = new PointTransaction();
                tx.setLoyaltyAccount(acc);
                tx.setOrder(order);
                tx.setTransactionType("REFUND_ADJUSTMENT");
                tx.setPointsDelta(-earned);
                tx.setBalanceAfter(acc.getAvailablePoints());
                tx.setDescription("İptal/iade puan düzeltmesi: " + order.getOrderNumber());
                pointTransactionRepository.save(tx);
            }
        }
        if (order.getLoyaltyPointsUsed() > 0) {
            acc.setAvailablePoints(acc.getAvailablePoints() + order.getLoyaltyPointsUsed());
            loyaltyAccountRepository.save(acc);
            PointTransaction tx = new PointTransaction();
            tx.setLoyaltyAccount(acc);
            tx.setOrder(order);
            tx.setTransactionType("CANCEL_REFUND");
            tx.setPointsDelta(order.getLoyaltyPointsUsed());
            tx.setBalanceAfter(acc.getAvailablePoints());
            tx.setDescription("İptal edilen siparişte harcanan puanların iadesi");
            pointTransactionRepository.save(tx);
        }
    }

    @Transactional
    public RewardRedemptionDto redeemReward(Long customerId, Long rewardId) {
        Customer customer = customerRepository.findById(customerId)
                .orElseThrow(() -> new LumeBusinessException("Müşteri bulunamadı."));
        Reward reward = rewardRepository.findById(rewardId)
                .orElseThrow(() -> new LumeBusinessException("Ödül bulunamadı."));
        if (!reward.isActive()) {
            throw new LumeBusinessException("Bu ödül şu anda aktif değil.");
        }
        LoyaltyAccount acc = getOrCreateAccount(customer);
        try {
            acc.redeemPoints(reward.getPointsRequired());
        } catch (IllegalStateException ex) {
            throw new LumeBusinessException(ex.getMessage());
        }
        loyaltyAccountRepository.save(acc);

        PointTransaction tx = new PointTransaction();
        tx.setLoyaltyAccount(acc);
        tx.setTransactionType("REWARD_REDEEM");
        tx.setPointsDelta(-reward.getPointsRequired());
        tx.setBalanceAfter(acc.getAvailablePoints());
        tx.setDescription("Ödül kullanımı: " + reward.getName());
        pointTransactionRepository.save(tx);

        RewardRedemption rd = new RewardRedemption();
        rd.setCustomer(customer);
        rd.setReward(reward);
        rd.setLoyaltyAccount(acc);
        rd.setPointsSpent(reward.getPointsRequired());
        rd.setVoucherCode("PRV-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
        rd = rewardRedemptionRepository.save(rd);

        notificationService.notifyUser(customer.getUser(), "REWARD_REDEEMED",
                "Ödül Kuponunuz Hazır!",
                reward.getName() + " ödülünüz aktif. Kupon Kodu: " + rd.getVoucherCode(),
                "REWARD", rd.getId());

        return new RewardRedemptionDto(rd.getId(), reward.getId(), reward.getName(),
                rd.getPointsSpent(), rd.getVoucherCode(), rd.getStatus(), rd.getRedeemedAt());
    }

    // --- KAMPANYALAR ---
    public record CampaignDiscountResult(Campaign campaign, BigDecimal discountAmount) {}

    public CampaignDiscountResult evaluateCampaign(String code, Customer customer, BigDecimal subtotal) {
        if (code == null || code.isBlank()) {
            return new CampaignDiscountResult(null, BigDecimal.ZERO);
        }
        Campaign c = campaignRepository.findByCodeIgnoreCase(code.trim())
                .orElseThrow(() -> new LumeBusinessException("Kampanya kodu bulunamadı: " + code));
        LocalDateTime now = LocalDateTime.now();
        if (!c.isActive() || now.isBefore(c.getStartDate()) || now.isAfter(c.getEndDate())) {
            throw new LumeBusinessException("Bu kampanyanın süresi dolmuş veya aktif değil.");
        }
        if (c.getUsageLimit() != null && c.getUsageCount() >= c.getUsageLimit()) {
            throw new LumeBusinessException("Bu kampanyanın kullanım limiti dolmuştur.");
        }
        if (subtotal.compareTo(c.getMinOrderAmount()) < 0) {
            throw new LumeBusinessException("Bu kampanya için minimum sipariş tutarı: "
                    + TurkishFormatters.formatCurrency(c.getMinOrderAmount()));
        }
        if (c.getCampaignType() == CampaignType.HAPPY_HOUR && c.getHappyHourStart() != null && c.getHappyHourEnd() != null) {
            LocalTime t = LocalTime.now();
            if (t.isBefore(c.getHappyHourStart()) || t.isAfter(c.getHappyHourEnd())) {
                throw new LumeBusinessException("Bu kampanya yalnızca " + c.getHappyHourStart() + " - " + c.getHappyHourEnd() + " saatlerinde geçerlidir.");
            }
        }
        if (c.getCampaignType() == CampaignType.BIRTHDAY && customer != null && customer.getBirthDate() != null) {
            LocalDate today = LocalDate.now();
            if (customer.getBirthDate().getMonth() != today.getMonth()) {
                throw new LumeBusinessException("Doğum günü kampanyası yalnızca doğum ayınızda geçerlidir.");
            }
        }
        if (c.getCampaignType() == CampaignType.LOYALTY_EXCLUSIVE && c.getMinMembershipLevel() != null && customer != null) {
            LoyaltyAccount acc = getOrCreateAccount(customer);
            int requiredOrder = tierOrder(c.getMinMembershipLevel());
            if (acc.getMembershipLevel().getDisplayOrder() < requiredOrder) {
                throw new LumeBusinessException("Bu kampanya " + c.getMinMembershipLevel() + " ve üzeri üyeler içindir.");
            }
        }

        DiscountStrategy strategy = switch (c.getCampaignType()) {
            case FIXED_AMOUNT -> fixedStrategy;
            default -> percentageStrategy;
        };
        BigDecimal discount = TurkishFormatters.scale(strategy.calculate(c, subtotal));
        return new CampaignDiscountResult(c, discount);
    }

    @Transactional
    public void recordCampaignUsage(Campaign campaign, Customer customer, Order order, BigDecimal discount) {
        if (campaign == null || discount.compareTo(BigDecimal.ZERO) <= 0) return;
        campaign.setUsageCount(campaign.getUsageCount() + 1);
        campaignRepository.save(campaign);

        CampaignUsage u = new CampaignUsage();
        u.setCampaign(campaign);
        u.setCustomer(customer);
        u.setOrder(order);
        u.setDiscountAmount(discount);
        campaignUsageRepository.save(u);
    }

    public List<CampaignDto> listActiveCampaigns() {
        LocalDateTime now = LocalDateTime.now();
        return campaignRepository.findByActiveTrueOrderByStartDateDesc().stream()
                .filter(c -> !now.isBefore(c.getStartDate()) && !now.isAfter(c.getEndDate()))
                .map(this::toCampaignDto)
                .toList();
    }

    public List<CampaignDto> listAllCampaigns() {
        return campaignRepository.findAllByOrderByStartDateDesc().stream().map(this::toCampaignDto).toList();
    }

    @Transactional
    public CampaignDto saveCampaign(CampaignDto dto) {
        Campaign c = dto.id() != null ? campaignRepository.findById(dto.id()).orElse(new Campaign()) : new Campaign();
        c.setCode(dto.code() != null ? dto.code().trim().toUpperCase() : null);
        c.setName(dto.name().trim());
        c.setDescription(dto.description());
        c.setCampaignType(dto.campaignType());
        c.setDiscountValue(dto.discountValue());
        c.setMinOrderAmount(dto.minOrderAmount() != null ? dto.minOrderAmount() : BigDecimal.ZERO);
        c.setMaxDiscountAmount(dto.maxDiscountAmount());
        c.setStartDate(dto.startDate() != null ? dto.startDate() : LocalDateTime.now());
        c.setEndDate(dto.endDate() != null ? dto.endDate() : LocalDateTime.now().plusMonths(1));
        c.setHappyHourStart(dto.happyHourStart());
        c.setHappyHourEnd(dto.happyHourEnd());
        c.setMinMembershipLevel(dto.minMembershipLevel());
        c.setUsageLimit(dto.usageLimit());
        c.setStackable(dto.stackable());
        c.setActive(dto.active());
        c = campaignRepository.save(c);
        if (c.isActive()) {
            notificationService.notifyRole("CUSTOMER", "NEW_CAMPAIGN",
                    "Yeni Kampanya: " + c.getName(),
                    c.getDescription() != null ? c.getDescription() : "Yeni fırsat başladı!",
                    "CAMPAIGN", c.getId());
        }
        return toCampaignDto(c);
    }

    public List<MembershipLevelDto> listMembershipLevels() {
        return membershipLevelRepository.findAllByOrderByMinLifetimePointsAsc().stream().map(this::toLevelDto).toList();
    }

    @Transactional
    public MembershipLevelDto updateMembershipLevel(Long id, MembershipLevelDto dto) {
        MembershipLevel ml = membershipLevelRepository.findById(id)
                .orElseThrow(() -> new LumeBusinessException("Üyelik seviyesi bulunamadı."));
        ml.setMinLifetimePoints(dto.minLifetimePoints());
        ml.setMaxLifetimePoints(dto.maxLifetimePoints());
        ml.setPerksSummary(dto.perksSummary());
        return toLevelDto(membershipLevelRepository.save(ml));
    }

    public List<RewardDto> listAllRewards() {
        return rewardRepository.findAllByOrderByPointsRequiredAsc().stream()
                .map(r -> new RewardDto(r.getId(), r.getCode(), r.getName(), r.getDescription(),
                        r.getPointsRequired(), r.getRewardType(), r.getRewardValue(), r.isActive()))
                .toList();
    }

    @Transactional
    public RewardDto saveReward(RewardDto dto) {
        Reward r = dto.id() != null ? rewardRepository.findById(dto.id()).orElse(new Reward()) : new Reward();
        r.setCode(dto.code().trim().toUpperCase());
        r.setName(dto.name().trim());
        r.setDescription(dto.description());
        r.setPointsRequired(dto.pointsRequired());
        r.setRewardType(dto.rewardType());
        r.setRewardValue(dto.rewardValue() != null ? dto.rewardValue() : BigDecimal.ZERO);
        r.setActive(dto.active());
        r = rewardRepository.save(r);
        return new RewardDto(r.getId(), r.getCode(), r.getName(), r.getDescription(),
                r.getPointsRequired(), r.getRewardType(), r.getRewardValue(), r.isActive());
    }

    private void recalculateTier(LoyaltyAccount acc) {
        List<MembershipLevel> levels = membershipLevelRepository.findAllByOrderByMinLifetimePointsAsc();
        MembershipLevel matched = levels.get(0);
        for (MembershipLevel ml : levels) {
            if (acc.getLifetimePoints() >= ml.getMinLifetimePoints()) {
                matched = ml;
            }
        }
        acc.setMembershipLevel(matched);
    }

    private int tierOrder(String code) {
        return membershipLevelRepository.findByCode(code.toUpperCase()).map(MembershipLevel::getDisplayOrder).orElse(1);
    }

    private int getIntSetting(String key, int fallback) {
        return settingRepository.findBySettingKey(key)
                .map(s -> { try { return Integer.parseInt(s.getSettingValue().trim()); } catch (Exception e) { return fallback; } })
                .orElse(fallback);
    }

    private BigDecimal getDecimalSetting(String key, BigDecimal fallback) {
        return settingRepository.findBySettingKey(key)
                .map(s -> { try { return new BigDecimal(s.getSettingValue().trim()); } catch (Exception e) { return fallback; } })
                .orElse(fallback);
    }

    private MembershipLevelDto toLevelDto(MembershipLevel l) {
        return new MembershipLevelDto(l.getId(), l.getCode(), l.getName(), l.getMinLifetimePoints(),
                l.getMaxLifetimePoints(), l.getCardColorHex(), l.getAccentColorHex(), l.getPerksSummary());
    }

    private CampaignDto toCampaignDto(Campaign c) {
        return new CampaignDto(c.getId(), c.getCode(), c.getName(), c.getDescription(), c.getCampaignType(),
                c.getDiscountValue(), c.getMinOrderAmount(), c.getMaxDiscountAmount(), c.getStartDate(),
                c.getEndDate(), c.getHappyHourStart(), c.getHappyHourEnd(), c.getMinMembershipLevel(),
                c.getUsageLimit(), c.getUsageCount(), c.isStackable(), c.isActive());
    }
}
