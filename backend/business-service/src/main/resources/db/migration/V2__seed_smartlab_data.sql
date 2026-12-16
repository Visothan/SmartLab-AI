-- Flyway V2: Development Seed Data for smartlab
-- Departments: CSE, IT, ECE, EEE, MECH

INSERT INTO departments (id, name, code, hod_name, description, status) VALUES
    (1, 'Computer Science and Engineering', 'CSE', 'Dr. S. Ramanujan', 'Core computing, AI, systems, and network infrastructure laboratories.', 'ACTIVE'),
    (2, 'Information Technology', 'IT', 'Dr. Alan Turing', 'Enterprise software, cloud computing, database engineering, and cybersecurity labs.', 'ACTIVE'),
    (3, 'Electronics and Communication Engineering', 'ECE', 'Dr. J. C. Bose', 'Embedded systems, VLSI design, DSP, and RF communication laboratories.', 'ACTIVE'),
    (4, 'Electrical and Electronics Engineering', 'EEE', 'Dr. Sunita Williams', 'Electrical machines, power electronics, measurements, and smart grid laboratories.', 'ACTIVE'),
    (5, 'Mechanical Engineering', 'MECH', 'Dr. Vikram Sarabhai', 'CAD/CAM, additive manufacturing, CNC machining, and thermal engineering labs.', 'ACTIVE')
ON DUPLICATE KEY UPDATE code = VALUES(code);

INSERT INTO laboratories (id, department_id, name, code, location, capacity, description, status) VALUES
    (1, 1, 'AI & Deep Learning Laboratory', 'CSE-LAB-01', 'Block A - Room 301', 40, 'GPU cluster and neural network training workstations.', 'ACTIVE'),
    (2, 1, 'Computer Networks & Operating Systems Lab', 'CSE-LAB-02', 'Block A - Room 302', 45, 'Linux kernel, network simulation, and server virtualization racks.', 'ACTIVE'),
    (3, 2, 'Database & Cloud Engineering Lab', 'IT-LAB-01', 'Block B - Room 204', 40, 'Distributed relational database servers and cloud orchestration nodes.', 'ACTIVE'),
    (4, 2, 'Object Oriented & Full Stack Lab', 'IT-LAB-02', 'Block B - Room 205', 35, 'Modern software engineering and microservice testing workstations.', 'ACTIVE'),
    (5, 3, 'Embedded Systems & IoT Lab', 'ECE-LAB-01', 'Block C - Room 105', 30, 'ARM Cortex, FPGA development boards, and signal analyzers.', 'ACTIVE'),
    (6, 4, 'Electrical Machines & Power Lab', 'EEE-LAB-01', 'Block D - Room 101', 30, 'AC/DC motor rigs, 3-phase alternators, and power quality analyzers.', 'ACTIVE'),
    (7, 4, 'Measurements & Instrumentation Lab', 'EEE-LAB-02', 'Block D - Room 102', 25, 'Digital storage oscilloscopes, Kelvin bridges, and calibration benches.', 'ACTIVE'),
    (8, 5, 'CAD/CAM & Additive Manufacturing Lab', 'MECH-LAB-01', 'Block E - Room 110', 25, 'Industrial 3D printers, CNC trainers, and robotic arms.', 'ACTIVE')
ON DUPLICATE KEY UPDATE code = VALUES(code);

INSERT INTO students (id, user_id, department_id, name, email, register_number, year_of_study, section, phone, status) VALUES
    (1, 201, 1, 'Arun Kumar', 'student@smartlab.com', '717824F301', 3, 'A', '+919876543201', 'ACTIVE'),
    (2, 202, 1, 'Karthikeyan S', 'student.cse2@kce.ac.in', '22CS105', 4, 'B', '+919876543202', 'ACTIVE'),
    (3, 203, 2, 'Priya Dharshini', 'student.it1@kce.ac.in', '717824F315', 3, 'A', '+919876543203', 'ACTIVE'),
    (4, 204, 3, 'Vignesh R', 'student.ece1@kce.ac.in', '717824E108', 3, 'A', '+919876543204', 'ACTIVE'),
    (5, 205, 4, 'Divya Bharathi', 'student.eee1@kce.ac.in', '717824EE04', 3, 'A', '+919876543205', 'ACTIVE'),
    (6, 206, 5, 'Surya Prakash', 'student.mech1@kce.ac.in', '717824M202', 3, 'A', '+919876543206', 'ACTIVE')
