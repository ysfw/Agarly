package com.agarly.backend.repos;

import com.agarly.backend.models.ItemRequest;
import com.agarly.backend.models.User;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ItemRequestRepository extends JpaRepository<ItemRequest, Long> {

    @Override
    @EntityGraph(attributePaths = { "requester", "requester.profile", "offers" })
    List<ItemRequest> findAll();

    @EntityGraph(attributePaths = { "requester", "requester.profile", "offers" })
    List<ItemRequest> findByRequester(User requester);

    @EntityGraph(attributePaths = { "requester", "requester.profile", "offers" })
    List<ItemRequest> findByStatus(String status);

    long countByStatus(String status);
}
