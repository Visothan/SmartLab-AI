package com.smartlab.business.service;

import com.smartlab.business.dto.CsvDtos.CsvImportResultDto;
import com.smartlab.business.dto.CsvDtos.CsvRowError;
import com.smartlab.business.entity.*;
import com.smartlab.business.entity.enums.EquipmentStatus;
import com.smartlab.business.entity.enums.RecordStatus;
import com.smartlab.business.exception.BusinessRuleException;
import com.smartlab.business.repository.*;
import com.smartlab.business.security.UserPrincipal;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.*;
import java.util.regex.Pattern;

@Service
public class CsvImportExportService {

    private static final Pattern EMAIL_PATTERN = Pattern.compile("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$");

    private final DepartmentRepository departmentRepository;
    private final LaboratoryRepository laboratoryRepository;
    private final StudentRepository studentRepository;
    private final FacultyRepository facultyRepository;
    private final EquipmentRepository equipmentRepository;
    private final EquipmentService equipmentService;
    private final AuditLogService auditLogService;

    public CsvImportExportService(
            DepartmentRepository departmentRepository,
            LaboratoryRepository laboratoryRepository,
            StudentRepository studentRepository,
            FacultyRepository facultyRepository,
            EquipmentRepository equipmentRepository,
            EquipmentService equipmentService,
            AuditLogService auditLogService) {
        this.departmentRepository = departmentRepository;
        this.laboratoryRepository = laboratoryRepository;
        this.studentRepository = studentRepository;
        this.facultyRepository = facultyRepository;
        this.equipmentRepository = equipmentRepository;
        this.equipmentService = equipmentService;
        this.auditLogService = auditLogService;
    }

    public CsvImportResultDto importStudents(MultipartFile file, UserPrincipal actor) {
        List<List<String>> rows = readCsvRows(file);
        if (rows.isEmpty()) {
            throw new BusinessRuleException("CSV file is empty or missing header row");
        }
        Map<String, Integer> header = indexHeader(rows.get(0));
        requireColumns(header, "STUDENT", "name", "email", "registerNumber", "departmentCode");

        int total = 0;
        int success = 0;
        List<CsvRowError> errors = new ArrayList<>();

        for (int i = 1; i < rows.size(); i++) {
            List<String> row = rows.get(i);
            if (isBlankRow(row)) continue;
            total++;
            int rowNum = i + 1;
            String email = col(row, header, "email").toLowerCase(Locale.ROOT);
            String regNo = col(row, header, "registerNumber").toUpperCase(Locale.ROOT);
            String identifier = !email.isBlank() ? email : (!regNo.isBlank() ? regNo : "Row " + rowNum);

            try {
                String name = col(row, header, "name");
                String deptCode = col(row, header, "departmentCode").toUpperCase(Locale.ROOT);
                String yearStr = col(row, header, "yearOfStudy");
                String section = col(row, header, "section");
                String phone = col(row, header, "phone");

                if (name.isBlank()) throw new IllegalArgumentException("Student name is required");
                if (!EMAIL_PATTERN.matcher(email).matches()) throw new IllegalArgumentException("Invalid email format: " + email);
                if (regNo.isBlank()) throw new IllegalArgumentException("Register number is required");
                if (studentRepository.existsByEmailIgnoreCase(email)) {
                    throw new IllegalArgumentException("Duplicate email already exists: " + email);
                }
                if (studentRepository.existsByRegisterNumberIgnoreCase(regNo)) {
                    throw new IllegalArgumentException("Duplicate register number already exists: " + regNo);
                }

                Department dept = departmentRepository.findByCodeIgnoreCase(deptCode)
                        .orElseThrow(() -> new IllegalArgumentException("Unknown department code: " + deptCode));

                int year = 1;
                if (!yearStr.isBlank()) {
                    year = Integer.parseInt(yearStr);
                    if (year < 1 || year > 6) throw new IllegalArgumentException("yearOfStudy must be between 1 and 6");
                }

                Student s = new Student();
                s.setDepartment(dept);
                s.setName(name);
                s.setEmail(email);
                s.setRegisterNumber(regNo);
                s.setYearOfStudy(year);
                s.setSection(section.isBlank() ? null : section);
                s.setPhone(phone.isBlank() ? null : phone);
                s.setStatus(RecordStatus.ACTIVE);
                studentRepository.save(s);
                success++;
            } catch (Exception ex) {
                errors.add(new CsvRowError(rowNum, identifier, ex.getMessage()));
            }
        }

        auditLogService.record(actor, "IMPORT_STUDENTS_CSV", "STUDENT", null,
                "Imported " + success + "/" + total + " student rows");
        return new CsvImportResultDto("STUDENT", total, success, total - success, errors);
    }

