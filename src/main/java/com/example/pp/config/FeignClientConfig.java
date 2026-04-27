package com.example.pp.config;

import com.example.pp.exception.ClientServiceUnavailableException;
import feign.Capability;
import feign.Logger;
import feign.Request;
import feign.RequestInterceptor;
import feign.codec.ErrorDecoder;
import jakarta.persistence.EntityNotFoundException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.concurrent.TimeUnit;

@Configuration
@Slf4j
public class FeignClientConfig {

    @Bean //таймауты
    public Request.Options requestOptions() {
        return new Request.Options(
                5000, TimeUnit.MILLISECONDS,
                10000, TimeUnit.MILLISECONDS,
                true
        );
    }

    @Bean //Логирование запросов и ответов
    public RequestInterceptor loggingRequestInterceptor() {
        return requestTemplate -> {
            log.info(
              ">>> Feign Request: {} | {}",
              requestTemplate.method(),
              requestTemplate.url());
        };
    }

    @Bean // Уровень логирования
    public Logger.Level feignLoggerLevel() {
        return Logger.Level.BASIC;
    }

    @Bean //Обработчик HTTP-ошибок
    public ErrorDecoder feignErrorDecoder() {
        return (methodKey, response) -> {

            int status = response.status();

            if (status >= 400 && status < 500) {
                log.warn("Внешний сервис ответил 4xx: {}", status);
                return new EntityNotFoundException("Клиент не найден (4xx)");
            }

            if (status >= 500) {
                log.error("Внешний сервис ответил 5xx: {}", status);
                return new ClientServiceUnavailableException("Внешний сервис временно недоступен (5xx)");
            }
            return new Exception("Неизвестная ошибка: " + status);
        };
    }

    @Bean
    public Capability responseLoggingCapability() {
        return new ResponseLoggingCapability();
    }

}
