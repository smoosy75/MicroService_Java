package com.example.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestTemplate;

/**
 * RestTemplate partagé pour les appels sortants vers les autres microservices
 * (ProfilService, DetectionService, webhook serveur de jeu).
 *
 * Sans timeouts explicites, un appel sortant qui reste ouvert (service en panne,
 * réseau lent) bloque indéfiniment le thread appelant. On configure donc des
 * délais courts pour échouer vite plutôt que de bloquer les threads Tomcat.
 */
@Configuration
public class RestTemplateConfig {

    @Bean
    public RestTemplate restTemplate() {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(2000);
        factory.setReadTimeout(3000);
        return new RestTemplate(factory);
    }
}
