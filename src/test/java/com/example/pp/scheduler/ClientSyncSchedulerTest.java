package com.example.pp.scheduler;

import com.example.pp.exception.ClientServiceUnavailableException;
import com.example.pp.service.ClientService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.boot.actuate.health.Health;
import org.springframework.boot.actuate.health.HealthComponent;
import org.springframework.boot.actuate.health.HealthEndpoint;
import org.springframework.boot.actuate.health.Status;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ClientSyncSchedulerTest {

    @Mock
    private ClientService clientService;

    @Mock
    private HealthEndpoint healthEndpoint;

    @InjectMocks
    private ClientSyncScheduler scheduler;

    private void mockHealth(Status status) {
        HealthComponent healthComponent = Health.status(status).build();
        when(healthEndpoint.health()).thenReturn(healthComponent);
    }

    @Test
    @DisplayName("Синхронизация запускается, когда в системе все нормально")
    void schedulingClientSync_shouldCallSync_whenSystemIsUp() {

        mockHealth(Status.UP);

        scheduler.schedulingClientSync();

        verify(clientService).syncAndSaveClients();

    }

    @Test
    @DisplayName("Синхронизация не запускается, когда в системе проблем либо с Kafka либо с БД")
    void schedulingClientSync_shouldSkipSync_whenSystemIsDown() {

        mockHealth(Status.DOWN);

        scheduler.schedulingClientSync();

        verifyNoInteractions(clientService);

    }

    @Test
    @DisplayName("Синхронизация не запускается, когда система OUT_OF_SERVICE")
    void schedulingClientSync_shouldSkipSync_whenSystemIsOutOfService() {

        mockHealth(Status.OUT_OF_SERVICE);

        scheduler.schedulingClientSync();

        verifyNoInteractions(clientService);

    }

    @Test
    @DisplayName("Исключение в syncAndSaveClients не пробрасывается наружу")
    void schedulingClientSync_shouldCatchException_whenSyncFails() {

        mockHealth(Status.UP);

        doThrow(new RuntimeException("Kafka недоступна"))
                .when(clientService).syncAndSaveClients();

        assertDoesNotThrow(() -> scheduler.schedulingClientSync());

        verify(clientService).syncAndSaveClients();

    }

    @Test
    @DisplayName("Исключение ClientServiceUnavailable не пробрасывается наружу")
    void schedulingClientSync_shouldCatchException_whenClientServiceUnavailable() {

        mockHealth(Status.UP);

        doThrow(new ClientServiceUnavailableException("Сервис недоступен"))
                .when(clientService).syncAndSaveClients();

        assertDoesNotThrow(() -> scheduler.schedulingClientSync());
    }
}
