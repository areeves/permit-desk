package io.github.areeves.permitdesk.review;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import java.util.List;

/** The departments the coordinator chose, by code. At least one. */
record RoutingRequest(@NotEmpty List<@NotBlank String> departments) {}
