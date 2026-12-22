package com.fittrack.config;

import com.fittrack.entity.*;
import com.fittrack.repository.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

@Component
public class DataSeeder implements CommandLineRunner {

    private final boolean seedEnabled;
    private final UserAccountRepository userRepo;
    private final MembershipPlanRepository planRepo;
    private final TrainerRepository trainerRepo;
    private final MemberRepository memberRepo;
    private final MembershipRepository membershipRepo;
    private final TrainerAssignmentRepository assignmentRepo;
    private final AttendanceRepository attendanceRepo;
    private final PaymentRepository paymentRepo;
    private final WorkoutPlanRepository workoutRepo;
    private final PasswordEncoder passwordEncoder;

    public DataSeeder(
            @Value("${fittrack.seed.enabled:true}") boolean seedEnabled,
            UserAccountRepository userRepo,
            MembershipPlanRepository planRepo,
            TrainerRepository trainerRepo,
            MemberRepository memberRepo,
            MembershipRepository membershipRepo,
            TrainerAssignmentRepository assignmentRepo,
            AttendanceRepository attendanceRepo,
            PaymentRepository paymentRepo,
            WorkoutPlanRepository workoutRepo,
            PasswordEncoder passwordEncoder) {
        this.seedEnabled = seedEnabled;
        this.userRepo = userRepo;
        this.planRepo = planRepo;
        this.trainerRepo = trainerRepo;
        this.memberRepo = memberRepo;
        this.membershipRepo = membershipRepo;
        this.assignmentRepo = assignmentRepo;
        this.attendanceRepo = attendanceRepo;
        this.paymentRepo = paymentRepo;
        this.workoutRepo = workoutRepo;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (!seedEnabled || userRepo.count() > 0) {
            return;
        }

        LocalDate today = LocalDate.now();

        // 1. Seed 5 Membership Plans
        MembershipPlan monthly = savePlan("Monthly", 30, "1000.00", "Full gym floor & locker access for 30 days");
        MembershipPlan quarterly = savePlan("Quarterly", 90, "2500.00", "Gym access + basic fitness assessment for 90 days");
        MembershipPlan halfYearly = savePlan("Half-Yearly", 180, "4500.00", "Full access + monthly body composition check");
        MembershipPlan yearly = savePlan("Yearly", 365, "8000.00", "Best value annual membership with diet consultation");
        MembershipPlan premium = savePlan("Premium", 365, "12000.00", "VIP annual access: CrossFit zone, sauna & priority PT");

        // 2. Seed 8 Trainers
        Trainer arjun = saveTrainer("Arjun Nair", "arjun@powerfit.in", "9876540101", "Weight Training", 7, "45000", "Mon-Sat, 06:00 AM - 02:00 PM");
        Trainer kiran = saveTrainer("Kiran Deshmukh", "kiran@powerfit.in", "9876540102", "Yoga", 6, "40000", "Mon-Sat, 06:30 AM - 12:30 PM");
        Trainer suresh = saveTrainer("Suresh Reddy", "suresh@powerfit.in", "9876540103", "Cardio", 5, "38000", "Mon-Sat, 07:00 AM - 03:00 PM");
        Trainer meera = saveTrainer("Meera Krishnan", "meera@powerfit.in", "9876540104", "Strength Training", 8, "50000", "Mon-Sat, 04:00 PM - 09:30 PM");
        Trainer vikram = saveTrainer("Vikram Singh", "vikram@powerfit.in", "9876540105", "CrossFit", 6, "46000", "Mon-Sat, 05:30 AM - 01:30 PM");
        Trainer ananya = saveTrainer("Ananya Sharma", "ananya@powerfit.in", "9876540106", "Weight Loss Coaching", 4, "36000", "Mon-Sat, 03:00 PM - 09:00 PM");
        Trainer rohan = saveTrainer("Rohan Kulkarni", "rohan@powerfit.in", "9876540107", "Personal Training", 9, "55000", "Mon-Sat, 06:00 AM - 02:00 PM");
        saveTrainer("Neha Verma", "neha@powerfit.in", "9876540108", "Yoga", 3, "32000", "Mon-Sat, 05:00 PM - 09:00 PM");

        // 3. Seed 18 Realistic Members
        Member rahul = saveMember("Rahul Mehta", "rahul@powerfit.in", "9845011001", "MALE", LocalDate.of(1996, 5, 14), "Indiranagar, Bengaluru", today.minusDays(65), 176.0, 74.5, "Amit Mehta - 9845011901");
        Member priya = saveMember("Priya Menon", "priya@powerfit.in", "9845011002", "FEMALE", LocalDate.of(1998, 9, 22), "Koramangala, Bengaluru", today.minusDays(95), 163.0, 58.0, "Sunita Menon - 9845011902");
        Member ramesh = saveMember("Ramesh Iyer", "ramesh@powerfit.in", "9845011003", "MALE", LocalDate.of(1991, 2, 10), "Jayanagar, Bengaluru", today.minusDays(140), 172.0, 82.0, "Kavitha Iyer - 9845011903");
        Member divya = saveMember("Divya Rao", "divya@powerfit.in", "9845011004", "FEMALE", LocalDate.of(1995, 11, 30), "HSR Layout, Bengaluru", today.minusDays(50), 165.0, 61.2, "Prakash Rao - 9845011904");
        Member karthik = saveMember("Karthik Raj", "karthik@powerfit.in", "9845011005", "MALE", LocalDate.of(1993, 7, 8), "Whitefield, Bengaluru", today.minusDays(180), 180.0, 88.0, "Lakshmi Raj - 9845011905");
        Member sneha = saveMember("Sneha Patel", "sneha@powerfit.in", "9845011006", "FEMALE", LocalDate.of(2000, 1, 19), "BTM Layout, Bengaluru", today.minusDays(22), 160.0, 54.5, "Nilesh Patel - 9845011906");
        Member aditya = saveMember("Aditya Joshi", "aditya@powerfit.in", "9845011007", "MALE", LocalDate.of(1989, 4, 25), "Malleshwaram, Bengaluru", today.minusDays(120), 178.0, 79.0, "Meena Joshi - 9845011907");
        Member pooja = saveMember("Pooja Gupta", "pooja@powerfit.in", "9845011008", "FEMALE", LocalDate.of(1997, 8, 12), "Marathahalli, Bengaluru", today.minusDays(45), 162.0, 63.0, "Rajesh Gupta - 9845011908");
        Member siddharth = saveMember("Siddharth Verma", "siddharth@example.com", "9845011009", "MALE", LocalDate.of(1994, 3, 18), "JP Nagar, Bengaluru", today.minusDays(15), 175.0, 76.0, "Anil Verma - 9845011909");
        Member kavya = saveMember("Kavya Bhat", "kavya@example.com", "9845011010", "FEMALE", LocalDate.of(1999, 12, 5), "Banashankari, Bengaluru", today.minusDays(8), 166.0, 59.5, "Usha Bhat - 9845011910");
        Member manoj = saveMember("Manoj Kumar", "manoj@example.com", "9845011011", "MALE", LocalDate.of(1990, 6, 3), "Electronic City, Bengaluru", today.minusDays(175), 182.0, 91.0, "Ravi Kumar - 9845011911");
        Member nisha = saveMember("Nisha Kapoor", "nisha@example.com", "9845011012", "FEMALE", LocalDate.of(1992, 10, 27), "Bellandur, Bengaluru", today.minusDays(5), 158.0, 55.0, "Deepak Kapoor - 9845011912");
        Member tarun = saveMember("Tarun Shetty", "tarun@example.com", "9845011013", "MALE", LocalDate.of(1995, 1, 14), "Sadashivanagar, Bengaluru", today.minusDays(200), 179.0, 81.5, "Suresh Shetty - 9845011913");
        Member aishwarya = saveMember("Aishwarya Nair", "aishwarya@example.com", "9845011014", "FEMALE", LocalDate.of(1997, 4, 9), "Hebbal, Bengaluru", today.minusDays(11), 164.0, 57.0, "Mohan Nair - 9845011914");
        Member varun = saveMember("Varun Khanna", "varun@example.com", "9845011015", "MALE", LocalDate.of(1988, 9, 15), "Rajajinagar, Bengaluru", today.minusDays(3), 174.0, 77.5, "Ritu Khanna - 9845011915");
        Member shruti = saveMember("Shruti Hegde", "shruti@example.com", "9845011016", "FEMALE", LocalDate.of(1996, 7, 21), "Yelahanka, Bengaluru", today.minusDays(70), 161.0, 60.0, "Harish Hegde - 9845011916");

        // 4. Seed Memberships (mix of active, partial payments, expired, and renewed history!)
        // Historical expired membership for Rahul + current active renewal
        Membership rahulOld = saveMembership(rahul, monthly, today.minusDays(65), monthly.getPrice(), MembershipStatus.EXPIRED);
        savePayment(rahul, rahulOld, monthly.getPrice(), today.minusDays(65), PaymentMethod.UPI, "UPI-RH-001", "RCP-SEED-001");
        Membership rahulNow = saveMembership(rahul, quarterly, today.minusDays(12), quarterly.getPrice(), MembershipStatus.ACTIVE);
        savePayment(rahul, rahulNow, quarterly.getPrice(), today.minusDays(12), PaymentMethod.UPI, "UPI-RH-002", "RCP-SEED-002");

        Membership priyaMs = saveMembership(priya, premium, today.minusDays(95), premium.getPrice(), MembershipStatus.ACTIVE);
        savePayment(priya, priyaMs, new BigDecimal("8000.00"), today.minusDays(95), PaymentMethod.CREDIT_CARD, "CC-PR-001", "RCP-SEED-003");
        // Partial payment -> ₹4,000 balance remaining!
        priyaMs.setPaidAmount(new BigDecimal("8000.00"));
        priyaMs.setBalanceAmount(new BigDecimal("4000.00"));
        priyaMs.setPaymentStatus(MembershipPaymentStatus.PARTIAL);
        membershipRepo.save(priyaMs);

        Membership rameshMs = saveMembership(ramesh, yearly, today.minusDays(140), yearly.getPrice(), MembershipStatus.ACTIVE);
        savePayment(ramesh, rameshMs, yearly.getPrice(), today.minusDays(140), PaymentMethod.BANK_TRANSFER, "NEFT-RM-001", "RCP-SEED-004");

        Membership divyaMs = saveMembership(divya, halfYearly, today.minusDays(50), halfYearly.getPrice(), MembershipStatus.ACTIVE);
        savePayment(divya, divyaMs, halfYearly.getPrice(), today.minusDays(50), PaymentMethod.DEBIT_CARD, "DC-DV-001", "RCP-SEED-005");

        Membership karthikMs = saveMembership(karthik, yearly, today.minusDays(120), yearly.getPrice(), MembershipStatus.ACTIVE);
        savePayment(karthik, karthikMs, new BigDecimal("5000.00"), today.minusDays(120), PaymentMethod.CASH, "CASH-KR-001", "RCP-SEED-006");
        karthikMs.setPaidAmount(new BigDecimal("5000.00"));
        karthikMs.setBalanceAmount(new BigDecimal("3000.00"));
        karthikMs.setPaymentStatus(MembershipPaymentStatus.PARTIAL);
        membershipRepo.save(karthikMs);

        // Expiring soon (in 4 days)
        Membership snehaMs = saveMembership(sneha, monthly, today.minusDays(25), monthly.getPrice(), MembershipStatus.ACTIVE);
        savePayment(sneha, snehaMs, monthly.getPrice(), today.minusDays(25), PaymentMethod.UPI, "UPI-SN-001", "RCP-SEED-007");

        // Expired memberships
        Membership adityaMs = saveMembership(aditya, quarterly, today.minusDays(120), quarterly.getPrice(), MembershipStatus.EXPIRED);
        savePayment(aditya, adityaMs, quarterly.getPrice(), today.minusDays(120), PaymentMethod.CASH, "CASH-AD-001", "RCP-SEED-008");

        Membership manojMs = saveMembership(manoj, monthly, today.minusDays(60), monthly.getPrice(), MembershipStatus.EXPIRED);
        savePayment(manoj, manojMs, monthly.getPrice(), today.minusDays(60), PaymentMethod.DEBIT_CARD, "DC-MN-001", "RCP-SEED-009");

        // Current-month paid memberships
        Membership poojaMs = saveMembership(pooja, quarterly, today.minusDays(10), quarterly.getPrice(), MembershipStatus.ACTIVE);
        savePayment(pooja, poojaMs, quarterly.getPrice(), today.minusDays(10), PaymentMethod.UPI, "UPI-PJ-001", "RCP-SEED-010");

        Membership sidMs = saveMembership(siddharth, premium, today.minusDays(15), premium.getPrice(), MembershipStatus.ACTIVE);
        savePayment(sidMs.getMember(), sidMs, premium.getPrice(), today.minusDays(15), PaymentMethod.CREDIT_CARD, "CC-SD-001", "RCP-SEED-011");

        Membership kavyaMs = saveMembership(kavya, halfYearly, today.minusDays(8), halfYearly.getPrice(), MembershipStatus.ACTIVE);
        savePayment(kavya, kavyaMs, halfYearly.getPrice(), today.minusDays(8), PaymentMethod.UPI, "UPI-KV-001", "RCP-SEED-012");

        Membership nishaMs = saveMembership(nisha, yearly, today.minusDays(5), yearly.getPrice(), MembershipStatus.ACTIVE);
        savePayment(nisha, nishaMs, new BigDecimal("4000.00"), today.minusDays(5), PaymentMethod.BANK_TRANSFER, "NEFT-NS-001", "RCP-SEED-013");
        nishaMs.setPaidAmount(new BigDecimal("4000.00"));
        nishaMs.setBalanceAmount(new BigDecimal("4000.00"));
        nishaMs.setPaymentStatus(MembershipPaymentStatus.PARTIAL);
        membershipRepo.save(nishaMs);

        Membership tarunMs = saveMembership(tarun, yearly, today.minusDays(160), yearly.getPrice(), MembershipStatus.ACTIVE);
        savePayment(tarun, tarunMs, yearly.getPrice(), today.minusDays(160), PaymentMethod.CREDIT_CARD, "CC-TR-001", "RCP-SEED-014");

        Membership aishMs = saveMembership(aishwarya, quarterly, today.minusDays(11), quarterly.getPrice(), MembershipStatus.ACTIVE);
        savePayment(aishwarya, aishMs, quarterly.getPrice(), today.minusDays(11), PaymentMethod.UPI, "UPI-AS-001", "RCP-SEED-015");

        Membership varunMs = saveMembership(varun, premium, today.minusDays(3), premium.getPrice(), MembershipStatus.ACTIVE);
        savePayment(varun, varunMs, new BigDecimal("11000.00"), today.minusDays(3), PaymentMethod.BANK_TRANSFER, "NEFT-VR-001", "RCP-SEED-016");
        varunMs.setPaidAmount(new BigDecimal("11000.00"));
        varunMs.setBalanceAmount(new BigDecimal("1000.00"));
        varunMs.setPaymentStatus(MembershipPaymentStatus.PARTIAL);
        membershipRepo.save(varunMs);

        Membership shrutiMs = saveMembership(shruti, halfYearly, today.minusDays(35), halfYearly.getPrice(), MembershipStatus.ACTIVE);
        savePayment(shruti, shrutiMs, halfYearly.getPrice(), today.minusDays(35), PaymentMethod.DEBIT_CARD, "DC-SH-001", "RCP-SEED-017");

        // 5. Seed Trainer Assignments
        assign(rahul, arjun, today.minusDays(45), "Hypertrophy & upper body focus");
        assign(priya, kiran, today.minusDays(60), "Morning Vinyasa & flexibility");
        assign(ramesh, suresh, today.minusDays(90), "Endurance & HIIT cardio");
        assign(divya, arjun, today.minusDays(30), "Strength foundation");
        assign(karthik, meera, today.minusDays(80), "Barbell powerlifting track");
        assign(sneha, ananya, today.minusDays(20), "Fat loss & nutrition coaching");
        assign(pooja, kiran, today.minusDays(35), "Core stability yoga");
        assign(siddharth, vikram, today.minusDays(15), "CrossFit conditioning");
        assign(kavya, rohan, today.minusDays(8), "1-on-1 personal training");
        assign(nisha, ananya, today.minusDays(5), "Posture & metabolic conditioning");
        assign(varun, vikram, today.minusDays(3), "Athletic performance");

        // 6. Seed Today's & Recent Attendance
        saveAttendance(rahul, today, LocalTime.of(6, 0), LocalTime.of(7, 30), AttendanceStatus.CHECKED_OUT);
        saveAttendance(priya, today, LocalTime.of(7, 0), LocalTime.of(8, 0), AttendanceStatus.CHECKED_OUT);
        saveAttendance(ramesh, today, LocalTime.of(6, 30), LocalTime.of(8, 0), AttendanceStatus.CHECKED_OUT);
        saveAttendance(divya, today, LocalTime.of(7, 15), null, AttendanceStatus.CHECKED_IN);
        saveAttendance(siddharth, today, LocalTime.of(6, 45), LocalTime.of(8, 15), AttendanceStatus.CHECKED_OUT);
        saveAttendance(varun, today, LocalTime.of(8, 0), null, AttendanceStatus.CHECKED_IN);
        saveAttendance(rahul, today.minusDays(1), LocalTime.of(6, 5), LocalTime.of(7, 25), AttendanceStatus.CHECKED_OUT);
        saveAttendance(rahul, today.minusDays(3), LocalTime.of(6, 10), LocalTime.of(7, 40), AttendanceStatus.CHECKED_OUT);
        saveAttendance(priya, today.minusDays(2), LocalTime.of(7, 0), LocalTime.of(8, 10), AttendanceStatus.CHECKED_OUT);
        saveAttendance(kavya, today.minusDays(1), LocalTime.of(17, 30), LocalTime.of(18, 45), AttendanceStatus.CHECKED_OUT);
        saveAttendance(pooja, today.minusDays(2), LocalTime.of(18, 0), LocalTime.of(19, 15), AttendanceStatus.CHECKED_OUT);

        // 7. Seed Workout Plans with Exercises
        WorkoutPlan wp1 = new WorkoutPlan();
        wp1.setMember(rahul);
        wp1.setTrainer(arjun);
        wp1.setWorkoutName("Strength & Hypertrophy Split A");
        wp1.setWorkoutDate(today);
        wp1.setInstructions("Warm up 10 minutes on treadmill. Focus on controlled eccentric tempo and full range of motion.");
        wp1.setStatus("ACTIVE");
        wp1.replaceExercises(List.of(
                ex("Bench Press", 3, 12, 90, "Keep shoulder blades retracted"),
                ex("Squats", 3, 15, 120, "Brace core and hit parallel depth"),
                ex("Push-ups", 3, 15, 60, "Full lockout at top"),
                ex("Lat Pulldown", 3, 12, 75, "Pull bar to upper chest"),
                ex("Shoulder Press", 3, 10, 90, "Avoid lower back arch")
        ));
        workoutRepo.save(wp1);

        WorkoutPlan wp2 = new WorkoutPlan();
        wp2.setMember(priya);
        wp2.setTrainer(kiran);
        wp2.setWorkoutName("Sunrise Yoga & Mobility Flow");
        wp2.setWorkoutDate(today.minusDays(1));
        wp2.setInstructions("Practice diaphragmatic breathing throughout each hold.");
        wp2.setStatus("ACTIVE");
        wp2.replaceExercises(List.of(
                ex("Surya Namaskar", 5, 1, 30, "Steady breath-linked pace"),
                ex("Warrior II Hold", 3, 1, 45, "Hold 45 seconds per side"),
                ex("Plank Hold", 3, 1, 60, "Hold 60 seconds with neutral spine"),
                ex("Child's Pose Recovery", 2, 1, 30, "Deep exhale relaxation")
        ));
        workoutRepo.save(wp2);

        WorkoutPlan wp3 = new WorkoutPlan();
        wp3.setMember(siddharth);
        wp3.setTrainer(vikram);
        wp3.setWorkoutName("CrossFit Metabolic WOD");
        wp3.setWorkoutDate(today);
        wp3.setInstructions("Complete 4 rounds for time with strict movement standards.");
        wp3.setStatus("ACTIVE");
        wp3.replaceExercises(List.of(
                ex("Kettlebell Swings", 4, 20, 45, "Explosive hip hinge"),
                ex("Box Jumps", 4, 12, 60, "Step down safely"),
                ex("Burpees", 4, 15, 60, "Chest touches floor"),
                ex("Rowing Sprint (250m)", 4, 1, 90, "Target 85% max effort")
        ));
        workoutRepo.save(wp3);

        // 8. Seed Demo Users for ALL 4 Roles
        saveUser("Vikramaditya Rao (Owner)", "admin@powerfit.in", "admin123", Role.ADMIN, null, null);
        saveUser("Arjun Nair", "arjun@powerfit.in", "trainer123", Role.TRAINER, null, arjun);
        saveUser("Kavitha S (Front Desk)", "reception@powerfit.in", "reception123", Role.RECEPTIONIST, null, null);
        saveUser("Rahul Mehta", "rahul@powerfit.in", "member123", Role.MEMBER, rahul, null);
    }