    public CsvImportResultDto importFaculty(MultipartFile file, UserPrincipal actor) {
        List<List<String>> rows = readCsvRows(file);
        if (rows.isEmpty()) {
            throw new BusinessRuleException("CSV file is empty or missing header row");
        }
        Map<String, Integer> header = indexHeader(rows.get(0));
        requireColumns(header, "FACULTY", "name", "email", "employeeCode", "departmentCode", "designation");

        Map<String, Laboratory> labsByCode = new HashMap<>();
        laboratoryRepository.search(null, null, Pageable.unpaged()).getContent()
                .forEach(l -> labsByCode.put(l.getCode().toUpperCase(Locale.ROOT), l));

        int total = 0;
        int success = 0;
        List<CsvRowError> errors = new ArrayList<>();

        for (int i = 1; i < rows.size(); i++) {
            List<String> row = rows.get(i);
            if (isBlankRow(row)) continue;
            total++;
            int rowNum = i + 1;
            String email = col(row, header, "email").toLowerCase(Locale.ROOT);
            String empCode = col(row, header, "employeeCode").toUpperCase(Locale.ROOT);
            String identifier = !email.isBlank() ? email : (!empCode.isBlank() ? empCode : "Row " + rowNum);

            try {
                String name = col(row, header, "name");
                String deptCode = col(row, header, "departmentCode").toUpperCase(Locale.ROOT);
                String designation = col(row, header, "designation");
                String labCode = col(row, header, "assignedLabCode").toUpperCase(Locale.ROOT);
                String phone = col(row, header, "phone");

                if (name.isBlank()) throw new IllegalArgumentException("Faculty name is required");
                if (!EMAIL_PATTERN.matcher(email).matches()) throw new IllegalArgumentException("Invalid email format: " + email);
                if (empCode.isBlank()) throw new IllegalArgumentException("Employee code is required");
                if (designation.isBlank()) throw new IllegalArgumentException("Designation is required");
                if (facultyRepository.existsByEmailIgnoreCase(email)) {
                    throw new IllegalArgumentException("Duplicate email already exists: " + email);
                }
                if (facultyRepository.existsByEmployeeCodeIgnoreCase(empCode)) {
                    throw new IllegalArgumentException("Duplicate employee code already exists: " + empCode);
                }

                Department dept = departmentRepository.findByCodeIgnoreCase(deptCode)
                        .orElseThrow(() -> new IllegalArgumentException("Unknown department code: " + deptCode));

                Laboratory lab = null;
                if (!labCode.isBlank()) {
                    lab = labsByCode.get(labCode);
                    if (lab == null) throw new IllegalArgumentException("Unknown laboratory code: " + labCode);
                    if (!lab.getDepartment().getId().equals(dept.getId())) {
                        throw new IllegalArgumentException("Laboratory " + labCode + " does not belong to department " + deptCode);
                    }
                }

                Faculty f = new Faculty();
                f.setDepartment(dept);
                f.setAssignedLab(lab);
                f.setName(name);
                f.setEmail(email);
                f.setEmployeeCode(empCode);
                f.setDesignation(designation);
                f.setPhone(phone.isBlank() ? null : phone);
                f.setStatus(RecordStatus.ACTIVE);
                facultyRepository.save(f);
                success++;
            } catch (Exception ex) {
                errors.add(new CsvRowError(rowNum, identifier, ex.getMessage()));
            }
        }

        auditLogService.record(actor, "IMPORT_FACULTY_CSV", "FACULTY", null,
                "Imported " + success + "/" + total + " faculty rows");
        return new CsvImportResultDto("FACULTY", total, success, total - success, errors);
    }

