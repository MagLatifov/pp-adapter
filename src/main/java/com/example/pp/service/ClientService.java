package com.example.pp.service;

import com.example.pp.dto.ClientInfo;
import com.example.pp.dto.SmsMessage;
import com.example.pp.mapper.ClientMapper;
import com.example.pp.model.Client;
import com.example.pp.provider.ClientExternalProvider;
import com.example.pp.repository.ClientRepository;
import com.example.pp.utils.ClientUtils;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@Slf4j
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class ClientService {

    final ClientExternalProvider clientExternalProvider;
    final ClientRepository clientRepository;
    final ClientMapper clientMapper;
    final KafkaTemplate<String, Object> kafkaTemplate;
    final Clock clock;

    @Value("${spring.kafka.topic.messaging}")
    String topicSms;

    @Value("${app.discount}")
    int discountValue;

    @Transactional(readOnly = true)
    public Optional<ClientInfo> getClientInfoById(String clientId) {
        return clientExternalProvider.fetchClientById(clientId)
                .filter(ClientUtils::isEligible);
    }

    public List<ClientInfo> getAllEligibleClients() {
        List<ClientInfo> clientsInfo = clientExternalProvider.fetchAllClients();
        return clientsInfo.stream()
                .filter(ClientUtils::isEligible)
                .toList();
    }

    @Transactional
    public void syncAndSaveClients() {

       List<ClientInfo> incomingClients = getAllEligibleClients();
       if (incomingClients.isEmpty()) { return; }

        Set<String> existingPhones = getExistingKeys(incomingClients);

        List<Client> entitiesToSave = incomingClients.stream()
                .filter(info -> !existingPhones.contains(generateKey(info)))
                .map(info -> {
                    Client client = clientMapper.toClientEntity(info);
                    client.setMessageSend(false);
                    return client;
                })
                .toList();

        if (!entitiesToSave.isEmpty()) {
            try {
                clientRepository.saveAll(entitiesToSave);
                clientRepository.flush();
                log.info("Успешно созранено {} новых клинетов", entitiesToSave.size());
            } catch (DataIntegrityViolationException ex) {
                log.error("Ошибка: нарушена уникальность, при созранении клиентов. Возможно дубликаты.");
            }
        }

        if (LocalTime.now(clock).isAfter(LocalTime.of(19, 0))) {
            log.info("Время после 19:00. Рассылка отложена до следующего дня.");
            return;
        }

        List<Client> pendingClients = clientRepository.findByMessageSendFalse();
        if (!pendingClients.isEmpty()) {
            sendSmsNotification(entitiesToSave);
        }

    }

    private void sendSmsNotification(List<Client> clients) {
        for (Client client : clients) {
            SmsMessage messageSms = clientMapper.toSmsMessage(client, discountValue);
            kafkaTemplate.send(topicSms, client.getPhone(), messageSms)
                    .whenComplete((res, ex) -> {
                        if (ex == null) {
                            log.debug("Отправилась в Kafka: {}", client.getPhone());
                        } else {
                            log.error("Ошибка при отправке в Kafka для {}: {}", client.getPhone(), ex.getMessage());
                        }
                    });
            client.setMessageSend(true);
            clientRepository.save(client);
        }
    }

    private Set<String> getExistingKeys(List<ClientInfo> incoming) {
        List<String> phones = incoming.stream().map(ClientInfo::phone).toList();
        return clientRepository.findAllPhoneByNumberIn(phones).stream()
                .map(c -> (c.getFullName() + c.getPhone()).toLowerCase())
                .collect(Collectors.toSet());
    }

    private String generateKey(ClientInfo client) {
        String fullName = String.format("%s %s %s",
                client.surname(), client.name(), client.middleName()).trim();
        return (fullName + client.phone()).toLowerCase();
    }

}
