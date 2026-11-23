package kz.kbtu.roombook.notify;

import org.junit.jupiter.api.Test;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;

import static org.assertj.core.api.Assertions.assertThat;

class TelegramConditionTest {

    @Configuration
    @EnableConfigurationProperties(TelegramProperties.class)
    @Import({EmailNotificationSender.class, TelegramNotificationSender.class, BookingNotifier.class})
    static class NotifyConfig {
    }

    private final ApplicationContextRunner runner = new ApplicationContextRunner()
            .withUserConfiguration(NotifyConfig.class);

    @Test
    void telegramSenderExistsWhenEnabled() {
        runner.withPropertyValues("roombook.notify.telegram.enabled=true")
                .run(ctx -> {
                    assertThat(ctx).hasBean("telegram");
                    assertThat(ctx.getBean(BookingNotifier.class).channels())
                            .containsExactlyInAnyOrder("email", "telegram");
                });
    }

    @Test
    void telegramSenderSkippedWhenDisabled() {
        runner.withPropertyValues("roombook.notify.telegram.enabled=false")
                .run(ctx -> {
                    assertThat(ctx).doesNotHaveBean("telegram");
                    assertThat(ctx.getBean(NotificationSender.class))
                            .isInstanceOf(EmailNotificationSender.class);
                });
    }

    @Test
    void telegramSenderSkippedWhenPropertyMissing() {
        runner.run(ctx -> assertThat(ctx).doesNotHaveBean("telegram"));
    }
}
