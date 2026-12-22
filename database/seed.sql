-- =====================================================================
-- FitTrack - PowerFit Fitness Center Seed Data (MySQL 8.0+)
-- NOTE: The Spring Boot DataSeeder also seeds this automatically when
--       the database is empty, including properly BCrypt-hashed logins.
-- =====================================================================

USE fittrack_db;

-- Membership Plans (5 standard PowerFit plans)
INSERT IGNORE INTO membership_plans (name, duration_days, price, description, active) VALUES
('Monthly', 30, 1000.00, 'Full gym floor & locker access for 30 days', TRUE),
('Quarterly', 90, 2500.00, 'Full gym access with basic fitness assessment for 90 days', TRUE),
('Half-Yearly', 180, 4500.00, 'Full access plus monthly body composition check for 180 days', TRUE),
('Yearly', 365, 8000.00, 'Best value annual membership with diet consultation', TRUE),
('Premium', 365, 12000.00, 'VIP annual access with priority trainer support, sauna & CrossFit zone', TRUE);

-- Trainers (8 trainers across all specializations)
INSERT IGNORE INTO trainers (name, email, phone, specialization, experience_years, salary, joining_date, availability, status) VALUES
('Arjun Nair', 'arjun.nair@powerfit.in', '9876540101', 'Weight Training', 7, 45000.00, '2022-03-10', 'Mon-Sat, 06:00 AM - 02:00 PM', 'ACTIVE'),
('Kiran Deshmukh', 'kiran.d@powerfit.in', '9876540102', 'Yoga', 6, 40000.00, '2022-06-15', 'Mon-Sat, 06:30 AM - 12:30 PM', 'ACTIVE'),
('Suresh Reddy', 'suresh.r@powerfit.in', '9876540103', 'Cardio', 5, 38000.00, '2023-01-20', 'Mon-Sat, 07:00 AM - 03:00 PM', 'ACTIVE'),
('Meera Krishnan', 'meera.k@powerfit.in', '9876540104', 'Strength Training', 8, 50000.00, '2021-11-05', 'Mon-Sat, 04:00 PM - 09:30 PM', 'ACTIVE'),
('Vikram Singh', 'vikram.s@powerfit.in', '9876540105', 'CrossFit', 6, 46000.00, '2023-04-01', 'Mon-Sat, 05:30 AM - 01:30 PM', 'ACTIVE'),
('Ananya Sharma', 'ananya.s@powerfit.in', '9876540106', 'Weight Loss Coaching', 4, 36000.00, '2024-02-12', 'Mon-Sat, 03:00 PM - 09:00 PM', 'ACTIVE'),
('Rohan Kulkarni', 'rohan.k@powerfit.in', '9876540107', 'Personal Training', 9, 55000.00, '2021-08-01', 'Mon-Sat, 06:00 AM - 02:00 PM', 'ACTIVE'),
('Neha Verma', 'neha.v@powerfit.in', '9876540108', 'Yoga', 3, 32000.00, '2025-01-10', 'Mon-Sat, 05:00 PM - 09:00 PM', 'ACTIVE');

-- Sample Members
INSERT IGNORE INTO members (full_name, email, phone, gender, date_of_birth, address, joining_date, height, weight, emergency_contact, status) VALUES
('Rahul Mehta', 'rahul.mehta@example.com', '9845011001', 'MALE', '1996-05-14', 'Indiranagar, Bengaluru', '2026-10-15', 176.0, 74.5, 'Amit Mehta - 9845011901', 'ACTIVE'),
('Priya Menon', 'priya.menon@example.com', '9845011002', 'FEMALE', '1998-09-22', 'Koramangala, Bengaluru', '2026-09-01', 163.0, 58.0, 'Sunita Menon - 9845011902', 'ACTIVE'),
('Ramesh Iyer', 'ramesh.iyer@example.com', '9845011003', 'MALE', '1991-02-10', 'Jayanagar, Bengaluru', '2026-08-12', 172.0, 82.0, 'Kavitha Iyer - 9845011903', 'ACTIVE'),
('Divya Rao', 'divya.rao@example.com', '9845011004', 'FEMALE', '1995-11-30', 'HSR Layout, Bengaluru', '2026-11-01', 165.0, 61.2, 'Prakash Rao - 9845011904', 'ACTIVE'),
('Karthik Raj', 'karthik.raj@example.com', '9845011005', 'MALE', '1993-07-08', 'Whitefield, Bengaluru', '2026-06-20', 180.0, 88.0, 'Lakshmi Raj - 9845011905', 'ACTIVE'),
('Sneha Patel', 'sneha.patel@example.com', '9845011006', 'FEMALE', '2000-01-19', 'BTM Layout, Bengaluru', '2026-12-01', 160.0, 54.5, 'Nilesh Patel - 9845011906', 'ACTIVE'),
('Aditya Joshi', 'aditya.joshi@example.com', '9845011007', 'MALE', '1989-04-25', 'Malleshwaram, Bengaluru', '2025-11-10', 178.0, 79.0, 'Meena Joshi - 9845011907', 'ACTIVE'),
('Pooja Gupta', 'pooja.gupta@example.com', '9845011008', 'FEMALE', '1997-08-12', 'Marathahalli, Bengaluru', '2026-11-25', 162.0, 63.0, 'Rajesh Gupta - 9845011908', 'ACTIVE');
