package io.github.areeves.permitdesk.identity;

import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DepartmentService {

    private final DepartmentRepository departments;

    DepartmentService(DepartmentRepository departments) {
        this.departments = departments;
    }

    @Transactional(readOnly = true)
    public List<Department> all() {
        return departments.findAll(Sort.by("name"));
    }

    @Transactional(readOnly = true)
    public Optional<Department> findByCode(String code) {
        return departments.findByCode(code);
    }
}
