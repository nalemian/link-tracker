package backend.academy.linktracker.bot.configuration;

import backend.academy.linktracker.bot.configuration.properties.TelegramProperties;
import backend.academy.linktracker.commons.configuration.properties.ReliabilityProperties;
import com.pengrad.telegrambot.TelegramBot;
import java.util.concurrent.TimeUnit;
import okhttp3.OkHttpClient;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class TelegramConfiguration {

    @Bean(destroyMethod = "removeGetUpdatesListener")
    public TelegramBot telegramBot(TelegramProperties properties, ReliabilityProperties reliabilityProperties) {
        var timeout = reliabilityProperties.http().timeout();
        var httpClient = new OkHttpClient.Builder()
                .connectTimeout(timeout.toMillis(), TimeUnit.MILLISECONDS)
                .readTimeout(timeout.toMillis(), TimeUnit.MILLISECONDS)
                .callTimeout(timeout.toMillis(), TimeUnit.MILLISECONDS)
                .build();

        var builder = new TelegramBot.Builder(properties.getToken())
                .apiUrl(properties.getUrl())
                .okHttpClient(httpClient)
                .updateListenerSleep(properties.getUpdateListenerSleep().toMillis());

        if (properties.isDebug()) {
            builder.debug();
        }

        return builder.build();
    }
}
