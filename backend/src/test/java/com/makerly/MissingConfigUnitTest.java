package com.makerly;

import com.makerly.config.AppProperties;
import com.makerly.dto.upload.CloudinarySignRequest;
import com.makerly.exception.ConfigurationException;
import com.makerly.service.CloudinaryService;
import com.makerly.service.HttpRazorpayGateway;
import com.makerly.service.RazorpaySignatureVerifier;
import com.makerly.service.chat.MakerlyChatTools;
import com.makerly.service.chat.QdrantPolicyVectorGateway;
import com.makerly.service.chat.SpringAiChatbotLlmGateway;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;

class MissingConfigUnitTest {

    private AppProperties blankProperties() {
        return new AppProperties(
                new AppProperties.Jwt("", 900_000, 604_800_000),
                new AppProperties.Cookie(false),
                null,
                new AppProperties.Cloudinary("", "", ""),
                new AppProperties.Razorpay("", "", ""),
                new AppProperties.Mail("no-reply@makerly.in", false),
                new AppProperties.Support("support@makerly.in", "+91-80000-00000"),
                new AppProperties.Ai("", 0.65),
                new AppProperties.Policies("../docs/policies"),
                null
        );
    }

    @Test
    void missingApiKeysFailWithClearConfigurationMessages() {
        AppProperties props = blankProperties();

        CloudinaryService cloudinary = new CloudinaryService(props);
        assertThatThrownBy(() -> cloudinary.createSignedUpload(new CloudinarySignRequest("jpg", 1024)))
                .isInstanceOf(ConfigurationException.class)
                .hasMessageContaining("CLOUDINARY_");

        HttpRazorpayGateway razorpay = new HttpRazorpayGateway(props);
        assertThatThrownBy(() -> razorpay.createOrder(10_000, "MKL-1", "INR"))
                .isInstanceOf(ConfigurationException.class)
                .hasMessageContaining("RAZORPAY_");

        RazorpaySignatureVerifier verifier = new RazorpaySignatureVerifier(props);
        assertThatThrownBy(() -> verifier.verifyPaymentSignature("o", "p", "s"))
                .isInstanceOf(ConfigurationException.class)
                .hasMessageContaining("RAZORPAY_KEY_SECRET");

        QdrantPolicyVectorGateway qdrant = new QdrantPolicyVectorGateway(null, props);
        assertThatThrownBy(() -> qdrant.searchPolicyChunks("shipping", 0.65, 3))
                .isInstanceOf(ConfigurationException.class)
                .hasMessageContaining("GEMINI_API_KEY");

        SpringAiChatbotLlmGateway llm = new SpringAiChatbotLlmGateway(null, mock(MakerlyChatTools.class), props);
        assertThatThrownBy(() -> llm.ask("sys", "user"))
                .isInstanceOf(ConfigurationException.class)
                .hasMessageContaining("GEMINI_API_KEY");
    }
}
