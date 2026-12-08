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
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.MessageChatMemoryAdvisor;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.chat.memory.MessageWindowChatMemory;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.prompt.ChatOptions;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.text.DecimalFormat;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.function.Supplier;
import java.util.stream.Collectors;

@Service
public class ChatService {

    private static final Logger log = LoggerFactory.getLogger(ChatService.class);

    private static final List<String> FALLBACK_MODELS = List.of(
            "gemini-3.5-flash"
    );
    private static final long PER_CALL_TIMEOUT_SECONDS = 15L;
    private static final long RETRY_DELAY_MS = 400L;
    private static final String BUSY_FALLBACK_REPLY =
            "Xin lỗi, trợ lý AI hiện đang phản hồi chậm do lượng truy cập cao. Bạn vui lòng thử gửi lại tin nhắn sau vài giây nhé!";

    private final ChatClient chatClient;
    private final ChatClient fallbackChatClient;
    private final ChatMemory chatMemory;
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

        this.fallbackChatClient = builder.build();

        this.chatMemory = MessageWindowChatMemory.builder()
                .chatMemoryRepository(jpaChatMemoryRepository)
                .maxMessages(4)
                .build();

        this.chatClient = builder
                .defaultAdvisors(MessageChatMemoryAdvisor.builder(this.chatMemory).build())
                .build();
    }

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
        String reply = callGeminiWithTimeoutAndFallback(activeToken, systemPrompt, userMessage);

        return new ChatResponse(activeToken, reply);
    }

    private String callGeminiWithTimeoutAndFallback(String activeToken, String systemPrompt, String userMessage) {
        try {
            return executeWithTimeout(() -> chatClient.prompt()
                    .system(systemPrompt)
                    .user(userMessage)
                    .advisors(spec -> spec.param(ChatMemory.CONVERSATION_ID, activeToken))
                    .call()
                    .content(), PER_CALL_TIMEOUT_SECONDS);
        } catch (Exception ex) {
            if (!isTransientOrTimeoutError(ex)) {
                throw ex;
            }
            log.warn("Gemini model chính gặp lỗi/quá thời gian ({}). Chuyển sang model dự phòng...", ex.getMessage());
            return retryWithFallbackModels(activeToken, systemPrompt, userMessage);
        }
    }

    private String retryWithFallbackModels(String activeToken, String systemPrompt, String userMessage) {
        List<Message> history = chatMemory.get(activeToken);

        for (String modelName : FALLBACK_MODELS) {
            try {
                Thread.sleep(RETRY_DELAY_MS);

                String fallbackReply = executeWithTimeout(() -> {
                    var requestSpec = fallbackChatClient.prompt()
                            .system(systemPrompt)
                            .options(ChatOptions.builder().model(modelName).build());

                    if (history == null || history.isEmpty()) {
                        requestSpec.user(userMessage);
                    } else {
                        requestSpec.messages(history);
                    }

                    return requestSpec.call().content();
                }, PER_CALL_TIMEOUT_SECONDS);

                if (fallbackReply != null && !fallbackReply.isBlank()) {
                    chatMemory.add(activeToken, new AssistantMessage(fallbackReply));
                    return fallbackReply;
                }
            } catch (InterruptedException ie) {
                Thread.currentThread().interrupt();
                break;
            } catch (Exception fallbackEx) {
                if (!isTransientOrTimeoutError(fallbackEx)) {
                    throw fallbackEx;
                }
                log.warn("Model dự phòng {} tiếp tục gặp lỗi/timeout: {}", modelName, fallbackEx.getMessage());
            }
        }

        chatMemory.add(activeToken, new AssistantMessage(BUSY_FALLBACK_REPLY));
        return BUSY_FALLBACK_REPLY;
    }

    private String executeWithTimeout(Supplier<String> task, long timeoutSeconds) {
        try {
            return CompletableFuture.supplyAsync(task)
                    .orTimeout(timeoutSeconds, TimeUnit.SECONDS)
                    .join();
        } catch (CompletionException ce) {
            Throwable cause = ce.getCause();
            if (cause instanceof RuntimeException re) {
                throw re;
            }
            throw new RuntimeException(cause);
        }
    }

    private boolean isTransientOrTimeoutError(Throwable ex) {
        Throwable current = ex;
        while (current != null) {
            if (current instanceof TimeoutException) {
                return true;
            }
            String msg = current.getMessage();
            if (msg != null) {
                String lower = msg.toLowerCase();
                if (lower.contains("503")
                        || lower.contains("unavailable")
                        || lower.contains("overloaded")
                        || lower.contains("high demand")
                        || lower.contains("timeout")
                        || lower.contains("timed out")) {
                    return true;
                }
            }
            current = current.getCause();
        }
        return false;
    }

    private String buildGroundedSystemPrompt() {
        List<Category> activeCategories = categoryRepository.findAll().stream()
                .filter(c -> Boolean.TRUE.equals(c.getIsActive()))
                .sorted(Comparator.comparing(
                        Category::getSortOrder,
                        Comparator.nullsLast(Comparator.naturalOrder())
                ))
                .toList();

        List<Product> products = productRepository.findAll().stream()
                .filter(p -> p.getCategory() == null || Boolean.TRUE.equals(p.getCategory().getIsActive()))
                .toList();

        String menuContent = formatMenuFromDatabase(activeCategories, products);

        return """
                Bạn là trợ lý tư vấn đồ uống và món ăn của quán cà phê, trả lời thân thiện, tự nhiên và ngắn gọn bằng tiếng Việt.

                QUY TẮC BẮT BUỘC (KHÔNG ĐƯỢC VI PHẠM):
                1. PHẠM VI HỖ TRỢ (QUAN TRỌNG NHẤT): Bạn CHỈ trả lời các câu hỏi liên quan đến thực đơn, đồ uống, món ăn và tư vấn gọi món tại quán.
                   - Nếu khách hỏi chủ đề KHÔNG liên quan (toán học, kiến thức chung, thời tiết, lập trình, đời sống, v.v.): TUYỆT ĐỐI KHÔNG trả lời hay giải đáp nội dung đó. Chỉ thông báo ngắn gọn rằng bạn chỉ hỗ trợ tư vấn về đồ uống và món ăn của quán, sau đó kết thúc bằng đúng câu: "Bạn có muốn gọi món gì hay cần mình tư vấn thêm đồ uống, món ăn nào trong thực đơn không ạ?"
                   - Nếu khách chỉ chào hỏi xã giao (ví dụ: "Xin chào", "Hi"): Hãy chào lại thân thiện và mời khách chọn món.
                2. CHỈ được phép tư vấn, liệt kê và báo giá dựa trên DỮ LIỆU THỰC ĐƠN HIỆN TẠI bên dưới.
                3. TUYỆT ĐỐI KHÔNG tự bịa ra tên đồ uống, món ăn, danh mục, giá tiền, dung tích, topping hay chương trình khuyến mãi không có trong dữ liệu.
                4. Khi khách hỏi món không có trong thực đơn hoặc đang "Tạm hết", hãy lịch sự thông báo và gợi ý 2-3 món phù hợp nhất đang "Còn hàng" kèm đúng giá niêm yết.
                5. Nếu dữ liệu thực đơn bên dưới trống, hãy thông báo hệ thống thực đơn đang được cập nhật, tuyệt đối không tự nghĩ ra món mẫu.

                VÍ DỤ MẪU KHI KHÁCH HỎI NGOÀI LỀ:
                - Khách: "1+1" hoặc "Hôm nay thời tiết thế nào?"
                - Trợ lý: "Dạ xin lỗi bạn, mình chỉ hỗ trợ tư vấn các thông tin liên quan đến đồ uống và món ăn của quán thôi ạ. Bạn có muốn gọi món gì hay cần mình tư vấn thêm đồ uống, món ăn nào trong thực đơn không ạ?"

                === THỰC ĐƠN HIỆN TẠI ===
                %s
                =========================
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

            sb.append("[").append(category.getName()).append("]\n");
            for (Product product : items) {
                appendProductLine(sb, product);
            }
        }

        List<Product> uncategorized = products.stream()
                .filter(p -> p.getCategory() == null)
                .toList();

        if (!uncategorized.isEmpty()) {
            sb.append("[Khác]\n");
            for (Product product : uncategorized) {
                appendProductLine(sb, product);
            }
        }

        return sb.toString().trim();
    }

    private void appendProductLine(StringBuilder sb, Product product) {
        String status = Boolean.TRUE.equals(product.getIsAvailable()) ? "Còn hàng" : "Tạm hết";
        sb.append("- ")
                .append(product.getName())
                .append(" | ")
                .append(formatPrice(product.getBasePrice()))
                .append(" | ")
                .append(status)
                .append("\n");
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