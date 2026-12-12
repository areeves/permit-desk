package io.github.areeves.permitdesk.identity;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBooleanProperty;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** Creates the demo accounts, and keeps their password in step with configuration. */
@Component
@ConditionalOnBooleanProperty("app.demo-users.enabled")
class DemoUsers implements ApplicationRunner {

    private final UserRepository users;
    private final DepartmentRepository departments;
    private final PasswordEncoder encoder;
    private final DemoUsersProperties properties;

    DemoUsers(
            UserRepository users,
            DepartmentRepository departments,
            PasswordEncoder encoder,
            DemoUsersProperties properties) {
        this.users = users;
        this.departments = departments;
        this.encoder = encoder;
        this.properties = properties;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        ensure("applicant", "Demo Applicant", Role.APPLICANT, null);
        ensure("applicant2", "Second Demo Applicant", Role.APPLICANT, null);
        ensure("coordinator", "Demo Coordinator", Role.COORDINATOR, null);
        ensure("admin", "Demo Administrator", Role.ADMIN, null);
        for (Department department : departments.findAll()) {
            ensure(
                    department.getCode().toLowerCase(java.util.Locale.ROOT),
                    department.getName() + " Reviewer",
                    Role.REVIEWER,
                    department);
        }
    }

    private void ensure(String mailbox, String displayName, Role role, Department department) {
        String email = mailbox + "@example.com";
        users.findByEmailIgnoreCase(email)
                .ifPresentOrElse(
                        user -> {
                            if (!encoder.matches(properties.password(), user.getPasswordHash())) {
                                user.setPasswordHash(encoder.encode(properties.password()));
                            }
                        },
                        () ->
                                users.save(
                                        new User(
                                                email,
                                                displayName,
                                                encoder.encode(properties.password()),
                                                role,
                                                department)));
    }
}