ON DUPLICATE KEY UPDATE email = VALUES(email);

INSERT INTO faculty (id, user_id, department_id, assigned_lab_id, name, email, employee_code, designation, phone, status) VALUES
    (1, 101, 1, 1, 'Dr. S. Ramanujan', 'faculty@smartlab.com', 'FAC-CSE-01', 'Professor & HOD', '+919842200101', 'ACTIVE'),
    (2, 102, 2, 3, 'Dr. Alan Turing', 'faculty.it@kce.ac.in', 'FAC-IT-01', 'Professor & HOD', '+919842200102', 'ACTIVE'),
    (3, 103, 3, 5, 'Dr. J. C. Bose', 'faculty.ece@kce.ac.in', 'FAC-ECE-01', 'Associate Professor', '+919842200103', 'ACTIVE'),
    (4, 104, 4, 6, 'Dr. Sunita Williams', 'faculty.eee@kce.ac.in', 'FAC-EEE-01', 'Professor & Lab In-Charge', '+919842200104', 'ACTIVE'),
    (5, 105, 5, 8, 'Dr. Vikram Sarabhai', 'faculty.mech@kce.ac.in', 'FAC-MECH-01', 'Professor & Lab In-Charge', '+919842200105', 'ACTIVE')
ON DUPLICATE KEY UPDATE email = VALUES(email);

INSERT INTO technicians (id, user_id, department_id, name, email, employee_code, specialization, phone, status) VALUES
    (1, NULL, 1, 'K. Ramanathan', 'tech.ramanathan@kce.ac.in', 'TECH-001', 'Servers, Networking & High-Voltage Rigs', '+919842200201', 'ACTIVE'),
    (2, NULL, 4, 'M. Selvakumar', 'tech.selvakumar@kce.ac.in', 'TECH-002', 'Oscilloscopes, Power Electronics & Motors', '+919842200202', 'ACTIVE'),
    (3, NULL, 5, 'R. Karthik', 'tech.karthik@kce.ac.in', 'TECH-003', 'CNC, 3D Printing & Mechanical Calibration', '+919842200203', 'ACTIVE')
ON DUPLICATE KEY UPDATE email = VALUES(email);

