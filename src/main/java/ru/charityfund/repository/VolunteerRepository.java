package ru.charityfund.repository;

import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import ru.charityfund.model.Volunteer;

import java.util.List;

public interface VolunteerRepository extends JpaRepository<Volunteer, Long> {
    @Query("""
            select v from Volunteer v
            where (:status = '' or lower(v.status) = lower(:status))
              and (:query = '' or lower(v.fullName) like lower(concat('%', :query, '%'))
                   or lower(v.skills) like lower(concat('%', :query, '%')))
            """)
    List<Volunteer> search(
            @Param("query") String query,
            @Param("status") String status,
            Sort sort);
}
