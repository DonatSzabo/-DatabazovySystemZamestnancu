package org.example.employee.domain.model.employeeType;

import org.example.employee.domain.model.Employee;
import org.example.employee.domain.EmployeeService;
import java.util.Set;
import java.util.HashSet;

/**
 * Employee subtype representing a Data Analyst.
 * Prints a sample action when executeSkill() is invoked.
 */
public class DataAnalyst extends Employee  {

    public DataAnalyst(Long id, String firstName, String lastName, int birthYear) {
        super(id, firstName, lastName, birthYear);
    }

    @Override
    public void executeSkill(EmployeeService service) {
        System.out.println(getFirstName() + " (Data Analyst) is calculating the coworker with the most mutual connections...");
        
        if (getCoworkers().isEmpty()) {
            System.out.println("   -> Zadne vazby k analyze.");
            return;
        }

        Long bestCoworkerId = null;
        int maxMutual = -1;

        for (Long coworkerId : getCoworkers().keySet()) {
            try {
                Employee coworker = service.getEmployeeById(coworkerId);
                Set<Long> myConnections = new HashSet<>(getCoworkers().keySet());
                Set<Long> theirConnections = new HashSet<>(coworker.getCoworkers().keySet());
                
                myConnections.retainAll(theirConnections);
                int mutualCount = myConnections.size();
                
                if (mutualCount > maxMutual) {
                    maxMutual = mutualCount;
                    bestCoworkerId = coworkerId;
                }
            } catch (Exception e) {
                // Ignore missing employees
            }
        }

        if (bestCoworkerId != null && maxMutual > 0) {
            try {
                Employee best = service.getEmployeeById(bestCoworkerId);
                System.out.println("   -> Nejvice spolecnych vazeb (" + maxMutual + ") s kolegou: " + best.getFirstName() + " " + best.getLastName() + " (ID: " + best.getId() + ")");
            } catch (Exception e) {}
        } else {
            System.out.println("   -> Zadne spolecne vazby nenalezeny.");
        }
    }

    @Override
    public String getGroupName() {
        return "Datovy Analytik";
    }

    @Override
    public String getGroupId() {
        return "DA";
    }
}