    public CsvImportResultDto importEquipment(MultipartFile file, UserPrincipal actor) {
        List<List<String>> rows = readCsvRows(file);
        if (rows.isEmpty()) {
            throw new BusinessRuleException("CSV file is empty or missing header row");
        }
        Map<String, Integer> header = indexHeader(rows.get(0));
        requireColumns(header, "EQUIPMENT", "name", "category", "labCode");

        Map<String, Laboratory> labsByCode = new HashMap<>();
        laboratoryRepository.search(null, null, Pageable.unpaged()).getContent()
                .forEach(l -> labsByCode.put(l.getCode().toUpperCase(Locale.ROOT), l));

        int total = 0;
        int success = 0;
        List<CsvRowError> errors = new ArrayList<>();

        for (int i = 1; i < rows.size(); i++) {
            List<String> row = rows.get(i);
            if (isBlankRow(row)) continue;
            total++;
            int rowNum = i + 1;
            String name = col(row, header, "name");
            String assetCodeRaw = col(row, header, "assetCode").toUpperCase(Locale.ROOT);
            String identifier = !assetCodeRaw.isBlank() ? assetCodeRaw : (!name.isBlank() ? name : "Row " + rowNum);

            try {
                String category = col(row, header, "category");
                String labCode = col(row, header, "labCode").toUpperCase(Locale.ROOT);
                String manufacturer = col(row, header, "manufacturer");
                String modelNumber = col(row, header, "modelNumber");
                String serialNumber = col(row, header, "serialNumber");
                String location = col(row, header, "location");
                String quantityStr = col(row, header, "quantity");
                String purchaseDateStr = col(row, header, "purchaseDate");
                String warrantyDetails = col(row, header, "warrantyDetails");
                String warrantyExpiryStr = col(row, header, "warrantyExpiryDate");
                String statusStr = col(row, header, "status").toUpperCase(Locale.ROOT);

                if (name.isBlank()) throw new IllegalArgumentException("Equipment name is required");
                if (category.isBlank()) throw new IllegalArgumentException("Category is required");

                Laboratory lab = labsByCode.get(labCode);
                if (lab == null) throw new IllegalArgumentException("Unknown laboratory code: " + labCode);

                String assetCode = assetCodeRaw.isBlank()
                        ? equipmentService.generateUniqueAssetCode(lab.getDepartment().getCode())
                        : assetCodeRaw;
                if (equipmentRepository.existsByAssetCodeIgnoreCase(assetCode)) {
                    throw new IllegalArgumentException("Duplicate asset code already exists: " + assetCode);
                }
                if (!serialNumber.isBlank() && equipmentRepository.existsBySerialNumberIgnoreCase(serialNumber)) {
                    throw new IllegalArgumentException("Duplicate serial number already exists: " + serialNumber);
                }

                int quantity = 1;
                if (!quantityStr.isBlank()) {
                    quantity = Integer.parseInt(quantityStr);
                    if (quantity < 1) throw new IllegalArgumentException("Quantity must be at least 1");
                }

                LocalDate purchaseDate = purchaseDateStr.isBlank() ? null : LocalDate.parse(purchaseDateStr);
                LocalDate warrantyExpiry = warrantyExpiryStr.isBlank() ? null : LocalDate.parse(warrantyExpiryStr);
                EquipmentStatus status = statusStr.isBlank()
                        ? EquipmentStatus.AVAILABLE
                        : EquipmentStatus.valueOf(statusStr);

                Equipment eq = new Equipment();
                eq.setLaboratory(lab);
                eq.setName(name);
                eq.setAssetCode(assetCode);
                eq.setCategory(category);
                eq.setManufacturer(manufacturer.isBlank() ? null : manufacturer);
                eq.setModelNumber(modelNumber.isBlank() ? null : modelNumber);
                eq.setSerialNumber(serialNumber.isBlank() ? null : serialNumber);
                eq.setLocation(location.isBlank() ? lab.getLocation() : location);
                eq.setQuantity(quantity);
                eq.setPurchaseDate(purchaseDate);
                eq.setWarrantyDetails(warrantyDetails.isBlank() ? null : warrantyDetails);
                eq.setWarrantyExpiryDate(warrantyExpiry);
                eq.setStatus(status);
                equipmentRepository.save(eq);
                success++;
            } catch (Exception ex) {
                errors.add(new CsvRowError(rowNum, identifier, ex.getMessage()));
            }
        }

        auditLogService.record(actor, "IMPORT_EQUIPMENT_CSV", "EQUIPMENT", null,
                "Imported " + success + "/" + total + " equipment rows");
        return new CsvImportResultDto("EQUIPMENT", total, success, total - success, errors);
    }

    public String exportStudentsCsv(String deptCode) {
        StringBuilder sb = new StringBuilder("id,name,email,registerNumber,departmentCode,yearOfStudy,section,phone,status\n");
        studentRepository.search(deptCode, null, Pageable.unpaged()).getContent().forEach(s -> sb
                .append(s.getId()).append(',')
                .append(csvEscape(s.getName())).append(',')
                .append(csvEscape(s.getEmail())).append(',')
                .append(csvEscape(s.getRegisterNumber())).append(',')
                .append(csvEscape(s.getDepartment().getCode())).append(',')
                .append(s.getYearOfStudy()).append(',')
                .append(csvEscape(s.getSection())).append(',')
                .append(csvEscape(s.getPhone())).append(',')
                .append(s.getStatus()).append('\n'));
        return sb.toString();
    }

