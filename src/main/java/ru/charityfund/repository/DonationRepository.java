package ru.charityfund.repository;

import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import ru.charityfund.model.Donation;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

public interface DonationRepository extends JpaRepository<Donation, Long> {
    @Override
    @EntityGraph(attributePaths = {"donor", "project"})
    Optional<Donation> findById(Long id);

    @EntityGraph(attributePaths = {"donor", "project"})
    @Query("""
            select d from Donation d
            where (:projectId is null or d.project.id = :projectId)
              and (:email = '' or lower(d.donor.email) = lower(:email))
              and (:query = '' or lower(d.method) like lower(concat('%', :query, '%'))
                   or lower(d.donor.fullName) like lower(concat('%', :query, '%')))
            """)
    List<Donation> search(
            @Param("query") String query,
            @Param("projectId") Long projectId,
            @Param("email") String email,
            Sort sort);

    @Query("select coalesce(sum(d.amount), 0) from Donation d")
    BigDecimal sumAmounts();

    @Query("select coalesce(sum(d.amount), 0) from Donation d where d.project.id = :projectId")
    BigDecimal sumAmountsForProject(@Param("projectId") Long projectId);
}
