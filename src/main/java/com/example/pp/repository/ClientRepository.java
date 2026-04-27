package com.example.pp.repository;

import com.example.pp.model.Client;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;

@Repository
public interface ClientRepository extends JpaRepository<Client, Long> {

    //--Находим клиетов которым не отпаравляли сообщения
    List<Client> findByMessageSendFalse();

    //проверить есть ли такой client по телефону
    boolean existsByPhone(String phone);

    //Отбираем только те записи, с номерами телефонов которые уже есть
    @Query("SELECT c FROM Client c WHERE c.phone IN :phones")
    List<Client> findAllPhoneByNumberIn(@Param("phones") Collection<String> phones);

}