    private MembershipPlan savePlan(String name, int days, String price, String desc) {
        MembershipPlan p = new MembershipPlan();
        p.setName(name);
        p.setDurationDays(days);
        p.setPrice(new BigDecimal(price));
        p.setDescription(desc);
        p.setActive(true);
        return planRepo.save(p);
    }

    private Trainer saveTrainer(String name, String email, String phone, String spec, int exp, String salary, String avail) {
        Trainer t = new Trainer();
        t.setName(name);
        t.setEmail(email);
        t.setPhone(phone);
        t.setSpecialization(spec);
        t.setExperienceYears(exp);
        t.setSalary(new BigDecimal(salary));
        t.setJoiningDate(LocalDate.now().minusMonths(18));
        t.setAvailability(avail);
        t.setStatus(EntityStatus.ACTIVE);
        return trainerRepo.save(t);
    }

    private Member saveMember(String name, String email, String phone, String gender, LocalDate dob,
                              String addr, LocalDate joinDate, double height, double weight, String emergency) {
        Member m = new Member();
        m.setFullName(name);
        m.setEmail(email);
        m.setPhone(phone);
        m.setGender(gender);
        m.setDateOfBirth(dob);
        m.setAddress(addr);
        m.setJoiningDate(joinDate);
        m.setHeight(height);
        m.setWeight(weight);
        m.setEmergencyContact(emergency);
        m.setStatus(EntityStatus.ACTIVE);
        return memberRepo.save(m);
    }

