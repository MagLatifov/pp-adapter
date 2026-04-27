package com.example.pp.mapper;

import com.example.pp.dto.ClientInfo;
import com.example.pp.dto.SmsMessage;
import com.example.pp.model.Client;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import java.time.LocalDate;
import java.util.List;

@Mapper(componentModel = "spring")
public interface ClientMapper {

    //Преобразуем из DTO в Entity
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "messageSend", constant = "false")
    @Mapping(target = "birthDay", source = "birthday")
    @Mapping(target = "fullName", expression = "java(concatFullName(clientInfo))")
    Client toClientEntity(ClientInfo clientInfo);

    //из Entity в DTO
    @Mapping(target = "clientId", expression = "java(String.valueOf(client.getId()))")
    @Mapping(target = "surname", expression = "java(splitFullName(client, 0))")
    @Mapping(target = "name", expression = "java(splitFullName(client, 1))")
    @Mapping(target = "middleName", expression = "java(splitFullName(client, 2))")
    @Mapping(target = "age", expression = "java(calculateAgeClient(client.getBirthDay()))")
    @Mapping(target = "birthday", source = "birthDay")
    @Mapping(target = "phone", source = "phone")
    ClientInfo toClientInfo(Client client);

    //Список ClientInfo из список Client
    List<ClientInfo> toClientInfoList(List<Client> clients);

    @Mapping(target = "phone", source = "entity.phone")
    @Mapping(target = "message", expression = "java(buildSmsText(entity, discount))")
    SmsMessage toSmsMessage(Client entity, int discount);

    //делаем Ф.И.О с помощью соединения строк из Dto ClientInfo
    default String concatFullName(ClientInfo clientInfo) {
        return String.format("%s %s %s", clientInfo.surname(), clientInfo.name(), clientInfo.middleName()).trim();
    }

    //функция возвращает каждую часть Ф.И.О из поля полного имени fullName dTO
    // принимает саму строку Entity и индекс
    default String splitFullName(Client client, int index) {
        if (client.getFullName() == null) return null;
        String[] parts = client.getFullName().split("\\s+");
        return (parts.length > index) ? parts[index] : "";
    }

    //Расчитываем возраст, так как есть поле age в ClientInfo
    default Long calculateAgeClient(LocalDate birthday) {
        if (birthday == null) return 0L;
        return (long) java.time.Period.between(birthday, LocalDate.now()).getYears();
    }

    //Формируем текст сообщения ддял отправки в Kafka
    default String buildSmsText(Client entity, int discount) {
        if (entity.getFullName() == null || entity.getFullName().isBlank())
            return "Уважаемый клиент, для Вас действует скидка " + discount;

        String[] parts = entity.getFullName().trim().split("\\s+");
        String firstName = (parts.length > 1) ? parts[1] : "";
        String lastName = (parts.length > 2) ? parts[2] : "";

        String greeting = (firstName + " " + lastName).trim();

        if (greeting.isEmpty()) {
            greeting = "Клиент";
        }

        return String.format("%s, в этом месяце для Вас действует скидка %s",
                greeting, discount).trim();
    }

}