INSERT INTO equipment (id, lab_id, name, asset_code, serial_number, category, manufacturer, model_number, quantity, description, purchase_date, status) VALUES
    (1, 1, 'Dell PowerEdge Server #303', 'EQ-CSE-303', 'SN-PE-303-2024', 'Computing Server', 'Dell EMC', 'PowerEdge R750xa', 1, 'Dual-GPU enterprise compute server for deep learning and virtualization.', '2024-06-15', 'AVAILABLE'),
    (2, 2, 'Cisco Catalyst Core Switch & Server #304', 'EQ-CSE-304', 'SN-CS-304-2024', 'Networking', 'Cisco', 'Catalyst 9300', 2, 'Managed L3 switch and Linux testbed node.', '2024-07-01', 'AVAILABLE'),
    (3, 3, 'Oracle Database Server Machine', 'EQ-IT-201', 'SN-OR-201-2024', 'Database Server', 'Oracle', 'X9-2L', 1, 'Dedicated relational database engine for indexing and query profiling.', '2024-05-20', 'AVAILABLE'),
    (4, 4, 'Object Oriented Paradigm Workstation', 'EQ-IT-202', 'SN-WS-202-2024', 'Workstation', 'HP', 'Z4 G5', 4, 'High-memory workstation configured for microservices and compilers.', '2024-08-10', 'AVAILABLE'),
    (5, 5, 'Xilinx Artix-7 FPGA & Embedded Kit', 'EQ-ECE-101', 'SN-FP-101-2024', 'Embedded Workbench', 'Digilent', 'Nexys A7-100T', 5, 'FPGA prototyping platform with logic analyzer probe.', '2024-04-12', 'AVAILABLE'),
    (6, 6, 'AC Shunt Motor & DC Generator Set', 'EQ-EEE-100', 'SN-EM-100-2023', 'Electrical', 'Kirloskar', 'KCE-EM-5HP', 2, 'Industrial motor-generator testbed with digital torque meter.', '2023-11-18', 'AVAILABLE'),
    (7, 7, 'Digital Storage Oscilloscope Tektronix #100', 'EQ-EEE-101', 'SN-TK-100-2024', 'Measurement', 'Tektronix', 'TBS2000B', 4, '200 MHz 4-channel digital storage oscilloscope.', '2024-02-25', 'FAULTY'),
    (8, 8, 'Stratasys Industrial 3D Printer', 'EQ-MECH-100', 'SN-ST-100-2024', 'Additive Manufacturing', 'Stratasys', 'F170', 1, 'Dual-extrusion FDM rapid prototyping printer.', '2024-03-10', 'AVAILABLE')
ON DUPLICATE KEY UPDATE asset_code = VALUES(asset_code);

INSERT INTO bookings (id, student_id, equipment_id, booking_date, start_time, end_time, status, purpose, is_urgent, reviewed_by_faculty_id, qr_pass_code) VALUES
    (1, 1, 1, DATE_ADD(CURDATE(), INTERVAL 1 DAY), '10:00:00', '12:00:00', 'PENDING', 'Capstone neural network model training on GPU cluster', 1, NULL, 'SL-PASS-1001'),
    (2, 2, 2, CURDATE(), '09:00:00', '11:00:00', 'APPROVED', 'Network interface latency and VLAN routing benchmark', 0, 1, 'SL-PASS-1002'),
    (3, 3, 3, DATE_SUB(CURDATE(), INTERVAL 2 DAY), '14:00:00', '16:00:00', 'COMPLETED', 'B-Tree indexing and query execution plan analysis', 0, 2, 'SL-PASS-1003')
ON DUPLICATE KEY UPDATE qr_pass_code = VALUES(qr_pass_code);

INSERT INTO fault_reports (id, equipment_id, reported_by_user_id, reporter_name, reporter_role, description, severity, status) VALUES
    (1, 7, 205, 'Divya Bharathi', 'STUDENT', 'Power surge trip on Channel 2 BNC input during waveform capture', 'HIGH', 'REPORTED')
ON DUPLICATE KEY UPDATE id = VALUES(id);

INSERT INTO notifications (id, user_id, title, message, type, reference_id, is_read) VALUES
    (1, 101, 'New Urgent Booking Request', 'Arun Kumar requested Dell PowerEdge Server #303 for tomorrow 10:00 - 12:00.', 'BOOKING', 1, 0),
    (2, 1, 'High Severity Fault Reported', 'Digital Storage Oscilloscope Tektronix #100 reported FAULTY: Power surge trip on Channel 2.', 'FAULT', 1, 0),
    (3, 202, 'Booking Approved', 'Your booking for Cisco Catalyst Core Switch & Server #304 was approved by Dr. S. Ramanujan.', 'BOOKING', 2, 0)
ON DUPLICATE KEY UPDATE id = VALUES(id);

INSERT INTO system_settings (id, institution_name, operating_hours_start, operating_hours_end, max_booking_hours, email_alerts_enabled, sms_simulator_enabled) VALUES
    (1, 'Karpagam College of Engineering - SmartLab AI', '08:30', '18:00', 3, 1, 1)
ON DUPLICATE KEY UPDATE institution_name = VALUES(institution_name);