    private Membership saveMembership(Member member, MembershipPlan plan, LocalDate start,
                                      BigDecimal price, MembershipStatus status) {
        Membership ms = new Membership();
        ms.setMember(member);
        ms.setPlan(plan);
        ms.setStartDate(start);
        ms.setEndDate(start.plusDays(plan.getDurationDays() - 1L));
        ms.setPlanPrice(price);
        ms.setPaidAmount(price);
        ms.setBalanceAmount(BigDecimal.ZERO);
        ms.setStatus(status);
        ms.setPaymentStatus(MembershipPaymentStatus.PAID);
        return membershipRepo.save(ms);
    }

    private void savePayment(Member member, Membership ms, BigDecimal amount, LocalDate date,
                             PaymentMethod method, String ref, String receipt) {
        Payment p = new Payment();
        p.setMember(member);
        p.setMembership(ms);
        p.setAmount(amount);
        p.setPaymentDate(date);
        p.setPaymentMethod(method);
        p.setTransactionReference(ref);
        p.setPaymentStatus(PaymentStatus.COMPLETED);
        p.setPaymentType(PaymentType.PAYMENT);
        p.setReceiptNumber(receipt);
        p.setNotes("Subscription payment for " + ms.getPlan().getName());
        p.setRecordedBy("admin@powerfit.in");
        paymentRepo.save(p);
    }

