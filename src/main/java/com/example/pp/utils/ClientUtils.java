package com.example.pp.utils;

import com.example.pp.dto.ClientInfo;
import com.example.pp.repository.ClientRepository;
import lombok.RequiredArgsConstructor;
import lombok.experimental.UtilityClass;
import lombok.extern.slf4j.Slf4j;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

@Slf4j
@UtilityClass
public class ClientUtils {

    public boolean isEligible(ClientInfo clientInfo) {
        if (clientInfo == null) { return false; }

        boolean phoneValid = isPhoneEndingWithSeven(clientInfo.phone());
        boolean birthDayValid = isBirthDayInCurrentMonth(clientInfo.birthday());

        if (!phoneValid || !birthDayValid) {
            log.debug("Клиент не прошел проверку: Client ID - {}", clientInfo.clientId());
        }

        return phoneValid && birthDayValid;
    }

    public Long calculateAgeFromBirthday(LocalDate birthday) {
        if (birthday == null) { return null; }
        return ChronoUnit.YEARS.between(birthday, LocalDate.now());
    }

    public ClientInfo enrichWithAge(ClientInfo client) {
        if (client == null || client.birthday() == null) return client;
        Long age = calculateAgeFromBirthday(client.birthday());
        return new ClientInfo(
                client.clientId(),
                client.name(),
                client.middleName(),
                client.surname(),
                age,
                client.birthday(),
                client.phone()
        );
    }

    private boolean isPhoneEndingWithSeven(String phone) {
        return phone != null && phone.endsWith("7");
    }

    private boolean isBirthDayInCurrentMonth(LocalDate birthDay) {
        return birthDay != null && birthDay.getMonth() == LocalDate.now().getMonth();
    }

}
