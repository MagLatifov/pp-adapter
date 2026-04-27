package com.example.pp.scheduler;

import com.example.pp.service.ClientService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.actuate.health.HealthEndpoint;
import org.springframework.boot.actuate.health.Status;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class ClientSyncScheduler {
    private final ClientService clientService;
    private final HealthEndpoint healthEndpoint;

    @Scheduled(cron = "${app.scheduling.sync-cron:0 0 * * * *}")
    public void schedulingClientSync() {
        log.info("Проверим состояния систем перед синхронизацией...");
        if (isHealthySystem()) {
            try {
                clientService.syncAndSaveClients();
                log.info("Синхронизация успешно завершена.");
            } catch (Exception e) {
                log.error("Ошибка во время выполнения синхронизации: {}", e.getMessage());
            }
        } else {
            log.warn("Пропуск цикла, так как база или Kafka недоступны.");
        }
    }

    private boolean isHealthySystem() {
        return healthEndpoint.health().getStatus().equals(Status.UP);
    }

}
