package com.example.pp.service;

import com.example.pp.dto.ClientInfo;
import com.example.pp.dto.SmsMessage;
import com.example.pp.mapper.ClientMapper;
import com.example.pp.model.Client;
import com.example.pp.provider.ClientExternalProvider;
import com.example.pp.repository.ClientRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ClientServiceTest {

    @Mock
    private ClientExternalProvider clientExternalProvider;

    @Mock
    private ClientRepository clientRepository;

    @Mock
    private ClientMapper clientMapper;

    @Mock
    private KafkaTemplate<String, Object> kafkaTemplate;

    @Mock
    private Clock clock;

    @InjectMocks
    private ClientService clientService;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(clientService, "topicSms", "messageSMS");
        ReflectionTestUtils.setField(clientService, "discountValue", 10);
    }

    @Test
    @DisplayName("getClientInfoById: Возвращает клиента, если он подходит под условие.")
    void getClientInfoById_shouldReturnClient_whenEligible() {

        ClientInfo clientEligible = buildClientInfo("89001234567", LocalDate.now().withDayOfMonth(5));

        when(clientExternalProvider.fetchClientById("123-ABC"))
                .thenReturn(Optional.of(clientEligible));

        Optional<ClientInfo> result = clientService.getClientInfoById("123-ABC");

        assertThat(result).isPresent();
        assertThat(result.orElseThrow().phone()).isEqualTo("89001234567");
    }

    @Test
    @DisplayName("getClientInfoById: Возвращает empty, если клиент не удовлетворяет условию (телефон не на 7)")
    void getClientInfoById_shouldReturnEmpty_whenPhoneNotEligible() {

        ClientInfo notPhoneEligible = buildClientInfo("89001234561", LocalDate.now().withDayOfMonth(5));

        when(clientExternalProvider.fetchClientById("123-ABC"))
                .thenReturn(Optional.of(notPhoneEligible));

        Optional<ClientInfo> result = clientService.getClientInfoById("123-ABC");

        assertThat(result).isEmpty();
    }

    @Test
    @DisplayName("getClientInfoById: Возвращает empty, если клиента день рождение не в этом месяце.")
    void getClientInfoById_shouldReturnEmpty_whenBirthdayNotCurrentMonth() {

        ClientInfo notMonthBirthDayEligible = buildClientInfo(
                "89001234567",
                LocalDate.now().minusMonths(1).withDayOfMonth(5)
        );

        when(clientExternalProvider.fetchClientById("123-ABC"))
                .thenReturn(Optional.of(notMonthBirthDayEligible));

        Optional<ClientInfo> result = clientService.getClientInfoById("123-ABC");

        assertThat(result).isEmpty();

    }

    @Test
    @DisplayName("getAllEligibleClients: Возвращает только тех клиентов, " +
            "которые удовлетворяют условию (день рождение в этом месяце и телефон оканчивается на 7 ).")
    void getAllEligibleClients_shouldReturnOnlyEligible() {

        ClientInfo eligible = buildClientInfo(
                "89001234567",
                LocalDate.now().withDayOfMonth(5)
        );

        ClientInfo wrongPhone = buildClientInfo("89001234561", LocalDate.now().withDayOfMonth(5));

        ClientInfo wrongMonth = buildClientInfo("89001234567", LocalDate.now().minusMonths(1));

        when(clientExternalProvider.fetchAllClients())
                .thenReturn(List.of(eligible, wrongPhone, wrongMonth));

        List<ClientInfo> result = clientService.getAllEligibleClients();

        assertThat(result).hasSize(1);
        assertThat(result.get(0).phone()).isEqualTo("89001234567");

    }

    @Test
    @DisplayName("getAllEligibleClients: Возвращает пустой список, если нет клиентов" +
            "удовлетворяющих условию")
    void getAllEligibleClients_shouldReturnEmpty_whenNoEligible() {

        when(clientExternalProvider.fetchAllClients())
                .thenReturn(List.of(buildClientInfo("89001234561", LocalDate.now().withDayOfMonth(5))));

        List<ClientInfo> result = clientService.getAllEligibleClients();

        assertThat(result).isEmpty();

    }

    @Test
    @DisplayName("syncAndSaveClients: Сохраняет новых клиентов которых нет в БД")
    void syncAndSaveClients_shouldSaveNewClients() {

        mockTime(10);

        ClientInfo eligible = buildClientInfo("89001234567", LocalDate.now().withDayOfMonth(5));
        Client entity = buildClientToEntity(eligible);

        when(clientExternalProvider.fetchAllClients()).thenReturn(List.of(eligible));
        when(clientRepository.findAllPhoneByNumberIn(any())).thenReturn(Collections.emptyList());
        when(clientMapper.toClientEntity(eligible)).thenReturn(entity);

        clientService.syncAndSaveClients();

        verify(clientRepository).saveAll(anyList());
        verify(clientRepository).flush();

    }

    @Test
    @DisplayName("Отправляет SMS в Kafka, если время до 19:00")
    void syncAndSaveClients_shouldSendSmsToKafka_whenBefore19() {

        mockTime(10);

        ClientInfo eligible = buildClientInfo("89001234567", LocalDate.now().withDayOfMonth(5));
        Client entity = buildClientToEntity(eligible);
        SmsMessage smsMessage = new SmsMessage("89001234567", "Иван Иванович, скидка 10%");

        when(clientExternalProvider.fetchAllClients()).thenReturn(List.of(eligible));
        when(clientRepository.findAllPhoneByNumberIn(any())).thenReturn(Collections.emptyList());
        when(clientMapper.toClientEntity(eligible)).thenReturn(entity);
        when(clientRepository.findByMessageSendFalse()).thenReturn(List.of(entity));
        when(clientMapper.toSmsMessage(entity, 10)).thenReturn(smsMessage);

        CompletableFuture<SendResult<String, Object>> future = new CompletableFuture<>();
        future.complete(mock(SendResult.class));
        when(kafkaTemplate.send(any(), any(), any())).thenReturn(future);

        clientService.syncAndSaveClients();

        verify(kafkaTemplate).send(
                eq("messageSMS"),
                eq("89001234567"),
                eq(smsMessage)
        );

        assertThat(entity.getMessageSend()).isTrue();
        verify(clientRepository).save(entity);
    }

    @Test
    @DisplayName("Не отправляется SMS а Kafka, если время после 19:00")
    void syncAndSaveClients_shouldNotSendSms_whenAfter19() {

        mockTime(20);

        ClientInfo eligible = buildClientInfo("89001234567", LocalDate.now().withDayOfMonth(5));
        Client entity = buildClientToEntity(eligible);

        when(clientExternalProvider.fetchAllClients()).thenReturn(List.of(eligible));
        when(clientRepository.findAllPhoneByNumberIn(any())).thenReturn(Collections.emptyList());
        when(clientMapper.toClientEntity(eligible)).thenReturn(entity);

        clientService.syncAndSaveClients();

        verifyNoInteractions(kafkaTemplate);
    }

    private ClientInfo buildClientInfo(String phone, LocalDate birthDay) {
        return new ClientInfo(
                "123-ABC",
                "Иван",
                "Иванович",
                "Петров",
                30L,
                birthDay,
                phone
        );
    }

    private void mockTime(int hour) {
        LocalDateTime dateTime = LocalDateTime.now().withHour(hour).withMinute(0);
        when(clock.instant()).thenReturn(dateTime.toInstant(ZoneOffset.UTC));
        when(clock.getZone()).thenReturn(ZoneOffset.UTC);
    }

    private Client buildClientToEntity(ClientInfo clientInfo) {
        Client client = new Client();
        client.setFullName(clientInfo.surname() + " " + clientInfo.name() + " " + clientInfo.middleName());
        client.setPhone(clientInfo.phone());
        client.setBirthDay(clientInfo.birthday());
        client.setMessageSend(false);
        return client;
    }

}
