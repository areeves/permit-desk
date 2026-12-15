package io.github.areeves.permitdesk.review;

import org.springframework.data.jpa.repository.JpaRepository;

interface ReviewedDetailsRepository extends JpaRepository<ReviewedDetails, Long> {}
