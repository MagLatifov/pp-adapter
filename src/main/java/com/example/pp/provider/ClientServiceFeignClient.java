package com.example.pp.provider;

import com.example.pp.config.FeignClientConfig;
import com.example.pp.constant.ApiConstant;
import com.example.pp.dto.ClientInfo;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import java.util.List;

@FeignClient(
        name = "client-service",
        url = "${clients.service.url}",
        configuration = FeignClientConfig.class
)
public interface ClientServiceFeignClient {

    @GetMapping(ApiConstant.API_INTERNAL_CLIENTS + ApiConstant.API_INTERNAL_CLIENT_ID)
    ClientInfo getClientInfoById(@PathVariable("clientId") String clientId);

    @GetMapping(ApiConstant.API_INTERNAL_CLIENTS)
    List<ClientInfo> getAllClients();

}
