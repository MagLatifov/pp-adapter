package com.example.pp.provider;

import com.example.pp.constant.ApiConstant;
import com.example.pp.dto.ClientInfo;
import com.example.pp.exception.ClientServiceUnavailableException;
import com.example.pp.exception.EntityNotFoundException;
import com.example.pp.utils.ClientUtils;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.Collections;
import java.util.List;
import java.util.Optional;

@Slf4j
@Component
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class ClientExternalProvider {

    final RestClient restServiceClient;

    public Optional<ClientInfo> fetchClientById(String clientId) {
        log.info("Запрос во внешнюю систему для получения клиента ID: {}", clientId);

        try {

            ClientInfo client = restServiceClient.get()
                    .uri(uriBuilder -> uriBuilder
                            .path(ApiConstant.API_INTERNAL_CLIENTS)
                            .path(ApiConstant.API_INTERNAL_CLIENT_ID)
                            .build(clientId))
                    .accept(MediaType.APPLICATION_JSON)
                    .retrieve()
                    .onStatus(
                            HttpStatusCode::is4xxClientError,
                            (req, res) -> {
                                log.warn("Внешний сервис ответил 404 для клиента ID: {}", clientId);
                                throw new EntityNotFoundException("Клиент  не найден (4xx)");
                            }
                    )
                    .onStatus(
                            HttpStatusCode::is5xxServerError,
                            (req, res) -> {
                                throw new ClientServiceUnavailableException("Внешний сервис временно недоступен (5xx)");
                            }
                    )
                    .body(ClientInfo.class);

            client = ClientUtils.enrichWithAge(client);

            return Optional.ofNullable(client);

        } catch (Exception e) {
            log.error("Ошибка обращения в внешнему сервису: (ID - {}) | {}", clientId, e.getMessage());
            throw e;
        }
    }

    public List<ClientInfo> fetchAllClients() {

        log.info("Запрос во внешнюю систему, для получения списка клиентов.");

        try {

            List<ClientInfo> clients = restServiceClient.get()
                    .uri(uriBuilder -> uriBuilder
                            .path(ApiConstant.API_INTERNAL_CLIENTS)
                            .build())
                    .accept(MediaType.APPLICATION_JSON)
                    .retrieve()
                    .onStatus(
                            HttpStatusCode::is5xxServerError,
                            (req, res) -> {
                                throw new ClientServiceUnavailableException("Внешний сервер недоступен (5xx).");
                            }
                    )
                    .body(new ParameterizedTypeReference<List<ClientInfo>>() {});
            return clients == null ? Collections.emptyList()
                        : clients.stream().map(ClientUtils::enrichWithAge).toList();

        } catch (Exception e) {
            log.error("Ошибка при получении всех клиентов: {}", e.getMessage());
            throw e;
        }

    }

}