    private void assign(Member member, Trainer trainer, LocalDate start, String notes) {
        TrainerAssignment ta = new TrainerAssignment();
        ta.setMember(member);
        ta.setTrainer(trainer);
        ta.setStartDate(start);
        ta.setStatus("ACTIVE");
        ta.setNotes(notes);
        assignmentRepo.save(ta);
    }

    private void saveAttendance(Member member, LocalDate date, LocalTime in, LocalTime out, AttendanceStatus status) {
        Attendance a = new Attendance();
        a.setMember(member);
        a.setAttendanceDate(date);
        a.setCheckInTime(in);
        a.setCheckOutTime(out);
        a.setStatus(status);
        attendanceRepo.save(a);
    }

    private WorkoutExercise ex(String name, int sets, int reps, int rest, String notes) {
        WorkoutExercise e = new WorkoutExercise();
        e.setExerciseName(name);
        e.setSets(sets);
        e.setRepetitions(reps);
        e.setRestSeconds(rest);
        e.setNotes(notes);
        return e;
    }

    private void saveUser(String fullName, String email, String rawPassword, Role role, Member member, Trainer trainer) {
        UserAccount u = new UserAccount();
        u.setFullName(fullName);
        u.setEmail(email);
        u.setPasswordHash(passwordEncoder.encode(rawPassword));
        u.setRole(role);
        u.setMember(member);
        u.setTrainer(trainer);
        u.setActive(true);
        userRepo.save(u);
    }
}
