package org.example.employee.domain.model.employeeType;

import org.example.employee.domain.model.Employee;
import org.example.employee.domain.EmployeeService;
import org.example.employee.domain.model.CollaborationLevel;

/**
 * Employee subtype representing a Security Specialist.
 * Prints a sample action when executeSkill() is invoked.
 */
public class SecuritySpecialist extends Employee {

    public SecuritySpecialist(Long id, String firstName, String lastName, int birthYear) {
        super(id, firstName, lastName, birthYear);
    }

    @Override
    public void executeSkill(EmployeeService service) {
        System.out.println(getFirstName() + " (Security Specialist) is evaluating collaboration risk scores...");
        
        if (getCoworkers().isEmpty()) {
            System.out.println("   -> Rizikove skore: 0.0 (Zadne vazby k analyze)");
            return;
        }

        double totalQuality = 0;
        int count = getCoworkers().size();

        for (CollaborationLevel level : getCoworkers().values()) {
            totalQuality += switch (level) {
                case BAD -> 1.0;
                case AVERAGE -> 2.0;
                case GOOD -> 3.0;
            };
        }

        double averageQuality = totalQuality / count;
        double riskScore = (4.0 - averageQuality) * count;

        System.out.printf("   -> Rizikove skore: %.2f (Pocet vazeb: %d, Prumerna kvalita: %.2f)%n", riskScore, count, averageQuality);
    }

    @Override
    public String getGroupName() {
        return "Bezpecnostni Specialista";
    }

    @Override
    public String getGroupId() {
        return "SS";
    }
}