    public String exportFacultyCsv(Long departmentId) {
        StringBuilder sb = new StringBuilder("id,name,email,employeeCode,departmentCode,designation,assignedLabCode,phone,status\n");
        facultyRepository.search(departmentId, null, null, Pageable.unpaged()).getContent().forEach(f -> sb
                .append(f.getId()).append(',')
                .append(csvEscape(f.getName())).append(',')
                .append(csvEscape(f.getEmail())).append(',')
                .append(csvEscape(f.getEmployeeCode())).append(',')
                .append(csvEscape(f.getDepartment().getCode())).append(',')
                .append(csvEscape(f.getDesignation())).append(',')
                .append(csvEscape(f.getAssignedLab() != null ? f.getAssignedLab().getCode() : "")).append(',')
                .append(csvEscape(f.getPhone())).append(',')
                .append(f.getStatus()).append('\n'));
        return sb.toString();
    }

    public String exportEquipmentCsv(Long departmentId) {
        StringBuilder sb = new StringBuilder(
                "id,assetCode,name,category,departmentCode,labCode,location,manufacturer,modelNumber,serialNumber,quantity,purchaseDate,warrantyDetails,warrantyExpiryDate,status\n");
        equipmentRepository.search(departmentId, null, null, null, null, Pageable.unpaged()).getContent().forEach(e -> sb
                .append(e.getId()).append(',')
                .append(csvEscape(e.getAssetCode())).append(',')
                .append(csvEscape(e.getName())).append(',')
                .append(csvEscape(e.getCategory())).append(',')
                .append(csvEscape(e.getLaboratory().getDepartment().getCode())).append(',')
                .append(csvEscape(e.getLaboratory().getCode())).append(',')
                .append(csvEscape(e.getLocation() != null ? e.getLocation() : e.getLaboratory().getLocation())).append(',')
                .append(csvEscape(e.getManufacturer())).append(',')
                .append(csvEscape(e.getModelNumber())).append(',')
                .append(csvEscape(e.getSerialNumber())).append(',')
                .append(e.getQuantity()).append(',')
                .append(e.getPurchaseDate() != null ? e.getPurchaseDate() : "").append(',')
                .append(csvEscape(e.getWarrantyDetails())).append(',')
                .append(e.getWarrantyExpiryDate() != null ? e.getWarrantyExpiryDate() : "").append(',')
                .append(e.getStatus()).append('\n'));
        return sb.toString();
    }

    private List<List<String>> readCsvRows(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BusinessRuleException("Uploaded CSV file is empty");
        }
        List<List<String>> rows = new ArrayList<>();
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(file.getInputStream(), StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                if (line.trim().isEmpty()) continue;
                rows.add(parseCsvLine(line));
            }
        } catch (Exception ex) {
            throw new BusinessRuleException("Failed to read CSV file: " + ex.getMessage());
        }
        return rows;
    }

    private List<String> parseCsvLine(String line) {
        List<String> fields = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        boolean inQuotes = false;
        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (c == '"') {
                if (inQuotes && i + 1 < line.length() && line.charAt(i + 1) == '"') {
                    current.append('"');
                    i++;
                } else {
                    inQuotes = !inQuotes;
                }
            } else if (c == ',' && !inQuotes) {
                fields.add(current.toString().trim());
                current.setLength(0);
            } else {
                current.append(c);
            }
        }
        fields.add(current.toString().trim());
        return fields;
    }

    private Map<String, Integer> indexHeader(List<String> headerRow) {
        Map<String, Integer> index = new HashMap<>();
        for (int i = 0; i < headerRow.size(); i++) {
            String key = headerRow.get(i).replace("\uFEFF", "").trim().toLowerCase(Locale.ROOT);
            index.put(key, i);
        }
        return index;
    }

    private void requireColumns(Map<String, Integer> header, String entityType, String... requiredCols) {
        for (String req : requiredCols) {
            if (!header.containsKey(req.toLowerCase(Locale.ROOT))) {
                throw new BusinessRuleException(entityType + " CSV missing required column: " + req);
            }
        }
    }

    private String col(List<String> row, Map<String, Integer> header, String columnName) {
        Integer idx = header.get(columnName.toLowerCase(Locale.ROOT));
        if (idx == null || idx >= row.size()) return "";
        return row.get(idx).trim();
    }

    private boolean isBlankRow(List<String> row) {
        return row.stream().allMatch(String::isBlank);
    }

    private String csvEscape(String value) {
        if (value == null) return "";
        if (value.contains(",") || value.contains("\"") || value.contains("\n")) {
            return "\"" + value.replace("\"", "\"\"") + "\"";
        }
        return value;
    }
}
