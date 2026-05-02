package org.example.employee.data;

import org.example.employee.domain.EmployeeStorage;
import org.example.employee.domain.exceptions.StorageError;
import org.example.employee.domain.exceptions.StorageException;
import org.example.employee.domain.model.CollaborationLevel;
import org.example.employee.domain.model.Employee;
import org.example.employee.domain.model.employeeType.DataAnalyst;
import org.example.employee.domain.model.employeeType.SecuritySpecialist;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.HashMap;

public class SqlEmployeeStorage implements EmployeeStorage {

    private final String jdbcUrl;

    public SqlEmployeeStorage(String jdbcUrl) {
        this.jdbcUrl = jdbcUrl;
        initializeDatabase();
    }

    private Connection getConnection() throws SQLException {
        return DriverManager.getConnection(jdbcUrl);
    }

    private void initializeDatabase() {
        try (Connection conn = getConnection();
             Statement stmt = conn.createStatement()) {
            
            // Create employees table
            stmt.execute("CREATE TABLE IF NOT EXISTS employees (" +
                    "id INTEGER PRIMARY KEY," +
                    "type TEXT NOT NULL," +
                    "first_name TEXT NOT NULL," +
                    "last_name TEXT NOT NULL," +
                    "birth_year INTEGER NOT NULL" +
                    ")");

            // Create collaborations table
            stmt.execute("CREATE TABLE IF NOT EXISTS collaborations (" +
                    "employee_id INTEGER NOT NULL," +
                    "coworker_id INTEGER NOT NULL," +
                    "level TEXT NOT NULL," +
                    "PRIMARY KEY (employee_id, coworker_id)," +
                    "FOREIGN KEY (employee_id) REFERENCES employees(id)" +
                    ")");

        } catch (SQLException e) {
            // We swallow initialization errors here as per requirements that the app should
            // work even without SQL. It will be reported when saveAll or loadAll is called.
            System.err.println("Database initialization failed: " + e.getMessage());
        }
    }

    @Override
    public void saveAll(Collection<Employee> employees) throws StorageException {
        try (Connection conn = getConnection()) {
            conn.setAutoCommit(false); // Start transaction

            try (Statement stmt = conn.createStatement()) {
                // Clear existing data to replace it with the new backup
                stmt.execute("DELETE FROM collaborations");
                stmt.execute("DELETE FROM employees");
            }

            String insertEmployeeSql = "INSERT INTO employees (id, type, first_name, last_name, birth_year) VALUES (?, ?, ?, ?, ?)";
            String insertCollabSql = "INSERT INTO collaborations (employee_id, coworker_id, level) VALUES (?, ?, ?)";

            try (PreparedStatement empStmt = conn.prepareStatement(insertEmployeeSql);
                 PreparedStatement collabStmt = conn.prepareStatement(insertCollabSql)) {

                for (Employee emp : employees) {
                    empStmt.setLong(1, emp.getId());
                    empStmt.setString(2, emp.getGroupId());
                    empStmt.setString(3, emp.getFirstName());
                    empStmt.setString(4, emp.getLastName());
                    empStmt.setInt(5, emp.getBirthYear());
                    empStmt.executeUpdate();

                    for (Map.Entry<Long, CollaborationLevel> entry : emp.getCoworkers().entrySet()) {
                        collabStmt.setLong(1, emp.getId());
                        collabStmt.setLong(2, entry.getKey());
                        collabStmt.setString(3, entry.getValue().name());
                        collabStmt.executeUpdate();
                    }
                }
            }

            conn.commit();
        } catch (SQLException e) {
            throw new StorageException(StorageError.FILE_WRITE_ERROR, "SQL Error: " + e.getMessage());
        }
    }

    @Override
    public List<Employee> loadAll() throws StorageException {
        List<Employee> employees = new ArrayList<>();
        Map<Long, Employee> employeeMap = new HashMap<>();

        try (Connection conn = getConnection()) {
            String selectEmployees = "SELECT id, type, first_name, last_name, birth_year FROM employees";
            try (Statement stmt = conn.createStatement();
                 ResultSet rs = stmt.executeQuery(selectEmployees)) {

                while (rs.next()) {
                    long id = rs.getLong("id");
                    String type = rs.getString("type");
                    String firstName = rs.getString("first_name");
                    String lastName = rs.getString("last_name");
                    int birthYear = rs.getInt("birth_year");

                    Employee emp = switch (type) {
                        case "DA" -> new DataAnalyst(id, firstName, lastName, birthYear);
                        case "SS" -> new SecuritySpecialist(id, firstName, lastName, birthYear);
                        default -> throw new StorageException(StorageError.DATA_CORRUPTED, "Unknown employee type: " + type);
                    };

                    employees.add(emp);
                    employeeMap.put(id, emp);
                }
            }

            String selectCollabs = "SELECT employee_id, coworker_id, level FROM collaborations";
            try (Statement stmt = conn.createStatement();
                 ResultSet rs = stmt.executeQuery(selectCollabs)) {

                while (rs.next()) {
                    long empId = rs.getLong("employee_id");
                    long coworkerId = rs.getLong("coworker_id");
                    String levelStr = rs.getString("level");

                    Employee emp = employeeMap.get(empId);
                    if (emp != null) {
                        try {
                            CollaborationLevel level = CollaborationLevel.valueOf(levelStr);
                            emp.addCoworker(coworkerId, level);
                        } catch (IllegalArgumentException e) {
                            throw new StorageException(StorageError.DATA_CORRUPTED, "Unknown collaboration level: " + levelStr);
                        }
                    }
                }
            }

        } catch (SQLException e) {
            throw new StorageException(StorageError.FILE_READ_ERROR, "SQL Error: " + e.getMessage());
        }

        return employees;
    }
}
