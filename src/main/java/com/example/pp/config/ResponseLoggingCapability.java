package com.example.pp.config;

import feign.Capability;
import feign.Client;
import feign.Response;
import lombok.extern.slf4j.Slf4j;

@Slf4j
public class ResponseLoggingCapability implements Capability {

    @Override
    public Client enrich(Client client) {
        return (request, options) -> {
            Response response = client.execute(request, options);
            log.info(">>> Feign Response: {} | {}", response.status(), request.url());
            return response;
        };
    }

}
