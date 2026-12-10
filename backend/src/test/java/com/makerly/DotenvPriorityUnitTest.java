package com.makerly;

import com.makerly.config.DotenvEnvironmentPostProcessor;
import org.junit.jupiter.api.Test;
import org.springframework.boot.SpringApplication;
import org.springframework.core.env.MapPropertySource;
import org.springframework.core.env.StandardEnvironment;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class DotenvPriorityUnitTest {

    @Test
    void realEnvironmentVariablesOverrideDotenvWhileOtherDotenvValuesRemain() {
        StandardEnvironment env = new StandardEnvironment();
        env.getPropertySources().replace(
                StandardEnvironment.SYSTEM_ENVIRONMENT_PROPERTY_SOURCE_NAME,
                new MapPropertySource(
                        StandardEnvironment.SYSTEM_ENVIRONMENT_PROPERTY_SOURCE_NAME,
                        Map.of(
                                "DB_URL", "jdbc:mysql://gateway01.tidbcloud.com:4000/makerly?sslMode=VERIFY_IDENTITY",
                                "DB_USERNAME", "prefix.root",
                                "DB_PASSWORD", "override-secret"
                        )
                )
        );

        new DotenvEnvironmentPostProcessor().postProcessEnvironment(env, new SpringApplication());

        assertThat(env.getProperty("DB_URL"))
                .isEqualTo("jdbc:mysql://gateway01.tidbcloud.com:4000/makerly?sslMode=VERIFY_IDENTITY");
        assertThat(env.getProperty("DB_USERNAME")).isEqualTo("prefix.root");
        assertThat(env.getProperty("DB_PASSWORD")).isEqualTo("override-secret");
        assertThat(env.getProperty("QDRANT_HOST")).isEqualTo("localhost");
    }
}
