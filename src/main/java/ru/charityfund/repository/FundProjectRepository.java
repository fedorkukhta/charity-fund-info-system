package ru.charityfund.repository;

import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import ru.charityfund.model.FundProject;

import java.util.List;
import java.util.Optional;

public interface FundProjectRepository extends JpaRepository<FundProject, Long> {
    @Override
    @EntityGraph(attributePaths = {"beneficiary", "volunteers"})
    Optional<FundProject> findById(Long id);

    @EntityGraph(attributePaths = {"beneficiary"})
    @Query("""
            select p from FundProject p
            where (:status = '' or lower(p.status) = lower(:status))
              and (:query = '' or lower(p.name) like lower(concat('%', :query, '%'))
                   or lower(p.description) like lower(concat('%', :query, '%')))
            """)
    List<FundProject> search(
            @Param("query") String query,
            @Param("status") String status,
            Sort sort);
    long countByStatusIgnoreCase(String status);
}
