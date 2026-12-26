package com.agarly.backend.repos;

import com.agarly.backend.models.Enums.ItemCategory;
import com.agarly.backend.models.Item;
import com.agarly.backend.models.User;
import jakarta.validation.Valid;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ItemRepository extends JpaRepository<Item, Long>, JpaSpecificationExecutor<Item> {

    @Override
    @EntityGraph(attributePaths = { "imageUrls", "owner", "owner.profile", "borrower", "borrower.profile" })
    List<Item> findAll(Specification<Item> spec);

    @Override
    @EntityGraph(attributePaths = { "imageUrls", "owner", "owner.profile", "borrower", "borrower.profile" })
    Optional<Item> findById(Long id);

    @Valid
    @EntityGraph(attributePaths = { "imageUrls", "owner", "owner.profile", "borrower", "borrower.profile" })
    List<Item> findByCategory(ItemCategory category);

    @EntityGraph(attributePaths = { "imageUrls", "owner", "owner.profile", "borrower", "borrower.profile" })
    List<Item> findByOwner(User owner);

    @EntityGraph(attributePaths = { "imageUrls", "owner", "owner.profile", "borrower", "borrower.profile" })
    List<Item> findByBorrower(User borrower);

    @EntityGraph(attributePaths = { "imageUrls", "owner", "owner.profile", "borrower", "borrower.profile" })
    List<Item> findByOwnerAndStatus(User owner, com.agarly.backend.models.Enums.ItemStatus status);

    @EntityGraph(attributePaths = { "imageUrls", "owner", "owner.profile", "borrower", "borrower.profile" })
    List<Item> findByStatus(com.agarly.backend.models.Enums.ItemStatus status);

    @EntityGraph(attributePaths = { "imageUrls", "owner", "owner.profile", "borrower", "borrower.profile" })
    List<Item> findByStatusAndRentalStatus(com.agarly.backend.models.Enums.ItemStatus status,
            com.agarly.backend.models.Enums.ItemRentalStatus rentalStatus);

    Long countByOwner(User owner);

    Long countByBorrower(User borrower);

    Long countByOwnerId(Long ownerId);

    @Query("SELECT i.owner.id, COUNT(i) FROM Item i WHERE i.owner IS NOT NULL GROUP BY i.owner.id")
    List<Object[]> countItemsGroupedByOwnerId();
}
