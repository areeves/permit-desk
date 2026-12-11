package io.github.areeves.permitdesk.identity;

import java.security.Principal;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/v1/auth/me")
class CurrentUserController {

    private final UserRepository users;

    CurrentUserController(UserRepository users) {
        this.users = users;
    }

    @GetMapping
    CurrentUser me(Principal principal) {
        User user =
                users.findByEmailIgnoreCase(principal.getName())
                        .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED));
        Department department = user.getDepartment();
        return new CurrentUser(
                user.getEmail(),
                user.getDisplayName(),
                user.getRole(),
                department == null ? null : department.getName());
    }

    record CurrentUser(String email, String displayName, Role role, String department) {}
}
