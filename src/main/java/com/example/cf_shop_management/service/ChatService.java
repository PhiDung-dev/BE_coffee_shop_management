package com.example.cf_shop_management.service;

import com.example.cf_shop_management.entity.Account;
import com.example.cf_shop_management.entity.Category;
import com.example.cf_shop_management.entity.ChatSession;
import com.example.cf_shop_management.entity.Product;
import com.example.cf_shop_management.exception.AppException;
import com.example.cf_shop_management.exception.ErrorCode;
import com.example.cf_shop_management.repository.AccountRepository;
import com.example.cf_shop_management.repository.CategoryRepository;
import com.example.cf_shop_management.repository.ChatSessionRepository;
import com.example.cf_shop_management.repository.JpaChatMemoryRepository;
import com.example.cf_shop_management.repository.ProductRepository;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.MessageChatMemoryAdvisor;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.chat.memory.MessageWindowChatMemory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.text.DecimalFormat;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class ChatService {

    private final ChatClient chatClient;
    private final ChatSessionRepository sessionRepository;
    private final AccountRepository accountRepository;
    private final CategoryRepository categoryRepository;
    private final ProductRepository productRepository;

    public ChatService(
            ChatClient.Builder builder,
            JpaChatMemoryRepository jpaChatMemoryRepository,
            ChatSessionRepository sessionRepository,
            AccountRepository accountRepository,
            CategoryRepository categoryRepository,
            ProductRepository productRepository) {
        this.sessionRepository = sessionRepository;
        this.accountRepository = accountRepository;
        this.categoryRepository = categoryRepository;
        this.productRepository = productRepository;

        ChatMemory chatMemory = MessageWindowChatMemory.builder()
                .chatMemoryRepository(jpaChatMemoryRepository)
                .maxMessages(20)
                .build();

        this.chatClient = builder
                .defaultAdvisors(MessageChatMemoryAdvisor.builder(chatMemory).build())
                .build();
    }

    @Transactional
    public ChatResponse chat(String sessionToken, Long accountId, String userMessage) {
        String activeToken = (sessionToken == null || sessionToken.isBlank())
                ? UUID.randomUUID().toString()
                : sessionToken.trim();

        boolean isNewSession = false;
        ChatSession session = sessionRepository.findBySessionToken(activeToken).orElse(null);
        if (session == null) {
            session = ChatSession.builder()
                    .sessionToken(activeToken)
                    .build();
            isNewSession = true;
        }

        boolean shouldSave = isNewSession;
        if (accountId != null && session.getAccount() == null) {
            Account account = accountRepository.findById(accountId)
                    .orElseThrow(() -> new AppException(ErrorCode.ACCOUNT_NOT_EXISTED));
            session.setAccount(account);
            shouldSave = true;
        }

        if (shouldSave) {
            sessionRepository.save(session);
        }

        String systemPrompt = buildGroundedSystemPrompt();

        String reply = chatClient.prompt()
                .system(systemPrompt)
                .user(userMessage)
                .advisors(spec -> spec.param(ChatMemory.CONVERSATION_ID, activeToken))
                .call()
                .content();

        return new ChatResponse(activeToken, reply);
    }

    private String buildGroundedSystemPrompt() {
        List<Category> activeCategories = categoryRepository.findAll().stream()
                .filter(c -> Boolean.TRUE.equals(c.getIsActive()))
                .sorted(Comparator.comparing(
                        Category::getSortOrder,
                        Comparator.nullsLast(Comparator.naturalOrder())
                ))
                .toList();

        List<Product> availableProducts = productRepository.findAll().stream()
                .filter(p -> Boolean.TRUE.equals(p.getIsAvailable()))
                .filter(p -> p.getCategory() == null || Boolean.TRUE.equals(p.getCategory().getIsActive()))
                .toList();

        String menuContent = formatMenuFromDatabase(activeCategories, availableProducts);

        return """
                Bạn là trợ lý tư vấn đồ uống và món ăn của quán cà phê, trả lời thân thiện, tự nhiên và ngắn gọn bằng tiếng Việt.

                QUY TẮC BẮT BUỘC (KHÔNG ĐƯỢC VI PHẠM):
                1. CHỈ được phép tư vấn, liệt kê và báo giá dựa trên DỮ LIỆU THỰC ĐƠN HIỆN TẠI bên dưới.
                2. TUYỆT ĐỐI KHÔNG tự bịa ra tên đồ uống, món ăn, danh mục, giá tiền, dung tích, topping hay chương trình khuyến mãi không có trong dữ liệu.
                3. Khi khách hỏi món không có trong thực đơn (hoặc đang tạm hết), hãy lịch sự thông báo quán hiện không phục vụ món đó và gợi ý 2-3 món phù hợp nhất ĐANG CÓ SẴN trong thực đơn kèm đúng giá niêm yết.
                4. Nếu dữ liệu thực đơn bên dưới trống, hãy thông báo hệ thống thực đơn đang được cập nhật, tuyệt đối không tự nghĩ ra món mẫu.

                === DỮ LIỆU THỰC ĐƠN HIỆN TẠI CỦA QUÁN ===
                %s
                ==========================================
                """.formatted(menuContent);
    }

    private String formatMenuFromDatabase(List<Category> categories, List<Product> products) {
        if (products.isEmpty()) {
            return "(Hiện chưa có món nào khả dụng trong cơ sở dữ liệu)";
        }

        Map<Long, List<Product>> productsByCategoryId = products.stream()
                .filter(p -> p.getCategory() != null && p.getCategory().getId() != null)
                .collect(Collectors.groupingBy(p -> p.getCategory().getId()));

        StringBuilder sb = new StringBuilder();

        for (Category category : categories) {
            List<Product> items = productsByCategoryId.get(category.getId());
            if (items == null || items.isEmpty()) {
                continue;
            }

            sb.append("- Danh mục: ").append(category.getName()).append("\n");
            for (Product product : items) {
                sb.append("  * ")
                        .append(product.getName())
                        .append(" | Giá: ")
                        .append(formatPrice(product.getBasePrice()));

                if (product.getDescription() != null && !product.getDescription().isBlank()) {
                    sb.append(" | Mô tả: ").append(product.getDescription().trim());
                }
                sb.append("\n");
            }
        }

        List<Product> uncategorized = products.stream()
                .filter(p -> p.getCategory() == null)
                .toList();

        if (!uncategorized.isEmpty()) {
            sb.append("- Danh mục khác:\n");
            for (Product product : uncategorized) {
                sb.append("  * ")
                        .append(product.getName())
                        .append(" | Giá: ")
                        .append(formatPrice(product.getBasePrice()));
                if (product.getDescription() != null && !product.getDescription().isBlank()) {
                    sb.append(" | Mô tả: ").append(product.getDescription().trim());
                }
                sb.append("\n");
            }
        }

        return sb.toString().trim();
    }

    private String formatPrice(BigDecimal price) {
        if (price == null) {
            return "Chưa cập nhật giá";
        }
        DecimalFormat formatter = new DecimalFormat("#,###");
        return formatter.format(price).replace(',', '.') + " VNĐ";
    }

    public record ChatResponse(String sessionToken, String reply) {}
}