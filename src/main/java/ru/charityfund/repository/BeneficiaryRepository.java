package ru.charityfund.repository;

import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import ru.charityfund.model.Beneficiary;

import java.util.List;

public interface BeneficiaryRepository extends JpaRepository<Beneficiary, Long> {
    @Query("""
            select b from Beneficiary b
            where (:status = '' or lower(b.status) = lower(:status))
              and (:query = '' or lower(b.fullName) like lower(concat('%', :query, '%'))
                   or lower(b.category) like lower(concat('%', :query, '%')))
            """)
    List<Beneficiary> search(
            @Param("query") String query,
            @Param("status") String status,
            Sort sort);
}
