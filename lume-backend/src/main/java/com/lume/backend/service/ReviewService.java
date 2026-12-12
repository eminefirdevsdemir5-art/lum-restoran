package com.lume.backend.service;

import com.lume.backend.entity.*;
import com.lume.backend.exception.LumeBusinessException;
import com.lume.backend.repository.*;
import com.lume.common.dto.OperationsDtos.*;
import com.lume.common.enums.OrderStatus;
import com.lume.common.utility.TurkishFormatters;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;

@Service
public class ReviewService {

    private final ProductReviewRepository productReviewRepository;
    private final ReviewImageRepository reviewImageRepository;
    private final RestaurantReviewRepository restaurantReviewRepository;
    private final StaffReviewRepository staffReviewRepository;
    private final OrderItemRepository orderItemRepository;
    private final OrderRepository orderRepository;
    private final ProductRepository productRepository;
    private final CustomerRepository customerRepository;
    private final RestaurantSectionRepository sectionRepository;
    private final EmployeeRepository employeeRepository;
    private final AuditAndNotificationService notificationService;

    public ReviewService(
            ProductReviewRepository productReviewRepository,
            ReviewImageRepository reviewImageRepository,
            RestaurantReviewRepository restaurantReviewRepository,
            StaffReviewRepository staffReviewRepository,
            OrderItemRepository orderItemRepository,
            OrderRepository orderRepository,
            ProductRepository productRepository,
            CustomerRepository customerRepository,
            RestaurantSectionRepository sectionRepository,
            EmployeeRepository employeeRepository,
            AuditAndNotificationService notificationService
    ) {
        this.productReviewRepository = productReviewRepository;
        this.reviewImageRepository = reviewImageRepository;
        this.restaurantReviewRepository = restaurantReviewRepository;
        this.staffReviewRepository = staffReviewRepository;
        this.orderItemRepository = orderItemRepository;
        this.orderRepository = orderRepository;
        this.productRepository = productRepository;
        this.customerRepository = customerRepository;
        this.sectionRepository = sectionRepository;
        this.employeeRepository = employeeRepository;
        this.notificationService = notificationService;
    }

    @Transactional
    public ProductReviewDto createOrUpdateProductReview(ProductReviewCreateRequest req, Long customerId) {
        if (req.rating() < 1 || req.rating() > 5) {
            throw new LumeBusinessException("Puan 1 ile 5 arasında olmalıdır.");
        }
        OrderItem item = orderItemRepository.findById(req.orderItemId())
                .orElseThrow(() -> new LumeBusinessException("Sipariş kalemi bulunamadı."));
        Order order = item.getOrder();
        if (order.getCustomer() == null || !order.getCustomer().getId().equals(customerId)) {
            throw new LumeBusinessException("Yalnızca kendi sipariş ettiğiniz ürünleri değerlendirebilirsiniz.", HttpStatus.FORBIDDEN);
        }
        if (order.getStatus() != OrderStatus.DELIVERED) {
            throw new LumeBusinessException("Yalnızca teslim edilmiş siparişlerdeki ürünler değerlendirilebilir.");
        }
        if (item.getProduct() == null) {
            throw new LumeBusinessException("Bu kalem doğrudan puanlanabilir bir yemek ürünü değildir.");
        }

        Optional<ProductReview> existingOpt = productReviewRepository.findByOrderItemId(item.getId());
        ProductReview review;
        if (existingOpt.isPresent()) {
            throw new LumeBusinessException("Bu sipariş kalemi daha önce puanlanmıştır. Düzenlemek için mevcut yorumunuzu güncelleyin.", HttpStatus.CONFLICT);
        } else {
            review = new ProductReview();
            review.setProduct(item.getProduct());
            review.setCustomer(order.getCustomer());
            review.setOrderItem(item);
        }
        review.setRating(req.rating());
        review.setRatingLabel(TurkishFormatters.ratingLabel(req.rating()));
        review.setComment(req.comment());
        review = productReviewRepository.save(review);

        if (req.imagePaths() != null) {
            for (String path : req.imagePaths()) {
                if (path != null && !path.isBlank()) {
                    ReviewImage ri = new ReviewImage();
                    ri.setProductReview(review);
                    ri.setImagePath(path);
                    reviewImageRepository.save(ri);
                }
            }
        }

        recalculateProductRating(item.getProduct().getId());

        notificationService.notifyRole("ADMIN", "REVIEW_ADDED",
                "Yeni Yemek Değerlendirmesi: " + item.getProduct().getName(),
                req.rating() + "/5 yıldız (" + review.getRatingLabel() + ")",
                "PRODUCT_REVIEW", review.getId());
        return toProductReviewDto(review);
    }

