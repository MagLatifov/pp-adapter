package com.example.pp.provider;

import com.example.pp.dto.ClientInfo;
import com.example.pp.utils.ClientUtils;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Collections;
import java.util.List;
import java.util.Optional;

@Slf4j
@Component
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class ClientExternalProvider {

    final ClientServiceFeignClient feignClient;

    public Optional<ClientInfo> fetchClientById(String clientId) {
        log.info("Запрос во внешнюю систему для получения клиента ID: {}", clientId);

        try {
            ClientInfo client = feignClient.getClientInfoById(clientId);
            return Optional.ofNullable(ClientUtils.enrichWithAge(client));
        } catch (Exception e) {
            log.error("Ошибка обращения в внешнему сервису: (ID - {}) | {}", clientId, e.getMessage());
            throw e;
        }
    }

    public List<ClientInfo> fetchAllClients() {

        log.info("Запрос во внешнюю систему, для получения списка клиентов.");

        try {

            List<ClientInfo> clients = feignClient.getAllClients();

            return clients == null ? Collections.emptyList()
                    : clients.stream().map(ClientUtils::enrichWithAge).toList();

        } catch (Exception e) {
            log.error("Ошибка при получении всех клиентов: {}", e.getMessage());
            throw e;
        }

    }

}
