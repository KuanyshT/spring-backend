package kz.kbtu.roombook.booking.infra.timetable;

import org.springframework.boot.http.client.ClientHttpRequestFactoryBuilder;
import org.springframework.boot.http.client.HttpClientSettings;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.support.RestClientAdapter;
import org.springframework.web.service.invoker.HttpServiceProxyFactory;

@Configuration
public class TimetableClientConfig {

    @Bean
    RestClient timetableRestClient(RestClient.Builder builder, TimetableProperties props) {
        var settings = HttpClientSettings.defaults()
                .withConnectTimeout(props.connectTimeout())
                .withReadTimeout(props.readTimeout());
        return builder.baseUrl(props.baseUrl())
                .requestFactory(ClientHttpRequestFactoryBuilder.jdk().build(settings))
                .defaultHeader("X-Client", "roombook")
                .build();
    }

    @Bean
    TimetableClient timetableClient(RestClient timetableRestClient) {
        var adapter = RestClientAdapter.create(timetableRestClient);
        return HttpServiceProxyFactory.builderFor(adapter).build().createClient(TimetableClient.class);
    }
}
