package com.agarly.backend.services;

import com.agarly.backend.exceptions.ResourceNotFoundException;
import com.agarly.backend.models.ItemRequest;
import com.agarly.backend.models.User;
import com.agarly.backend.repos.ItemRequestRepository;
import com.agarly.backend.repos.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class ItemRequestService {

    private final ItemRequestRepository repository;
    private final UserRepository userRepository;

    public List<ItemRequest> getAllRequests() {
        return repository.findAll();
    }

    public List<ItemRequest> getRequestsByUserId(Long userId) {
        User user = requireUser(userId);
        return repository.findByRequester(user);
    }

    public ItemRequest createRequest(Long userId, ItemRequest request) {
        User user = requireUser(userId);
        request.setRequester(user);
        request.setStatus("PENDING");
        return repository.save(request);
    }

    public void deleteRequest(Long userId, Long requestId) {
        ItemRequest request = repository.findById(requestId)
                .orElseThrow(() -> new ResourceNotFoundException("Request not found"));
        if (request.getRequester() == null || !userId.equals(request.getRequester().getId())) {
            throw new AccessDeniedException("Only the requester can delete this request");
        }
        repository.delete(request);
    }

    public Optional<ItemRequest> getRequestById(Long id) {
        return repository.findById(id);
    }

    private User requireUser(Long userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
    }
}
