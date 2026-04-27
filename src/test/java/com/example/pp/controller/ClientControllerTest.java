package com.example.pp.controller;

import com.example.pp.constant.ApiConstant;
import com.example.pp.dto.ClientInfo;
import com.example.pp.exception.ClientServiceUnavailableException;
import com.example.pp.service.ClientService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = ClientController.class)
class ClientControllerTest {

    private static final String BASE_URL = ApiConstant.API_CLIENTS;

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private ClientService clientService;

    @Test
    @DisplayName("getProcessById: 200 — клиент найден")
    void getProcessById_shouldReturn200_whenClientFound() throws Exception {

        ClientInfo client = buildClientInfo("123-ABC");

        when(clientService.getClientInfoById("123-ABC"))
                .thenReturn(Optional.of(client));

        mockMvc.perform(get(BASE_URL + "/123-ABC"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.phone").value("89001234567"))
                .andExpect(jsonPath("$.name").value("Иван"));

    }

    @Test
    @DisplayName("getProcessById: 404 — клиент не найден")
    void getProcessById_shouldReturn404_whenClientNotFound() throws Exception {

        when(clientService.getClientInfoById("123-ABC"))
                .thenReturn(Optional.empty());

        mockMvc.perform(get(BASE_URL + "/123-ABC"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.error").value("Запись не найдена"));

    }

    @Test
    @DisplayName("getProcessById: 400 — неверный формат clientId")
    void getProcessById_shouldReturn400_whenInvalidFormat() throws Exception {

        mockMvc.perform(get(BASE_URL + "/ABC-DEF"))
                .andExpect(status().isBadRequest());

    }

    @Test
    @DisplayName("getAllProcesses: 200 — список клиентов")
    void getAllProcesses_shouldReturn200_whenClientsExist() throws Exception {

        when(clientService.getAllEligibleClients())
                .thenReturn(List.of(buildClientInfo("1-AA"), buildClientInfo("2-BB")));

        mockMvc.perform(get(BASE_URL))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2));

    }

    @Test
    @DisplayName("getAllProcesses: 204 — список пуст")
    void getAllProcesses_shouldReturn204_whenEmptyClients() throws Exception {

        when(clientService.getAllEligibleClients())
                .thenReturn(Collections.emptyList());

        mockMvc.perform(get(BASE_URL))
                .andExpect(status().isNoContent());

    }

    @Test
    @DisplayName("triggerSync: 200 — синхронизация запущена")
    void triggerSync_shouldReturn200() throws Exception {

        doNothing().when(clientService).syncAndSaveClients();

        mockMvc.perform(get(BASE_URL + "/sync"))  // "/api/v1/clients/sync"
                .andExpect(status().isOk())
                .andExpect(content().string("Синхронизация запущена, проверьте логи!"));

    }

    @Test
    @DisplayName("triggerSync: 503 — внешний сервис недоступен")
    void triggerSync_shouldReturn503_whenServiceUnavailable() throws Exception {

        doThrow(new ClientServiceUnavailableException("Сервис недоступен"))
                .when(clientService).syncAndSaveClients();

        mockMvc.perform(get(BASE_URL + "/sync"))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.status").value(503));

    }

    private ClientInfo buildClientInfo(String clientId) {
        return new ClientInfo(
                clientId,
                "Иван",
                "Иванович",
                "Петров",
                30L,
                LocalDate.now().withDayOfMonth(5),
                "89001234567"
        );
    }

}
