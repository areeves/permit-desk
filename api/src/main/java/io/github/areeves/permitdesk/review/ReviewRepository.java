package io.github.areeves.permitdesk.review;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

interface ReviewRepository extends JpaRepository<Review, Long> {

    List<Review> findByApplicationIdOrderByIdAsc(long applicationId);

    List<Review> findByDepartmentCodeAndStatus(String departmentCode, ReviewStatus status);

    Optional<Review> findByApplicationIdAndDepartmentCode(
            long applicationId, String departmentCode);
}
