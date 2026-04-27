package com.example.pp.controller;

import com.example.pp.constant.ApiConstant;
import com.example.pp.dto.ClientInfo;
import com.example.pp.exception.EntityNotFoundException;
import com.example.pp.service.ClientService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping(ApiConstant.API_CLIENTS)
@RequiredArgsConstructor
@Validated
@Tag(
        name = "Управление клиентами",
        description = "API для ручного получения(просмотра) данных и синхрониазации"
)
public class ClientController {

    private final ClientService clientService;

    @Operation(
            summary = "Получить клиента по ID",
            description = "Позволяет получить детальную информацию о конкретном клиенте по его client ID"
    )
    @ApiResponses(
            value = {
                    @ApiResponse(
                            responseCode = "200",
                            description = "Клиент успешно найден"
                    ),
                    @ApiResponse(
                            responseCode = "404",
                            description = "Клинет с таким client ID не существует"
                    )
            }
    )
    @GetMapping(ApiConstant.API_CLIENT_ID)
    public ResponseEntity<ClientInfo> getProcessById(
            @Parameter(
                    description = "Значение Client ID, цифры и буквы могут быть как строчные, так и прописные (Например: 123-HBF или 334-bfv) ",
                    example = "123-HDS"
            )
            @PathVariable
            @NotBlank
            @Pattern(
                    regexp = "\\d+-[A-Za-z]+",
                    message = "client ID должен быть в формате <123-либо заглавные или строчные буквы>"
            )
            String clientId) {
        ClientInfo client = clientService.getClientInfoById(clientId)
                .orElseThrow( () ->
                        new EntityNotFoundException("Клиент с ID: " + clientId + " не найден или не соотвествует критериям."));
        return ResponseEntity.ok(client);
    }

    @Operation(
            summary = "Получение всех клиентов из БД",
            description = "Возвращает список всех клиентов из базы данных внешнего сервиса"
    )
    @GetMapping
    public ResponseEntity<List<ClientInfo>> getAllProcesses() {
        List<ClientInfo> clients = clientService.getAllEligibleClients();
        if (clients.isEmpty()) {
            return ResponseEntity.noContent().build();
        }
        return ResponseEntity.ok(clients);
    }

    @Operation(
            summary = "Запуск вручную синхронизации",
            description = "Запрашивает данные у внешнего сервиса, сохраняет новых клиенто и отправляет SMS (до 19:00)"
    )
    @GetMapping("/sync")
    public String triggerSync() {
        clientService.syncAndSaveClients();
        return "Синхронизация запущена, проверьте логи!";
    }

}
