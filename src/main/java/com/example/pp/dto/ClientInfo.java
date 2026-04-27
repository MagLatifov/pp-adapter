package com.example.pp.dto;

import java.time.LocalDate;

public record ClientInfo(
        String clientId,
        String name,
        String middleName,
        String surname,
        Long age,
        LocalDate birthday,
        String phone
) {
}
