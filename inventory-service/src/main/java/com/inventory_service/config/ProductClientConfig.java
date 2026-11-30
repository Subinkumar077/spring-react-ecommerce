package com.inventory_service.config;

import com.inventory_service.client.ProductClient;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.support.RestClientAdapter;
import org.springframework.web.service.invoker.HttpServiceProxyFactory;

@Configuration
public class ProductClientConfig {
    @Bean
    public ProductClient productClient(@Value("${product.url}") String productUrl) {
        RestClient restClient = RestClient.builder().baseUrl(productUrl).build();
        return HttpServiceProxyFactory.builderFor(RestClientAdapter.create(restClient))
                .build().createClient(ProductClient.class);
    }
}