    @Transactional
    public ProductReviewDto updateOwnProductReview(Long reviewId, ProductReviewCreateRequest req, Long customerId) {
        if (req.rating() < 1 || req.rating() > 5) {
            throw new LumeBusinessException("Puan 1 ile 5 arasında olmalıdır.");
        }
        ProductReview review = productReviewRepository.findById(reviewId)
                .orElseThrow(() -> new LumeBusinessException("Değerlendirme bulunamadı."));
        if (!review.getCustomer().getId().equals(customerId)) {
            throw new LumeBusinessException("Yalnızca kendi değerlendirmenizi düzenleyebilirsiniz.", HttpStatus.FORBIDDEN);
        }
        review.setRating(req.rating());
        review.setRatingLabel(TurkishFormatters.ratingLabel(req.rating()));
        review.setComment(req.comment());
        review = productReviewRepository.save(review);
        recalculateProductRating(review.getProduct().getId());
        return toProductReviewDto(review);
    }

    @Transactional
    public ProductReviewDto replyProductReview(Long reviewId, String reply) {
        ProductReview r = productReviewRepository.findById(reviewId)
                .orElseThrow(() -> new LumeBusinessException("Değerlendirme bulunamadı."));
        r.setAdminReply(reply);
        r.setAdminRepliedAt(LocalDateTime.now());
        return toProductReviewDto(productReviewRepository.save(r));
    }

    public ProductReviewSummaryDto getProductReviews(Long productId, String sortBy) {
        List<ProductReview> reviews = new ArrayList<>(productReviewRepository.findByProductIdOrderByCreatedAtDesc(productId));
        if ("HIGHEST".equalsIgnoreCase(sortBy)) {
            reviews.sort(Comparator.comparingInt(ProductReview::getRating).reversed());
        } else if ("LOWEST".equalsIgnoreCase(sortBy)) {
            reviews.sort(Comparator.comparingInt(ProductReview::getRating));
        }
        Map<Integer, Long> dist = new LinkedHashMap<>();
        for (int s = 5; s >= 1; s--) {
            final int star = s;
            dist.put(star, reviews.stream().filter(r -> r.getRating() == star).count());
        }
        double avg = reviews.isEmpty() ? 0.0
                : Math.round(reviews.stream().mapToInt(ProductReview::getRating).average().orElse(0.0) * 100.0) / 100.0;
        return new ProductReviewSummaryDto(productId, avg, reviews.size(), dist,
                reviews.stream().map(this::toProductReviewDto).toList());
    }

    public List<ProductReviewDto> listCustomerProductReviews(Long customerId) {
        return productReviewRepository.findByCustomerIdOrderByCreatedAtDesc(customerId)
                .stream().map(this::toProductReviewDto).toList();
    }

    public List<ProductReviewDto> listAllProductReviews() {
        return productReviewRepository.findAll().stream()
                .sorted(Comparator.comparing(ProductReview::getCreatedAt).reversed())
                .map(this::toProductReviewDto).toList();
    }

    // --- RESTORAN VE GARSON DENEYİMİ ---
    @Transactional
    public RestaurantReviewDto createRestaurantReview(RestaurantReviewCreateRequest req, Long customerId) {
        validateStar(req.foodTasteRating(), "Yemek lezzeti");
        validateStar(req.presentationRating(), "Sunum kalitesi");
        validateStar(req.waiterServiceRating(), "Garson hizmeti");
        validateStar(req.serviceSpeedRating(), "Servis hızı");
        validateStar(req.cleanlinessRating(), "Temizlik");
        validateStar(req.atmosphereRating(), "Restoran atmosferi");
        validateStar(req.valueForMoneyRating(), "Fiyat-performans");

        Customer customer = customerRepository.findById(customerId)
                .orElseThrow(() -> new LumeBusinessException("Müşteri bulunamadı."));
        Order order = req.orderId() != null ? orderRepository.findById(req.orderId()).orElse(null) : null;
        RestaurantSection section = req.sectionId() != null ? sectionRepository.findById(req.sectionId()).orElse(null)
                : (order != null ? order.getTable().getSection() : null);

        RestaurantReview rr = new RestaurantReview();
        rr.setCustomer(customer);
        rr.setOrder(order);
        rr.setSection(section);
        rr.setFoodTasteRating(req.foodTasteRating());
        rr.setPresentationRating(req.presentationRating());
        rr.setWaiterServiceRating(req.waiterServiceRating());
        rr.setServiceSpeedRating(req.serviceSpeedRating());
        rr.setCleanlinessRating(req.cleanlinessRating());
        rr.setAtmosphereRating(req.atmosphereRating());
        rr.setValueForMoneyRating(req.valueForMoneyRating());
        rr.computeOverallRating();
        rr.setComment(req.comment());
        rr.setSuggestionOrComplaint(req.suggestionOrComplaint());
        rr = restaurantReviewRepository.save(rr);

        Long waiterEmpId = req.waiterEmployeeId() != null ? req.waiterEmployeeId()
                : (order != null && order.getWaiter() != null ? order.getWaiter().getId() : null);
        if (waiterEmpId != null && req.waiterRating() != null && req.waiterRating() >= 1 && req.waiterRating() <= 5) {
            employeeRepository.findById(waiterEmpId).ifPresent(emp -> {
                StaffReview sr = new StaffReview();
                sr.setEmployee(emp);
                sr.setCustomer(customer);
                sr.setOrder(order);
                sr.setRating(req.waiterRating());
                sr.setComment(req.waiterComment());
                staffReviewRepository.save(sr);
            });
        }

        notificationService.notifyRole("ADMIN", "REVIEW_ADDED",
                "Yeni Restoran Değerlendirmesi (" + rr.getOverallRating() + "/5)",
                rr.getComment() != null ? rr.getComment() : "Müşteri deneyimi puanlandı.",
                "RESTAURANT_REVIEW", rr.getId());
        return toRestaurantReviewDto(rr);
    }

