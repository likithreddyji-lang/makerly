package com.makerly;

import com.makerly.config.AdminInitializer;
import com.makerly.config.AppProperties;
import com.makerly.dto.auth.RegisterRequest;
import com.makerly.entity.User;
import com.makerly.repository.UserRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.DefaultApplicationArguments;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.mock.env.MockEnvironment;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class ProdSecurityAndAdminTest {

    private final PasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    @Test
    void prodProfileRefusesMissingShortOrDefaultAdminPassword() {
        UserRepository repo = mock(UserRepository.class);
        AppProperties emptyProps = new AppProperties(null, null, null, null, null, null, null, null, null,
                new AppProperties.AdminSeed("admin@makerly.in", ""));

        MockEnvironment missingEnv = new MockEnvironment().withProperty("ADMIN_EMAIL", "admin@makerly.in");
        missingEnv.setActiveProfiles("prod");
        assertThatThrownBy(() -> new AdminInitializer(emptyProps, repo, passwordEncoder, missingEnv)
                .run(new DefaultApplicationArguments()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("ADMIN_PASSWORD");

        MockEnvironment shortEnv = new MockEnvironment()
                .withProperty("ADMIN_EMAIL", "admin@makerly.in")
                .withProperty("ADMIN_PASSWORD", "TooShort123");
        shortEnv.setActiveProfiles("prod");
        assertThatThrownBy(() -> new AdminInitializer(emptyProps, repo, passwordEncoder, shortEnv)
                .run(new DefaultApplicationArguments()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("at least 12 characters");

        MockEnvironment defaultEnv = new MockEnvironment()
                .withProperty("ADMIN_EMAIL", "admin@makerly.in")
                .withProperty("ADMIN_PASSWORD", AdminInitializer.OLD_DEFAULT_PASSWORD);
        defaultEnv.setActiveProfiles("prod");
        assertThatThrownBy(() -> new AdminInitializer(emptyProps, repo, passwordEncoder, defaultEnv)
                .run(new DefaultApplicationArguments()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("old default password");
    }

    @Test
    void prodProfileAcceptsStrongAdminPasswordFromEnv() {
        UserRepository repo = mock(UserRepository.class);
        when(repo.existsByEmailIgnoreCase("prod@makerly.in")).thenReturn(false);
        AppProperties emptyProps = new AppProperties(null, null, null, null, null, null, null, null, null, null);

        MockEnvironment strongEnv = new MockEnvironment()
                .withProperty("ADMIN_EMAIL", "prod@makerly.in")
                .withProperty("ADMIN_PASSWORD", "MakerlyProdSecret#99");
        strongEnv.setActiveProfiles("prod");

        new AdminInitializer(emptyProps, repo, passwordEncoder, strongEnv)
                .run(new DefaultApplicationArguments());
        verify(repo).save(any(User.class));
    }

    @SpringBootTest(properties = {
            "ADMIN_EMAIL=prod-suite@makerly.in",
            "ADMIN_PASSWORD=StrongProdAdminPassword#2026",
            "CORS_ALLOWED_ORIGINS=https://shop.makerly.in"
    })
    @AutoConfigureMockMvc
    @ActiveProfiles({"test", "prod"})
    static class ProdProfileHttpHardeningTest {

        @Autowired
        private MockMvc mockMvc;

        @Autowired
        private ObjectMapper objectMapper;

        @Value("${makerly.mail.enabled}")
        private boolean prodMailEnabled;

        @Value("${spring.mail.properties.mail.smtp.connectiontimeout}")
        private int smtpConnectTimeout;

        @Value("${spring.mail.properties.mail.smtp.timeout}")
        private int smtpReadTimeout;

        @Value("${spring.mail.properties.mail.smtp.writetimeout}")
        private int smtpWriteTimeout;

        @Test
        void prodDisablesSwaggerExposesOnlyHealthAndRestrictsCors() throws Exception {
            assertThat(prodMailEnabled).isFalse();
            assertThat(smtpConnectTimeout).isEqualTo(5000);
            assertThat(smtpReadTimeout).isEqualTo(5000);
            assertThat(smtpWriteTimeout).isEqualTo(5000);
            mockMvc.perform(get("/v3/api-docs"))
                    .andExpect(status().isUnauthorized());

            mockMvc.perform(get("/swagger-ui.html"))
                    .andExpect(status().isUnauthorized());

            mockMvc.perform(get("/actuator/info"))
                    .andExpect(status().isUnauthorized());

            mockMvc.perform(get("/api/health").header(HttpHeaders.ORIGIN, "https://shop.makerly.in"))
                    .andExpect(status().isOk())
                    .andExpect(header().string(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, "https://shop.makerly.in"));

            mockMvc.perform(get("/api/health").header(HttpHeaders.ORIGIN, "http://localhost:5173"))
                    .andExpect(status().isForbidden());

            var res = mockMvc.perform(post("/api/auth/register")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(
                                    new RegisterRequest("Prod Buyer", "prodcookie@example.com", "StrongPass123!", null))))
                    .andExpect(status().isCreated())
                    .andReturn();
            String setCookie = res.getResponse().getHeader(HttpHeaders.SET_COOKIE);
            assertThat(setCookie).contains("HttpOnly");
            assertThat(setCookie).contains("Secure");
            assertThat(setCookie).contains("SameSite=None");
        }
    }
}
