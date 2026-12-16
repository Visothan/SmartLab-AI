package com.smartlab.business.service;

import com.smartlab.business.dto.PagedResponse;
import com.smartlab.business.dto.UserProfileDtos.StudentDto;
import com.smartlab.business.dto.UserProfileDtos.StudentRequest;
import com.smartlab.business.entity.Department;
import com.smartlab.business.entity.Student;
import com.smartlab.business.entity.enums.RecordStatus;
import com.smartlab.business.exception.DuplicateResourceException;
import com.smartlab.business.exception.ResourceNotFoundException;
import com.smartlab.business.repository.DepartmentRepository;
import com.smartlab.business.repository.StudentRepository;
import com.smartlab.business.security.UserPrincipal;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class StudentService {

    private final StudentRepository studentRepository;
    private final DepartmentRepository departmentRepository;
    private final AuditLogService auditLogService;

    public StudentService(
            StudentRepository studentRepository,
            DepartmentRepository departmentRepository,
            AuditLogService auditLogService) {
        this.studentRepository = studentRepository;
        this.departmentRepository = departmentRepository;
        this.auditLogService = auditLogService;
    }

    @Transactional(readOnly = true)
    public PagedResponse<StudentDto> search(String deptCode, String search, Pageable pageable) {
        return PagedResponse.from(studentRepository.search(deptCode, search, pageable), this::toDto);
    }

    @Transactional(readOnly = true)
    public StudentDto getMyProfile(UserPrincipal user) {
        Student s = findByPrincipal(user);
        return toDto(s);
    }

    @Transactional
    public StudentDto updateMyProfile(UserPrincipal user, String phone, String section) {
        Student s = findByPrincipal(user);
        if (phone != null) s.setPhone(phone.trim());
        if (section != null) s.setSection(section.trim());
        Student saved = studentRepository.save(s);
        auditLogService.record(user, "UPDATE_STUDENT_PROFILE", "STUDENT", saved.getId(), "Student updated contact profile");
        return toDto(saved);
    }

    @Transactional
    public StudentDto create(StudentRequest request, UserPrincipal actor) {
        String email = request.email().trim().toLowerCase();
        String regNo = request.registerNumber().trim().toUpperCase();

        if (studentRepository.existsByEmailIgnoreCase(email)) {
            throw new DuplicateResourceException("Student email already exists: " + email);
        }
        if (studentRepository.existsByRegisterNumberIgnoreCase(regNo)) {
            throw new DuplicateResourceException("Register number already exists: " + regNo);
        }

        Department dept = departmentRepository.findById(request.departmentId())
                .orElseThrow(() -> new ResourceNotFoundException("Department not found: " + request.departmentId()));

        Student s = new Student();
        s.setUserId(request.userId());
        s.setDepartment(dept);
        s.setName(request.name().trim());
        s.setEmail(email);
        s.setRegisterNumber(regNo);
        s.setYearOfStudy(request.yearOfStudy());
        s.setSection(request.section());
        s.setPhone(request.phone());
        s.setStatus(request.status() != null ? request.status() : RecordStatus.ACTIVE);

        Student saved = studentRepository.save(s);
        auditLogService.record(actor, "CREATE_STUDENT", "STUDENT", saved.getId(), "Created student " + regNo);
        return toDto(saved);
    }

    @Transactional
    public StudentDto update(Long id, StudentRequest request, UserPrincipal actor) {
        Student s = findEntity(id);
        Department dept = departmentRepository.findById(request.departmentId())
                .orElseThrow(() -> new ResourceNotFoundException("Department not found: " + request.departmentId()));

        String email = request.email().trim().toLowerCase();
        if (!s.getEmail().equalsIgnoreCase(email) && studentRepository.existsByEmailIgnoreCase(email)) {
            throw new DuplicateResourceException("Student email already exists: " + email);
        }
        String regNo = request.registerNumber().trim().toUpperCase();
        if (!s.getRegisterNumber().equalsIgnoreCase(regNo) && studentRepository.existsByRegisterNumberIgnoreCase(regNo)) {
            throw new DuplicateResourceException("Register number already exists: " + regNo);
        }

        s.setDepartment(dept);
        s.setName(request.name().trim());
        s.setEmail(email);
        s.setRegisterNumber(regNo);
        s.setYearOfStudy(request.yearOfStudy());
        s.setSection(request.section());
        s.setPhone(request.phone());
        if (request.status() != null) {
            s.setStatus(request.status());
        }

        Student saved = studentRepository.save(s);
        auditLogService.record(actor, "UPDATE_STUDENT", "STUDENT", saved.getId(), "Updated student " + regNo);
        return toDto(saved);
    }

    @Transactional
    public StudentDto toggleStatus(Long id, UserPrincipal actor) {
        Student s = findEntity(id);
        s.setStatus(s.getStatus() == RecordStatus.ACTIVE ? RecordStatus.INACTIVE : RecordStatus.ACTIVE);
        Student saved = studentRepository.save(s);
        auditLogService.record(actor, "TOGGLE_STUDENT_STATUS", "STUDENT", saved.getId(), "Status -> " + saved.getStatus());
        return toDto(saved);
    }

    public Student findEntity(Long id) {
        return studentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Student not found: " + id));
    }

    public Student findByPrincipal(UserPrincipal user) {
        if (user.userId() != null) {
            var byUser = studentRepository.findByUserId(user.userId());
            if (byUser.isPresent()) {
                return byUser.get();
            }
        }
        return studentRepository.findByEmailIgnoreCase(user.email())
                .orElseThrow(() -> new ResourceNotFoundException("Student profile not found for " + user.email()));
    }

    public StudentDto toDto(Student s) {
        return new StudentDto(
                s.getId(),
                s.getUserId(),
                s.getDepartment().getId(),
                s.getDepartment().getCode(),
                s.getDepartment().getName(),
                s.getName(),
                s.getEmail(),
                s.getRegisterNumber(),
                s.getYearOfStudy(),
                s.getSection(),
                s.getPhone(),
                s.getStatus(),
                s.getCreatedAt(),
                s.getUpdatedAt()
        );
    }
}