    @Transactional
    public RestaurantReviewDto replyRestaurantReview(Long id, String reply) {
        RestaurantReview rr = restaurantReviewRepository.findById(id)
                .orElseThrow(() -> new LumeBusinessException("Restoran değerlendirmesi bulunamadı."));
        rr.setAdminReply(reply);
        rr.setAdminRepliedAt(LocalDateTime.now());
        return toRestaurantReviewDto(restaurantReviewRepository.save(rr));
    }

    public List<RestaurantReviewDto> listRestaurantReviews() {
        return restaurantReviewRepository.findAllByOrderByCreatedAtDesc().stream()
                .map(this::toRestaurantReviewDto).toList();
    }

    public List<StaffReviewDto> listStaffReviews() {
        return staffReviewRepository.findAllByOrderByCreatedAtDesc().stream()
                .map(sr -> new StaffReviewDto(sr.getId(), sr.getEmployee().getId(),
                        sr.getEmployee().getUser().getFullName(),
                        maskCustomerName(sr.getCustomer().getUser()),
                        sr.getRating(), sr.getComment(), sr.getCreatedAt()))
                .toList();
    }

    private void recalculateProductRating(Long productId) {
        productRepository.findById(productId).ifPresent(p -> {
            List<ProductReview> all = productReviewRepository.findByProductIdOrderByCreatedAtDesc(productId);
            p.setReviewCount(all.size());
            if (all.isEmpty()) {
                p.setAverageRating(0.0);
            } else {
                double avg = all.stream().mapToInt(ProductReview::getRating).average().orElse(0.0);
                p.setAverageRating(Math.round(avg * 100.0) / 100.0);
            }
            productRepository.save(p);
        });
    }

    private void validateStar(int val, String field) {
        if (val < 1 || val > 5) {
            throw new LumeBusinessException(field + " puanı 1 ile 5 arasında olmalıdır.");
        }
    }

    /**
     * Kişisel veri koruması: Herkese açık yorumlarda tam soyad yerine baş harf gösterilir (örn. "Ahmet Y.").
     */
    private String maskCustomerName(User u) {
        if (u == null) return "Misafir";
        String ln = u.getLastName() != null && !u.getLastName().isBlank() ? u.getLastName().substring(0, 1) + "." : "";
        return u.getFirstName() + " " + ln;
    }

    private ProductReviewDto toProductReviewDto(ProductReview r) {
        List<String> imgs = reviewImageRepository.findByProductReviewId(r.getId()).stream()
                .map(ReviewImage::getImagePath).toList();
        return new ProductReviewDto(
                r.getId(), r.getProduct().getId(), r.getProduct().getName(),
                r.getCustomer().getId(), maskCustomerName(r.getCustomer().getUser()),
                r.getOrderItem().getId(), r.getRating(),
                r.getRatingLabel() != null ? r.getRatingLabel() : TurkishFormatters.ratingLabel(r.getRating()),
                r.getComment(), r.getAdminReply(), r.getAdminRepliedAt(), imgs, r.getCreatedAt()
        );
    }

    private RestaurantReviewDto toRestaurantReviewDto(RestaurantReview r) {
        return new RestaurantReviewDto(
                r.getId(), maskCustomerName(r.getCustomer().getUser()),
                r.getSection() != null ? r.getSection().getId() : null,
                r.getSection() != null ? r.getSection().getName() : "Genel",
                r.getFoodTasteRating(), r.getPresentationRating(), r.getWaiterServiceRating(),
                r.getServiceSpeedRating(), r.getCleanlinessRating(), r.getAtmosphereRating(),
                r.getValueForMoneyRating(), r.getOverallRating(), r.getComment(),
                r.getSuggestionOrComplaint(), r.getAdminReply(), r.getAdminRepliedAt(), r.getCreatedAt()
        );
    }
}
